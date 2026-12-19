package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.screens.*
import com.example.ui.theme.ZenithTheme
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.ZenithViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      ZenithAppRoot()
    }
  }
}

@Composable
fun ZenithAppRoot(vm: ZenithViewModel = viewModel()) {
  val prefs by vm.userPrefs.collectAsStateWithLifecycle()
  val route by vm.route.collectAsStateWithLifecycle()
  val activeTab by vm.activeTab.collectAsStateWithLifecycle()
  val chatFilter by vm.chatFilter.collectAsStateWithLifecycle()
  val conversations by vm.conversations.collectAsStateWithLifecycle()
  val selectedConv by vm.selectedConversation.collectAsStateWithLifecycle()
  val messages by vm.activeMessages.collectAsStateWithLifecycle()
  val statuses by vm.statuses.collectAsStateWithLifecycle()
  val calls by vm.calls.collectAsStateWithLifecycle()
  val contacts by vm.contacts.collectAsStateWithLifecycle()
  val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
  val searchResults by vm.searchResults.collectAsStateWithLifecycle()
  val connectionState by vm.connectionState.collectAsStateWithLifecycle()
  val authLoading by vm.authLoading.collectAsStateWithLifecycle()
  val authMessage by vm.authMessage.collectAsStateWithLifecycle()
  val serverTestMsg by vm.serverTestMessage.collectAsStateWithLifecycle()
  val messageCount by vm.messageCount.collectAsStateWithLifecycle()
  val activeCall by vm.activeCall.collectAsStateWithLifecycle()

  val isDark = when (prefs.themeMode) {
    "dark" -> true
    "light" -> false
    else -> isSystemInDarkTheme()
  }
  val strings = if (prefs.isArabic) ArabicStrings else EnglishStrings

  ZenithTheme(darkTheme = isDark, isArabic = prefs.isArabic, accent = prefs.accent) {
    when (route) {
      AppRoute.SPLASH -> SplashScreen(s = strings)

      AppRoute.AUTH -> AuthScreen(
        s = strings,
        isArabic = prefs.isArabic,
        defaultServerUrl = prefs.serverUrl,
        isLoading = authLoading,
        errorMessage = authMessage,
        onToggleLanguage = { vm.setLanguage(!prefs.isArabic) },
        onLogin = vm::login,
        onRegister = vm::register,
        onContinueLocal = { vm.continueLocalMode() },
        onClearError = vm::clearAuthMessage,
      )

      AppRoute.HOME -> HomeScaffold(
        s = strings,
        prefs = prefs,
        connectionState = connectionState,
        activeTab = activeTab,
        chatFilter = chatFilter,
        conversations = conversations,
        statuses = statuses,
        calls = calls,
        onSelectTab = vm::selectTab,
        onSelectFilter = vm::setChatFilter,
        onOpenChat = vm::openChat,
        onTogglePinConv = vm::togglePinConversation,
        onToggleMuteConv = vm::toggleMuteConversation,
        onCreateConversation = vm::createNewChat,
        onCreateStatus = vm::createStatus,
        onViewStatus = vm::markStatusViewed,
        onReactStatus = vm::reactStatus,
        onToggleFollow = vm::toggleFollowChannel,
        onStartCall = vm::startCall,
        onNavigate = vm::navigate,
        onToggleLanguage = { vm.setLanguage(!prefs.isArabic) },
      )

      AppRoute.CHAT -> {
        val conv = selectedConv
        if (conv != null) {
          ChatDetailScreen(
            s = strings,
            isArabic = prefs.isArabic,
            conversation = conv,
            messages = messages,
            onBack = vm::backToHome,
            onSend = vm::sendMessage,
            onEdit = vm::editMessage,
            onDelete = vm::deleteMessage,
            onPin = vm::togglePinMessage,
            onReact = vm::reactToMessage,
            onSetDisappearing = { sec -> vm.setDisappearing(conv.id, sec) },
            onStartCall = { isVideo -> vm.startCall(conv.title, conv.avatarInitials, conv.avatarColorHex, isVideo) },
          )
        } else {
          vm.backToHome()
        }
      }

      AppRoute.SEARCH -> GlobalSearchScreen(
        s = strings,
        query = searchQuery,
        results = searchResults,
        onQueryChange = vm::updateSearchQuery,
        onOpenChat = vm::openChat,
        onBack = vm::backToHome,
      )

      AppRoute.CONTACTS -> ContactsScreen(
        s = strings,
        contacts = contacts,
        onStartChat = { c ->
          val existing = conversations.firstOrNull { it.title.contains(c.displayName) }
          if (existing != null) vm.openChat(existing.id) else vm.createNewChat(c.displayName, "direct")
        },
        onBack = vm::backToHome,
      )

      AppRoute.SETTINGS -> SettingsScreen(
        s = strings,
        prefs = prefs,
        serverTestMessage = serverTestMsg,
        onBack = vm::backToHome,
        onNavigate = { target ->
          if (target == AppRoute.STORAGE) vm.refreshStats()
          vm.navigate(target)
        },
        onToggleLanguage = vm::setLanguage,
        onSetThemeMode = vm::setThemeMode,
        onSetAccent = vm::setAccent,
        onTestServer = vm::testServer,
        onLogout = vm::logout,
      )

      AppRoute.PROFILE -> ProfileScreen(s = strings, prefs = prefs, onBack = vm::backToSettings, onSave = vm::updateProfile)
      AppRoute.PRIVACY -> PrivacyScreen(s = strings, prefs = prefs, onBack = vm::backToSettings, onSave = vm::updatePrivacy)
      AppRoute.NOTIFICATIONS -> NotificationsSettingsScreen(s = strings, prefs = prefs, onBack = vm::backToSettings, onToggle = vm::setNotifications)
      AppRoute.STORAGE -> StorageSettingsScreen(s = strings, prefs = prefs, messageCount = messageCount, onBack = vm::backToSettings, onSetAutoDownload = vm::setMediaAutoDownload, onClearCache = vm::clearMessageCache)
      AppRoute.DEVICES -> LinkedDevicesScreen(s = strings, isArabic = prefs.isArabic, onBack = vm::backToSettings)

      AppRoute.CALL -> {
        val call = activeCall
        if (call != null) {
          ActiveCallScreen(
            call = call,
            onToggleMute = vm::toggleCallMute,
            onToggleSpeaker = vm::toggleCallSpeaker,
            onToggleCamera = vm::toggleCallCamera,
            onEnd = vm::endCall,
          )
        } else {
          vm.backToHome()
        }
      }
    }
  }
}
