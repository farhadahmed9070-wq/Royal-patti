package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.PlayerPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.royalPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "royal_patti_prefs"
)

class PreferencesRepository(private val context: Context) {
    private val soundKey = booleanPreferencesKey("sound_enabled")
    private val musicKey = booleanPreferencesKey("music_enabled")
    private val notifKey = booleanPreferencesKey("notifications_enabled")
    private val languageKey = stringPreferencesKey("language")
    private val discoverableKey = booleanPreferencesKey("discoverable")
    private val chatFilterKey = booleanPreferencesKey("chat_safety_filter")

    val preferencesFlow: Flow<PlayerPreferences> = context.royalPrefsDataStore.data.map { prefs ->
        PlayerPreferences(
            soundEnabled = prefs[soundKey] ?: true,
            musicEnabled = prefs[musicKey] ?: false,
            notificationsEnabled = prefs[notifKey] ?: true,
            language = prefs[languageKey] ?: "English",
            discoverable = prefs[discoverableKey] ?: true,
            chatSafetyFilter = prefs[chatFilterKey] ?: true
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.royalPrefsDataStore.edit { it[soundKey] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.royalPrefsDataStore.edit { it[musicKey] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.royalPrefsDataStore.edit { it[notifKey] = enabled }
    }

    suspend fun setLanguage(language: String) {
        context.royalPrefsDataStore.edit { it[languageKey] = language }
    }

    suspend fun setDiscoverable(discoverable: Boolean) {
        context.royalPrefsDataStore.edit { it[discoverableKey] = discoverable }
    }

    suspend fun setChatSafetyFilter(enabled: Boolean) {
        context.royalPrefsDataStore.edit { it[chatFilterKey] = enabled }
    }
}
