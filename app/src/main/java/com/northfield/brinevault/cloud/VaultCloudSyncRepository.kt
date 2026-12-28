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
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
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

class VaultCloudSyncRepository(context: Context) {
    private val appContext = context.applicationContext

    fun isFirebaseReady(): Boolean =
        runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)

    private fun tenantAuth(): FirebaseAuth? {
        if (!isFirebaseReady()) return null
        return runCatching {
            FirebaseAuth.getInstance().apply {
                tenantId = BuildConfig.FIREBASE_TENANT_ID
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
                throw IllegalStateException("Unsupported credential type returned.")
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

            jars.forEach { jar ->
                val docRef = userRoot
                    .collection("records")
                    .document("ferment_jars")
                    .collection("items")
                    .document(jar.id)
                batch.set(
                    docRef,
                    mapOf(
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
                    ),
                    SetOptions.merge(),
                )
            }

            formulas.filter { !it.isPreset }.forEach { formula ->
                val docRef = userRoot
                    .collection("records")
                    .document("brine_formulas")
                    .collection("items")
                    .document(formula.id)
                batch.set(
                    docRef,
                    mapOf(
                        "id" to formula.id,
                        "title" to formula.title,
                        "fermentType" to formula.fermentType,
                        "method" to formula.method,
                        "defaultSalinityPercent" to formula.defaultSalinityPercent,
                        "defaultDays" to formula.defaultDays,
                        "tempRangeC" to formula.tempRangeC,
                        "notes" to formula.notes,
                    ),
                    SetOptions.merge(),
                )
            }

            phLogs.take(100).forEach { log ->
                val docRef = userRoot
                    .collection("records")
                    .document("ph_check_logs")
                    .collection("items")
                    .document(log.id)
                batch.set(
                    docRef,
                    mapOf(
                        "id" to log.id,
                        "jarId" to log.jarId,
                        "dayNumber" to log.dayNumber,
                        "phValue" to log.phValue,
                        "notes" to log.notes,
                        "recordedAtMillis" to log.recordedAtMillis,
                    ),
                    SetOptions.merge(),
                )
            }

            val prefsRef = userRoot.collection("preferences").document("app")
            batch.set(
                prefsRef,
                mapOf(
                    "ambientTempDefaultC" to ambientTempDefaultC,
                    "updatedAtMillis" to System.currentTimeMillis(),
                ),
                SetOptions.merge(),
            )
            batch.commit().await()

            val snap = userRoot
                .collection("records")
                .document("ferment_jars")
                .collection("items")
                .get()
                .await()
            val localById = jars.associateBy { it.id }
            snap.documents.mapNotNull { doc ->
                val id = doc.getString("id") ?: return@mapNotNull null
                val remoteUpdated = doc.getLong("updatedAtMillis") ?: 0L
                val local = localById[id]
                if (local != null && local.updatedAtMillis >= remoteUpdated) {
                    null
                } else {
                    FermentJarEntity(
                        id = id,
                        name = doc.getString("name") ?: "Ferment Jar",
                        fermentType = doc.getString("fermentType") ?: "KIMCHI",
                        method = doc.getString("method") ?: "DRY_MASH",
                        vegWeightGrams = doc.getDouble("vegWeightGrams") ?: 500.0,
                        waterWeightGrams = doc.getDouble("waterWeightGrams") ?: 0.0,
                        saltGrams = doc.getDouble("saltGrams") ?: 12.5,
                        targetSalinityPercent = doc.getDouble("targetSalinityPercent") ?: 2.5,
                        ambientTempC = doc.getDouble("ambientTempC") ?: 21.0,
                        startedAtMillis = doc.getLong("startedAtMillis") ?: System.currentTimeMillis(),
                        targetDays = (doc.getLong("targetDays") ?: 7L).toInt(),
                        currentPh = doc.getDouble("currentPh"),
                        lastBurpedAtMillis = doc.getLong("lastBurpedAtMillis"),
                        nextBurpDueAtMillis = doc.getLong("nextBurpDueAtMillis") ?: System.currentTimeMillis(),
                        burpCount = (doc.getLong("burpCount") ?: 0L).toInt(),
                        isArchived = doc.getBoolean("isArchived") ?: false,
                        updatedAtMillis = remoteUpdated,
                    )
                }
            }
        }
    }
}
