package com.uad.android.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.uadDataStore: DataStore<Preferences> by preferencesDataStore(name = "uad_settings")

data class UserSettings(
    val dynamicColor: Boolean = false,
    val dangerZoneUnlocked: Boolean = false,
    val showUserApps: Boolean = false,
    val lastSyncEpochMs: Long = 0L
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val DANGER_ZONE_UNLOCKED = booleanPreferencesKey("danger_zone_unlocked")
        val SHOW_USER_APPS = booleanPreferencesKey("show_user_apps")
        val LAST_SYNC_EPOCH_MS = longPreferencesKey("last_sync_epoch_ms")
    }

    val settings: Flow<UserSettings> = context.uadDataStore.data.map { prefs ->
        UserSettings(
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            dangerZoneUnlocked = prefs[Keys.DANGER_ZONE_UNLOCKED] ?: false,
            showUserApps = prefs[Keys.SHOW_USER_APPS] ?: false,
            lastSyncEpochMs = prefs[Keys.LAST_SYNC_EPOCH_MS] ?: 0L
        )
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.uadDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setDangerZoneUnlocked(unlocked: Boolean) {
        context.uadDataStore.edit { it[Keys.DANGER_ZONE_UNLOCKED] = unlocked }
    }

    suspend fun setShowUserApps(show: Boolean) {
        context.uadDataStore.edit { it[Keys.SHOW_USER_APPS] = show }
    }

    suspend fun setLastSyncEpochMs(epochMs: Long) {
        context.uadDataStore.edit { it[Keys.LAST_SYNC_EPOCH_MS] = epochMs }
    }
}
