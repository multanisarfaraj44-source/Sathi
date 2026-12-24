package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.saathiDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "saathi_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val INTERESTS = stringPreferencesKey("interests")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val HANDS_FREE_ENABLED = booleanPreferencesKey("hands_free_enabled")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val ACCESSIBILITY_EXPLAINED = booleanPreferencesKey("accessibility_explained")
    }

    val userProfile: Flow<UserProfile> = context.saathiDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            UserProfile(
                name = prefs[Keys.USER_NAME].orEmpty(),
                preferredLanguage = SpeechLanguageMode.fromCode(
                    prefs[Keys.PREFERRED_LANGUAGE] ?: SpeechLanguageMode.AUTO.code
                ),
                interests = prefs[Keys.INTERESTS].orEmpty(),
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                handsFreeEnabled = prefs[Keys.HANDS_FREE_ENABLED] ?: false,
                ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
                accessibilityExplained = prefs[Keys.ACCESSIBILITY_EXPLAINED] ?: false
            )
        }

    suspend fun updateProfile(name: String, language: SpeechLanguageMode, interests: String) {
        context.saathiDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim()
            prefs[Keys.PREFERRED_LANGUAGE] = language.code
            prefs[Keys.INTERESTS] = interests.trim()
        }
    }

    suspend fun setLanguage(language: SpeechLanguageMode) {
        context.saathiDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LANGUAGE] = language.code
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.saathiDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setHandsFreeEnabled(enabled: Boolean) {
        context.saathiDataStore.edit { prefs ->
            prefs[Keys.HANDS_FREE_ENABLED] = enabled
        }
    }

    suspend fun setTtsEnabled(enabled: Boolean) {
        context.saathiDataStore.edit { prefs ->
            prefs[Keys.TTS_ENABLED] = enabled
        }
    }

    suspend fun setAccessibilityExplained(explained: Boolean) {
        context.saathiDataStore.edit { prefs ->
            prefs[Keys.ACCESSIBILITY_EXPLAINED] = explained
        }
    }
}
