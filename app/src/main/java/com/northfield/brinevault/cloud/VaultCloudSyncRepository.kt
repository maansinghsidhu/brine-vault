package com.northfield.brinevault.cloud

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.WriteBatch
import com.northfield.brinevault.BuildConfig
import com.northfield.brinevault.data.local.BrineFormulaEntity
import com.northfield.brinevault.data.local.FermentJarEntity
import com.northfield.brinevault.data.local.PhLogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class CloudAuthState(
    val isFirebaseConfigured: Boolean = false,
    val isSignedIn: Boolean = false,
    val userEmail: String? = null,
    val userUid: String? = null,
    val isSyncing: Boolean = false,
    val syncStatusMessage: String? = null,
)

private data class AuxSyncPayload(
    val formulas: List<BrineFormulaEntity>,
    val phLogs: List<PhLogEntity>,
    val ambientTempDefaultC: Double,
)

class VaultCloudSyncRepository(context: Context) {
    private val appContext = context.applicationContext

    fun isFirebaseReady(): Boolean =
        runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)

    private fun tenantAuth(): FirebaseAuth? {
        if (!isFirebaseReady()) return null
        return runCatching {
            FirebaseAuth.getInstance().apply {
                setTenantId(BuildConfig.FIREBASE_TENANT_ID)
            }
        }.getOrNull()
    }

    private fun namedFirestore(): FirebaseFirestore? {
        if (!isFirebaseReady()) return null
        return runCatching {
            FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)
        }.getOrNull()
    }

    fun currentAuthState(): CloudAuthState {
        val ready = isFirebaseReady()
        val user = tenantAuth()?.currentUser
        return CloudAuthState(
            isFirebaseConfigured = ready,
            isSignedIn = user != null,
            userEmail = user?.email,
            userUid = user?.uid,
        )
    }

    suspend fun signInWithGoogle(activity: Activity): Result<CloudAuthState> = withContext(Dispatchers.IO) {
        val auth = tenantAuth()
            ?: return@withContext Result.failure(IllegalStateException("Cloud Vault unavailable in offline build."))
        val clientIdRes = appContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appContext.packageName,
        )
        val webClientId = if (clientIdRes != 0) appContext.getString(clientIdRes) else ""
        if (webClientId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Google OAuth client ID not configured."))
        }

        return@withContext runCatching {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential &&
                cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val idTokenCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(idTokenCred.idToken, null)
                auth.signInWithCredential(firebaseCred).await()
                currentAuthState().copy(syncStatusMessage = "Signed in to BrineVault Cloud.")
            } else {
                error("Unsupported credential type returned.")
            }
        }
    }

    fun signOut(): CloudAuthState {
        tenantAuth()?.signOut()
        return currentAuthState().copy(syncStatusMessage = "Signed out. Local jars preserved.")
    }

    suspend fun syncVault(
        jars: List<FermentJarEntity>,
        formulas: List<BrineFormulaEntity>,
        phLogs: List<PhLogEntity>,
        ambientTempDefaultC: Double,
    ): Result<List<FermentJarEntity>> = withContext(Dispatchers.IO) {
        val auth = tenantAuth()
        val db = namedFirestore()
        val uid = auth?.currentUser?.uid
        if (auth == null || db == null || uid == null) {
            return@withContext Result.failure(
                IllegalStateException("Sign in with Google while online to sync across devices."),
            )
        }

        return@withContext runCatching {
            val userRoot = db.collection("users").document(uid)
            val batch = db.batch()
            stageJarWrites(batch, db, uid, jars)
            stageAuxWrites(batch, db, uid, AuxSyncPayload(formulas, phLogs, ambientTempDefaultC))
            batch.commit().await()

            val snap = userRoot
                .collection("records")
                .document("ferment_jars")
                .collection("items")
                .get()
                .await()
            val localById = jars.associateBy { it.id }
            snap.documents.mapNotNull { doc -> doc.toRemoteJarIfNewer(localById) }
        }
    }

    private fun stageJarWrites(
        batch: WriteBatch,
        db: FirebaseFirestore,
        uid: String,
        jars: List<FermentJarEntity>,
    ) {
        val itemsCol = db.collection("users").document(uid)
            .collection("records").document("ferment_jars").collection("items")
        jars.forEach { jar ->
            batch.set(itemsCol.document(jar.id), jarToMap(jar), SetOptions.merge())
        }
    }

    private fun stageAuxWrites(
        batch: WriteBatch,
        db: FirebaseFirestore,
        uid: String,
        payload: AuxSyncPayload,
    ) {
        val userRoot = db.collection("users").document(uid)
        val formulaCol = userRoot.collection("records").document("brine_formulas").collection("items")
        payload.formulas.filter { !it.isPreset }.forEach { formula ->
            batch.set(formulaCol.document(formula.id), formulaToMap(formula), SetOptions.merge())
        }
        val phCol = userRoot.collection("records").document("ph_check_logs").collection("items")
        payload.phLogs.take(100).forEach { log ->
            batch.set(phCol.document(log.id), phLogToMap(log), SetOptions.merge())
        }
        val prefsRef = userRoot.collection("preferences").document("app")
        val prefsData = mapOf(
            "ambientTempDefaultC" to payload.ambientTempDefaultC,
            "updatedAtMillis" to System.currentTimeMillis(),
        )
        batch.set(prefsRef, prefsData, SetOptions.merge())
    }
}

private fun DocumentSnapshot.toRemoteJarIfNewer(localById: Map<String, FermentJarEntity>): FermentJarEntity? {
    val id = getString("id") ?: return null
    val remoteUpdated = getLong("updatedAtMillis") ?: 0L
    val local = localById[id]
    val isRemoteNewer = local == null || local.updatedAtMillis < remoteUpdated
    return if (isRemoteNewer) buildJarFromDoc(id, remoteUpdated) else null
}

private fun DocumentSnapshot.buildJarFromDoc(id: String, remoteUpdated: Long): FermentJarEntity {
    val now = System.currentTimeMillis()
    return FermentJarEntity(
        id = id,
        name = strOr("name", "Ferment Jar"),
        fermentType = strOr("fermentType", "KIMCHI"),
        method = strOr("method", "DRY_MASH"),
        vegWeightGrams = dblOr("vegWeightGrams", 500.0),
        waterWeightGrams = dblOr("waterWeightGrams", 0.0),
        saltGrams = dblOr("saltGrams", 12.5),
        targetSalinityPercent = dblOr("targetSalinityPercent", 2.5),
        ambientTempC = dblOr("ambientTempC", 21.0),
        startedAtMillis = lngOr("startedAtMillis", now),
        targetDays = lngOr("targetDays", 7L).toInt(),
        currentPh = getDouble("currentPh"),
        lastBurpedAtMillis = getLong("lastBurpedAtMillis"),
        nextBurpDueAtMillis = lngOr("nextBurpDueAtMillis", now),
        burpCount = lngOr("burpCount", 0L).toInt(),
        isArchived = getBoolean("isArchived") ?: false,
        updatedAtMillis = remoteUpdated,
    )
}

private fun DocumentSnapshot.strOr(key: String, fallback: String): String = getString(key) ?: fallback

private fun DocumentSnapshot.dblOr(key: String, fallback: Double): Double = getDouble(key) ?: fallback

private fun DocumentSnapshot.lngOr(key: String, fallback: Long): Long = getLong(key) ?: fallback

private fun jarToMap(jar: FermentJarEntity): Map<String, Any?> = mapOf(
    "id" to jar.id,
    "name" to jar.name,
    "fermentType" to jar.fermentType,
    "method" to jar.method,
    "vegWeightGrams" to jar.vegWeightGrams,
    "waterWeightGrams" to jar.waterWeightGrams,
    "saltGrams" to jar.saltGrams,
    "targetSalinityPercent" to jar.targetSalinityPercent,
    "ambientTempC" to jar.ambientTempC,
    "startedAtMillis" to jar.startedAtMillis,
    "targetDays" to jar.targetDays,
    "currentPh" to jar.currentPh,
    "lastBurpedAtMillis" to jar.lastBurpedAtMillis,
    "nextBurpDueAtMillis" to jar.nextBurpDueAtMillis,
    "burpCount" to jar.burpCount,
    "isArchived" to jar.isArchived,
    "updatedAtMillis" to jar.updatedAtMillis,
)

private fun formulaToMap(formula: BrineFormulaEntity): Map<String, Any?> = mapOf(
    "id" to formula.id,
    "title" to formula.title,
    "fermentType" to formula.fermentType,
    "method" to formula.method,
    "defaultSalinityPercent" to formula.defaultSalinityPercent,
    "defaultDays" to formula.defaultDays,
    "tempRangeC" to formula.tempRangeC,
    "notes" to formula.notes,
)

private fun phLogToMap(log: PhLogEntity): Map<String, Any?> = mapOf(
    "id" to log.id,
    "jarId" to log.jarId,
    "dayNumber" to log.dayNumber,
    "phValue" to log.phValue,
    "notes" to log.notes,
    "recordedAtMillis" to log.recordedAtMillis,
)
