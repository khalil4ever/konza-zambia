package zm.konza.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.konzaDataStore: DataStore<Preferences> by preferencesDataStore(name = "konza_prefs")

enum class ThemePreference {
    SYSTEM, LIGHT, DARK
}

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SELECTED_AREA_ID = stringPreferencesKey("selected_area_id")
        val SAVED_USER_ID = stringPreferencesKey("saved_user_id")
        val SAVED_USER_PHONE = stringPreferencesKey("saved_user_phone")
        val SAVED_USER_ROLE = stringPreferencesKey("saved_user_role")
        val SAVED_USER_NAME = stringPreferencesKey("saved_user_name")
        val SAVED_USER_ADDRESS = stringPreferencesKey("saved_user_address")
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
    }

    val themePreference: Flow<ThemePreference> = context.konzaDataStore.data.map { prefs ->
        when (prefs[Keys.THEME_MODE]) {
            ThemePreference.LIGHT.name -> ThemePreference.LIGHT
            ThemePreference.DARK.name -> ThemePreference.DARK
            else -> ThemePreference.SYSTEM
        }
    }

    val selectedAreaId: Flow<String> = context.konzaDataStore.data.map { prefs ->
        prefs[Keys.SELECTED_AREA_ID] ?: "kabulonga"
    }

    val savedSession: Flow<SavedSession?> = context.konzaDataStore.data.map { prefs ->
        val id = prefs[Keys.SAVED_USER_ID] ?: return@map null
        val phone = prefs[Keys.SAVED_USER_PHONE] ?: return@map null
        val role = prefs[Keys.SAVED_USER_ROLE] ?: "CUSTOMER"
        SavedSession(
            userId = id,
            phone = phone,
            roleName = role,
            name = prefs[Keys.SAVED_USER_NAME] ?: "",
            address = prefs[Keys.SAVED_USER_ADDRESS] ?: "",
            defaultAreaId = prefs[Keys.SELECTED_AREA_ID] ?: "kabulonga"
        )
    }

    suspend fun setThemePreference(mode: ThemePreference) {
        context.konzaDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSelectedAreaId(areaId: String) {
        context.konzaDataStore.edit { it[Keys.SELECTED_AREA_ID] = areaId }
    }

    suspend fun saveSession(
        userId: String,
        phone: String,
        roleName: String,
        name: String,
        address: String,
        defaultAreaId: String
    ) {
        context.konzaDataStore.edit { prefs ->
            prefs[Keys.SAVED_USER_ID] = userId
            prefs[Keys.SAVED_USER_PHONE] = phone
            prefs[Keys.SAVED_USER_ROLE] = roleName
            prefs[Keys.SAVED_USER_NAME] = name
            prefs[Keys.SAVED_USER_ADDRESS] = address
            prefs[Keys.SELECTED_AREA_ID] = defaultAreaId
            prefs[Keys.ONBOARDING_SEEN] = true
        }
    }

    suspend fun clearSession() {
        context.konzaDataStore.edit { prefs ->
            prefs.remove(Keys.SAVED_USER_ID)
            prefs.remove(Keys.SAVED_USER_PHONE)
            prefs.remove(Keys.SAVED_USER_ROLE)
            prefs.remove(Keys.SAVED_USER_NAME)
            prefs.remove(Keys.SAVED_USER_ADDRESS)
        }
    }
}

data class SavedSession(
    val userId: String,
    val phone: String,
    val roleName: String,
    val name: String,
    val address: String,
    val defaultAreaId: String
)
