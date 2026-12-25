package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pilotDataStore by preferencesDataStore(name = "pilotlight_prefs")

data class UserPrefs(
    val isArabic: Boolean = true,
    val isDarkMode: Boolean = false,
    val hideAmounts: Boolean = false,
    val activeBusinessId: String = "",
    val isLoggedIn: Boolean = false
)

class PreferencesStore(private val context: Context) {
    private object Keys {
        val IS_ARABIC = booleanPreferencesKey("is_arabic")
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val HIDE_AMOUNTS = booleanPreferencesKey("hide_amounts")
        val ACTIVE_BUSINESS_ID = stringPreferencesKey("active_business_id")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
    }

    val prefsFlow: Flow<UserPrefs> = context.pilotDataStore.data.map { p ->
        UserPrefs(
            isArabic = p[Keys.IS_ARABIC] ?: true,
            isDarkMode = p[Keys.IS_DARK_MODE] ?: false,
            hideAmounts = p[Keys.HIDE_AMOUNTS] ?: false,
            activeBusinessId = p[Keys.ACTIVE_BUSINESS_ID] ?: "",
            isLoggedIn = p[Keys.IS_LOGGED_IN] ?: false
        )
    }

    suspend fun setArabic(isArabic: Boolean) {
        context.pilotDataStore.edit { it[Keys.IS_ARABIC] = isArabic }
    }

    suspend fun setDarkMode(isDark: Boolean) {
        context.pilotDataStore.edit { it[Keys.IS_DARK_MODE] = isDark }
    }

    suspend fun setHideAmounts(hide: Boolean) {
        context.pilotDataStore.edit { it[Keys.HIDE_AMOUNTS] = hide }
    }

    suspend fun setActiveSession(businessId: String, loggedIn: Boolean) {
        context.pilotDataStore.edit {
            it[Keys.ACTIVE_BUSINESS_ID] = businessId
            it[Keys.IS_LOGGED_IN] = loggedIn
        }
    }

    suspend fun logout() {
        context.pilotDataStore.edit {
            it[Keys.IS_LOGGED_IN] = false
        }
    }
}
