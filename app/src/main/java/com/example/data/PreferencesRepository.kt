package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.pinBoxDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pinbox_settings"
)

enum class AppThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

data class AppPreferences(
    val maxUnpinnedMessages: Int = DEFAULT_MAX_UNPINNED,
    val skipOngoingSystemAlerts: Boolean = true,
    val repinOnAccidentalSwipe: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.DARK
) {
    companion object {
        const val DEFAULT_MAX_UNPINNED = 100
        const val UNLIMITED = 0
    }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val MAX_UNPINNED = intPreferencesKey("max_unpinned_messages")
        val SKIP_ONGOING = booleanPreferencesKey("skip_ongoing_system_alerts")
        val REPIN_ON_SWIPE = booleanPreferencesKey("repin_on_accidental_swipe")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val preferencesFlow: Flow<AppPreferences> = context.pinBoxDataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE]
        val parsedTheme = AppThemeMode.entries.firstOrNull { it.name == rawTheme }
            ?: AppThemeMode.DARK
        AppPreferences(
            maxUnpinnedMessages = prefs[Keys.MAX_UNPINNED] ?: AppPreferences.DEFAULT_MAX_UNPINNED,
            skipOngoingSystemAlerts = prefs[Keys.SKIP_ONGOING] ?: true,
            repinOnAccidentalSwipe = prefs[Keys.REPIN_ON_SWIPE] ?: true,
            themeMode = parsedTheme
        )
    }

    suspend fun getPreferencesOnce(): AppPreferences = preferencesFlow.first()

    suspend fun setMaxUnpinnedMessages(limit: Int) {
        context.pinBoxDataStore.edit { prefs ->
            prefs[Keys.MAX_UNPINNED] = limit
        }
    }

    suspend fun setSkipOngoingSystemAlerts(skip: Boolean) {
        context.pinBoxDataStore.edit { prefs ->
            prefs[Keys.SKIP_ONGOING] = skip
        }
    }

    suspend fun setRepinOnAccidentalSwipe(repin: Boolean) {
        context.pinBoxDataStore.edit { prefs ->
            prefs[Keys.REPIN_ON_SWIPE] = repin
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.pinBoxDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }
}
