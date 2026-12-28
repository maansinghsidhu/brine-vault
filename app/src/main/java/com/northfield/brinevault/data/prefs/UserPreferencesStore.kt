package com.northfield.brinevault.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.brineDataStore: DataStore<Preferences> by preferencesDataStore(name = "brine_vault_prefs")

data class UserPrefsSnapshot(
    val useDynamicColor: Boolean = false,
    val debugProPreview: Boolean = false,
    val ambientTempDefaultC: Double = 21.0,
    val lastCloudSyncMillis: Long = 0L,
    val selectedMilestoneId: String = "all",
)

interface PreferencesGateway {
    val prefsFlow: Flow<UserPrefsSnapshot>
    suspend fun getSnapshot(): UserPrefsSnapshot
    suspend fun setUseDynamicColor(enabled: Boolean)
    suspend fun setDebugProPreview(enabled: Boolean)
    suspend fun setAmbientTempDefaultC(tempC: Double)
    suspend fun setLastCloudSyncMillis(timestampMillis: Long)
    suspend fun setSelectedMilestoneId(milestoneId: String)
}

class UserPreferencesStore(private val context: Context) : PreferencesGateway {
    private object Keys {
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val DEBUG_PRO_PREVIEW = booleanPreferencesKey("debug_pro_preview")
        val AMBIENT_TEMP_DEFAULT_C = doublePreferencesKey("ambient_temp_default_c")
        val LAST_CLOUD_SYNC_MILLIS = longPreferencesKey("last_cloud_sync_millis")
        val SELECTED_MILESTONE_ID = stringPreferencesKey("selected_milestone_id")
    }

    override val prefsFlow: Flow<UserPrefsSnapshot> = context.brineDataStore.data.map { prefs ->
        UserPrefsSnapshot(
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
            debugProPreview = prefs[Keys.DEBUG_PRO_PREVIEW] ?: false,
            ambientTempDefaultC = prefs[Keys.AMBIENT_TEMP_DEFAULT_C] ?: 21.0,
            lastCloudSyncMillis = prefs[Keys.LAST_CLOUD_SYNC_MILLIS] ?: 0L,
            selectedMilestoneId = prefs[Keys.SELECTED_MILESTONE_ID] ?: "all",
        )
    }

    override suspend fun getSnapshot(): UserPrefsSnapshot = withContext(Dispatchers.IO) {
        prefsFlow.first()
    }

    override suspend fun setUseDynamicColor(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.brineDataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
        }
    }

    override suspend fun setDebugProPreview(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.brineDataStore.edit { it[Keys.DEBUG_PRO_PREVIEW] = enabled }
        }
    }

    override suspend fun setAmbientTempDefaultC(tempC: Double) {
        withContext(Dispatchers.IO) {
            context.brineDataStore.edit { it[Keys.AMBIENT_TEMP_DEFAULT_C] = tempC.coerceIn(10.0, 35.0) }
        }
    }

    override suspend fun setLastCloudSyncMillis(timestampMillis: Long) {
        withContext(Dispatchers.IO) {
            context.brineDataStore.edit { it[Keys.LAST_CLOUD_SYNC_MILLIS] = timestampMillis }
        }
    }

    override suspend fun setSelectedMilestoneId(milestoneId: String) {
        withContext(Dispatchers.IO) {
            context.brineDataStore.edit { it[Keys.SELECTED_MILESTONE_ID] = milestoneId }
        }
    }
}
