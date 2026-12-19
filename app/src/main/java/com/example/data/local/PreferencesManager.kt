package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.ui.theme.ZenithAccent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.zenithPrefs: DataStore<Preferences> by preferencesDataStore(name = "zenith_settings")

data class UserPreferences(
  val isArabic: Boolean = true,
  val themeMode: String = "system", // light | dark | system
  val accent: ZenithAccent = ZenithAccent.EMERALD,
  val serverUrl: String = BuildConfig.ZENITH_API_BASE_URL.ifBlank { "http://10.0.2.2:3000" },
  val authToken: String = "",
  val userId: String = "local_me",
  val userDisplayName: String = "مستخدم زينيث",
  val userUsername: String = "zenith_user",
  val userEmail: String = "",
  val userBio: String = "متاح على Zenith Messenger",
  val privacyLastSeen: String = "everyone",
  val privacyAvatar: String = "everyone",
  val privacyStatus: String = "contacts",
  val readReceipts: Boolean = true,
  val notificationsEnabled: Boolean = true,
  val mediaAutoDownload: String = "wifi",
  val isSignedIn: Boolean = false,
)

class PreferencesManager(private val context: Context) {
  private object Keys {
    val IS_ARABIC = booleanPreferencesKey("is_arabic")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ACCENT = stringPreferencesKey("accent")
    val SERVER_URL = stringPreferencesKey("server_url")
    val AUTH_TOKEN = stringPreferencesKey("auth_token")
    val USER_ID = stringPreferencesKey("user_id")
    val DISPLAY_NAME = stringPreferencesKey("display_name")
    val USERNAME = stringPreferencesKey("username")
    val EMAIL = stringPreferencesKey("email")
    val BIO = stringPreferencesKey("bio")
    val PRIVACY_LAST_SEEN = stringPreferencesKey("privacy_last_seen")
    val PRIVACY_AVATAR = stringPreferencesKey("privacy_avatar")
    val PRIVACY_STATUS = stringPreferencesKey("privacy_status")
    val READ_RECEIPTS = booleanPreferencesKey("read_receipts")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val MEDIA_AUTO_DOWNLOAD = stringPreferencesKey("media_auto_download")
    val IS_SIGNED_IN = booleanPreferencesKey("is_signed_in")
  }

  val prefsFlow: Flow<UserPreferences> = context.zenithPrefs.data.map { p ->
    val accentName = p[Keys.ACCENT] ?: ZenithAccent.EMERALD.name
    UserPreferences(
      isArabic = p[Keys.IS_ARABIC] ?: true,
      themeMode = p[Keys.THEME_MODE] ?: "system",
      accent = ZenithAccent.entries.firstOrNull { it.name == accentName } ?: ZenithAccent.EMERALD,
      serverUrl = p[Keys.SERVER_URL] ?: BuildConfig.ZENITH_API_BASE_URL.ifBlank { "http://10.0.2.2:3000" },
      authToken = p[Keys.AUTH_TOKEN] ?: "",
      userId = p[Keys.USER_ID] ?: "local_me",
      userDisplayName = p[Keys.DISPLAY_NAME] ?: "مستخدم زينيث",
      userUsername = p[Keys.USERNAME] ?: "zenith_user",
      userEmail = p[Keys.EMAIL] ?: "",
      userBio = p[Keys.BIO] ?: "متاح على Zenith Messenger",
      privacyLastSeen = p[Keys.PRIVACY_LAST_SEEN] ?: "everyone",
      privacyAvatar = p[Keys.PRIVACY_AVATAR] ?: "everyone",
      privacyStatus = p[Keys.PRIVACY_STATUS] ?: "contacts",
      readReceipts = p[Keys.READ_RECEIPTS] ?: true,
      notificationsEnabled = p[Keys.NOTIFICATIONS_ENABLED] ?: true,
      mediaAutoDownload = p[Keys.MEDIA_AUTO_DOWNLOAD] ?: "wifi",
      isSignedIn = p[Keys.IS_SIGNED_IN] ?: false,
    )
  }

  suspend fun setLanguage(isArabic: Boolean) = context.zenithPrefs.edit { it[Keys.IS_ARABIC] = isArabic }
  suspend fun setThemeMode(mode: String) = context.zenithPrefs.edit { it[Keys.THEME_MODE] = mode }
  suspend fun setAccent(accent: ZenithAccent) = context.zenithPrefs.edit { it[Keys.ACCENT] = accent.name }
  suspend fun setServerUrl(url: String) = context.zenithPrefs.edit { it[Keys.SERVER_URL] = url.trim().trimEnd('/') }
  suspend fun updateProfile(displayName: String, bio: String) = context.zenithPrefs.edit {
    it[Keys.DISPLAY_NAME] = displayName
    it[Keys.BIO] = bio
  }
  suspend fun setPrivacy(lastSeen: String, avatar: String, status: String, readReceipts: Boolean) =
    context.zenithPrefs.edit {
      it[Keys.PRIVACY_LAST_SEEN] = lastSeen
      it[Keys.PRIVACY_AVATAR] = avatar
      it[Keys.PRIVACY_STATUS] = status
      it[Keys.READ_RECEIPTS] = readReceipts
    }
  suspend fun setNotifications(enabled: Boolean) = context.zenithPrefs.edit {
    it[Keys.NOTIFICATIONS_ENABLED] = enabled
  }
  suspend fun setMediaAutoDownload(mode: String) = context.zenithPrefs.edit {
    it[Keys.MEDIA_AUTO_DOWNLOAD] = mode
  }
  suspend fun saveSession(token: String, userId: String, email: String, username: String, displayName: String) =
    context.zenithPrefs.edit {
      it[Keys.AUTH_TOKEN] = token
      it[Keys.USER_ID] = userId
      it[Keys.EMAIL] = email
      it[Keys.USERNAME] = username
      it[Keys.DISPLAY_NAME] = displayName
      it[Keys.IS_SIGNED_IN] = true
    }
  suspend fun enterLocalMode(displayName: String = "مستخدم زينيث", email: String = "") =
    context.zenithPrefs.edit {
      it[Keys.IS_SIGNED_IN] = true
      it[Keys.DISPLAY_NAME] = displayName
      if (email.isNotBlank()) it[Keys.EMAIL] = email
    }
  suspend fun logout() = context.zenithPrefs.edit {
    it[Keys.AUTH_TOKEN] = ""
    it[Keys.IS_SIGNED_IN] = false
  }
}
