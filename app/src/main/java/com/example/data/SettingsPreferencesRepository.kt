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

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "auto_reply_settings")

data class AutoReplySettings(
    val isAutoReplyEnabled: Boolean = true,
    val defaultReplyMessage: String = DEFAULT_REPLY_FALLBACK,
    val facebookAccountLabel: String = "",
    val monitorMessenger: Boolean = true,
    val monitorMessengerLite: Boolean = true,
    val monitorFacebookApp: Boolean = true,
    val ignoreGroupChats: Boolean = true,
    val cooldownMinutes: Int = 5,
    val pageId: String = "",
    val pageName: String = "",
    val pageAccessToken: String = "",
    val pageApiEnabled: Boolean = false
) {
    val hasPageCredentials: Boolean
        get() = pageId.isNotBlank() && pageAccessToken.isNotBlank()

    companion object {
        const val DEFAULT_REPLY_FALLBACK =
            "Thanks for your message! I am currently busy and will reply as soon as I am free."
    }
}

class SettingsPreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    private object Keys {
        val AUTO_REPLY_ENABLED = booleanPreferencesKey("auto_reply_enabled")
        val DEFAULT_REPLY_MESSAGE = stringPreferencesKey("default_reply_message")
        val FACEBOOK_ACCOUNT_LABEL = stringPreferencesKey("facebook_account_label")
        val MONITOR_MESSENGER = booleanPreferencesKey("monitor_messenger")
        val MONITOR_MESSENGER_LITE = booleanPreferencesKey("monitor_messenger_lite")
        val MONITOR_FACEBOOK_APP = booleanPreferencesKey("monitor_facebook_app")
        val IGNORE_GROUP_CHATS = booleanPreferencesKey("ignore_group_chats")
        val COOLDOWN_MINUTES = intPreferencesKey("cooldown_minutes")
        val PAGE_ID = stringPreferencesKey("page_id")
        val PAGE_NAME = stringPreferencesKey("page_name")
        val PAGE_ACCESS_TOKEN = stringPreferencesKey("page_access_token")
        val PAGE_API_ENABLED = booleanPreferencesKey("page_api_enabled")
    }

    val settingsFlow: Flow<AutoReplySettings> = dataStore.data.map { prefs ->
        AutoReplySettings(
            isAutoReplyEnabled = prefs[Keys.AUTO_REPLY_ENABLED] ?: true,
            defaultReplyMessage = prefs[Keys.DEFAULT_REPLY_MESSAGE]
                ?: AutoReplySettings.DEFAULT_REPLY_FALLBACK,
            facebookAccountLabel = prefs[Keys.FACEBOOK_ACCOUNT_LABEL] ?: "",
            monitorMessenger = prefs[Keys.MONITOR_MESSENGER] ?: true,
            monitorMessengerLite = prefs[Keys.MONITOR_MESSENGER_LITE] ?: true,
            monitorFacebookApp = prefs[Keys.MONITOR_FACEBOOK_APP] ?: true,
            ignoreGroupChats = prefs[Keys.IGNORE_GROUP_CHATS] ?: true,
            cooldownMinutes = prefs[Keys.COOLDOWN_MINUTES] ?: 5,
            pageId = prefs[Keys.PAGE_ID] ?: "",
            pageName = prefs[Keys.PAGE_NAME] ?: "",
            pageAccessToken = prefs[Keys.PAGE_ACCESS_TOKEN] ?: "",
            pageApiEnabled = prefs[Keys.PAGE_API_ENABLED] ?: false
        )
    }

    suspend fun getSettingsSync(): AutoReplySettings = settingsFlow.first()

    suspend fun setAutoReplyEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_REPLY_ENABLED] = enabled }
    }

    suspend fun setDefaultReplyMessage(message: String) {
        dataStore.edit { it[Keys.DEFAULT_REPLY_MESSAGE] = message }
    }

    suspend fun setFacebookAccountLabel(label: String) {
        dataStore.edit { it[Keys.FACEBOOK_ACCOUNT_LABEL] = label }
    }

    suspend fun setMonitorMessenger(enabled: Boolean) {
        dataStore.edit { it[Keys.MONITOR_MESSENGER] = enabled }
    }

    suspend fun setMonitorMessengerLite(enabled: Boolean) {
        dataStore.edit { it[Keys.MONITOR_MESSENGER_LITE] = enabled }
    }

    suspend fun setMonitorFacebookApp(enabled: Boolean) {
        dataStore.edit { it[Keys.MONITOR_FACEBOOK_APP] = enabled }
    }

    suspend fun setIgnoreGroupChats(ignore: Boolean) {
        dataStore.edit { it[Keys.IGNORE_GROUP_CHATS] = ignore }
    }

    suspend fun setCooldownMinutes(minutes: Int) {
        dataStore.edit { it[Keys.COOLDOWN_MINUTES] = minutes }
    }

    suspend fun savePageCredentials(pageId: String, pageName: String, accessToken: String) {
        dataStore.edit {
            it[Keys.PAGE_ID] = pageId
            it[Keys.PAGE_NAME] = pageName
            it[Keys.PAGE_ACCESS_TOKEN] = accessToken
        }
    }

    suspend fun clearPageCredentials() {
        dataStore.edit {
            it[Keys.PAGE_ID] = ""
            it[Keys.PAGE_NAME] = ""
            it[Keys.PAGE_ACCESS_TOKEN] = ""
            it[Keys.PAGE_API_ENABLED] = false
        }
    }

    suspend fun setPageApiEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.PAGE_API_ENABLED] = enabled }
    }
}
