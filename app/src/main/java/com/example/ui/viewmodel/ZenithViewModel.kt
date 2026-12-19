package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ZenithApplication
import com.example.data.local.*
import com.example.data.remote.ConnectionState
import com.example.ui.theme.ZenithAccent
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppRoute { SPLASH, AUTH, HOME, CHAT, SEARCH, CONTACTS, SETTINGS, PROFILE, PRIVACY, NOTIFICATIONS, STORAGE, DEVICES, CALL }
enum class HomeTab { CHATS, UPDATES, COMMUNITIES, CALLS }
enum class ChatFilter { ALL, UNREAD, GROUPS, FAVORITES }

data class ActiveCallState(
  val peerName: String,
  val initials: String,
  val colorHex: Long,
  val isVideo: Boolean,
  val isMuted: Boolean = false,
  val isSpeaker: Boolean = false,
  val isCameraOff: Boolean = false,
  val statusText: String = "جارٍ الإشارة عبر WebRTC Signaling...",
)

class ZenithViewModel(application: Application) : AndroidViewModel(application) {
  private val repo = (application as ZenithApplication).repository
  private val prefs = repo.prefs

  val userPrefs: StateFlow<UserPreferences> = prefs.prefsFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

  val connectionState: StateFlow<ConnectionState> = repo.wsClient.state

  val conversations: StateFlow<List<ConversationEntity>> = repo.conversations
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val statuses: StateFlow<List<StatusEntity>> = repo.statuses
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val calls: StateFlow<List<CallRecordEntity>> = repo.calls
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val contacts: StateFlow<List<ContactEntity>> = repo.contacts
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _route = MutableStateFlow(AppRoute.SPLASH)
  val route: StateFlow<AppRoute> = _route.asStateFlow()

  private val _activeTab = MutableStateFlow(HomeTab.CHATS)
  val activeTab: StateFlow<HomeTab> = _activeTab.asStateFlow()

  private val _chatFilter = MutableStateFlow(ChatFilter.ALL)
  val chatFilter: StateFlow<ChatFilter> = _chatFilter.asStateFlow()

  private val _selectedChatId = MutableStateFlow<String?>(null)
  val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _searchResults = MutableStateFlow<List<MessageEntity>>(emptyList())
  val searchResults: StateFlow<List<MessageEntity>> = _searchResults.asStateFlow()

  private val _authMessage = MutableStateFlow<String?>(null)
  val authMessage: StateFlow<String?> = _authMessage.asStateFlow()

  private val _authLoading = MutableStateFlow(false)
  val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

  private val _serverTestMessage = MutableStateFlow<String?>(null)
  val serverTestMessage: StateFlow<String?> = _serverTestMessage.asStateFlow()

  private val _messageCount = MutableStateFlow(0)
  val messageCount: StateFlow<Int> = _messageCount.asStateFlow()

  private val _activeCall = MutableStateFlow<ActiveCallState?>(null)
  val activeCall: StateFlow<ActiveCallState?> = _activeCall.asStateFlow()

  val selectedConversation: StateFlow<ConversationEntity?> = combine(conversations, _selectedChatId) { list, id ->
    list.firstOrNull { it.id == id }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  val activeMessages: StateFlow<List<MessageEntity>> = _selectedChatId
    .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeMessages(id) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  init {
    viewModelScope.launch {
      repo.seedInitialLocalDataIfEmpty()
      _messageCount.value = repo.getMessageCount()
      kotlinx.coroutines.delay(950)
      _route.value = if (userPrefs.value.isSignedIn) AppRoute.HOME else AppRoute.AUTH
      if (userPrefs.value.authToken.isNotBlank()) {
        repo.wsClient.connect(userPrefs.value.serverUrl, userPrefs.value.authToken)
      }
    }
  }

  fun navigate(target: AppRoute) { _route.value = target }
  fun selectTab(tab: HomeTab) { _activeTab.value = tab }
  fun setChatFilter(filter: ChatFilter) { _chatFilter.value = filter }

  fun openChat(convId: String) {
    _selectedChatId.value = convId
    _route.value = AppRoute.CHAT
    viewModelScope.launch { repo.clearUnread(convId) }
  }

  fun backToHome() { _route.value = AppRoute.HOME }
  fun backToSettings() { _route.value = AppRoute.SETTINGS }

  fun clearAuthMessage() { _authMessage.value = null }

  fun login(serverUrl: String, email: String, password: String) {
    if (email.isBlank() || password.isBlank()) {
      _authMessage.value = if (userPrefs.value.isArabic) "أدخل البريد الإلكتروني وكلمة المرور" else "Enter email and password"
      return
    }
    viewModelScope.launch {
      _authLoading.value = true
      _authMessage.value = null
      val res = repo.login(serverUrl, email.trim(), password)
      _authLoading.value = false
      if (res.isSuccess) {
        _route.value = AppRoute.HOME
      } else {
        _authMessage.value = res.exceptionOrNull()?.message ?: "Login failed"
      }
    }
  }

  fun register(serverUrl: String, email: String, password: String, displayName: String, username: String) {
    viewModelScope.launch {
      _authLoading.value = true
      _authMessage.value = null
      val res = repo.register(serverUrl, email.trim(), password, displayName.trim(), username.trim())
      _authLoading.value = false
      if (res.isSuccess) _route.value = AppRoute.HOME
      else _authMessage.value = res.exceptionOrNull()?.message ?: "Registration failed"
    }
  }

  fun continueLocalMode(name: String = "") {
    viewModelScope.launch {
      val display = name.ifBlank { if (userPrefs.value.isArabic) "مستخدم زينيث" else "Zenith User" }
      prefs.enterLocalMode(display)
      _route.value = AppRoute.HOME
    }
  }

  fun logout() {
    viewModelScope.launch {
      repo.wsClient.disconnect()
      prefs.logout()
      _route.value = AppRoute.AUTH
    }
  }

  fun sendMessage(
    body: String,
    type: String = "text",
    mediaUri: String? = null,
    mediaDurationSec: Int = 0,
    replyToId: String? = null,
    replyToPreview: String? = null,
  ) {
    val chatId = _selectedChatId.value ?: return
    if (type == "text" && body.isBlank()) return
    viewModelScope.launch {
      repo.sendMessage(chatId, body.trim(), type, mediaUri, mediaDurationSec, replyToId, replyToPreview)
      _messageCount.value = repo.getMessageCount()
    }
  }

  fun editMessage(id: String, body: String) = viewModelScope.launch { repo.editMessage(id, body.trim()) }
  fun deleteMessage(id: String) = viewModelScope.launch { repo.deleteMessage(id) }
  fun togglePinMessage(id: String) = viewModelScope.launch { repo.togglePinMessage(id) }
  fun reactToMessage(msg: MessageEntity, emoji: String) = viewModelScope.launch { repo.addReaction(msg, emoji) }
  fun togglePinConversation(id: String) = viewModelScope.launch { repo.togglePinConversation(id) }
  fun toggleMuteConversation(id: String) = viewModelScope.launch { repo.toggleMuteConversation(id) }
  fun toggleFollowChannel(id: String) = viewModelScope.launch { repo.toggleFollowChannel(id) }
  fun setDisappearing(id: String, seconds: Int) = viewModelScope.launch { repo.setDisappearingTimer(id, seconds) }

  fun createNewChat(title: String, type: String = "direct") {
    if (title.isBlank()) return
    viewModelScope.launch {
      val conv = repo.createConversation(title.trim(), type)
      openChat(conv.id)
    }
  }

  fun createStatus(text: String, bgHex: Long) {
    if (text.isBlank()) return
    viewModelScope.launch { repo.createStatus(text.trim(), bgHex) }
  }

  fun markStatusViewed(id: String) = viewModelScope.launch { repo.markStatusViewed(id) }
  fun reactStatus(id: String) = viewModelScope.launch { repo.reactStatus(id) }

  fun startCall(name: String, initials: String, colorHex: Long, isVideo: Boolean) {
    _activeCall.value = ActiveCallState(name, initials, colorHex, isVideo)
    _route.value = AppRoute.CALL
    viewModelScope.launch {
      repo.logCall(name, initials, colorHex, if (isVideo) "video" else "voice", "outgoing", 0)
    }
  }

  fun toggleCallMute() { _activeCall.value = _activeCall.value?.let { it.copy(isMuted = !it.isMuted) } }
  fun toggleCallSpeaker() { _activeCall.value = _activeCall.value?.let { it.copy(isSpeaker = !it.isSpeaker) } }
  fun toggleCallCamera() { _activeCall.value = _activeCall.value?.let { it.copy(isCameraOff = !it.isCameraOff) } }
  fun endCall() {
    _activeCall.value = null
    _route.value = AppRoute.HOME
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
    viewModelScope.launch { _searchResults.value = repo.searchGlobal(query) }
  }

  fun setLanguage(isArabic: Boolean) = viewModelScope.launch { prefs.setLanguage(isArabic) }
  fun setThemeMode(mode: String) = viewModelScope.launch { prefs.setThemeMode(mode) }
  fun setAccent(accent: ZenithAccent) = viewModelScope.launch { prefs.setAccent(accent) }
  fun updateProfile(name: String, bio: String) = viewModelScope.launch { prefs.updateProfile(name, bio) }
  fun updatePrivacy(lastSeen: String, avatar: String, status: String, readReceipts: Boolean) =
    viewModelScope.launch { prefs.setPrivacy(lastSeen, avatar, status, readReceipts) }
  fun setNotifications(enabled: Boolean) = viewModelScope.launch { prefs.setNotifications(enabled) }
  fun setMediaAutoDownload(mode: String) = viewModelScope.launch { prefs.setMediaAutoDownload(mode) }

  fun testServer(url: String) {
    viewModelScope.launch {
      prefs.setServerUrl(url)
      val res = repo.checkServerHealth(url)
      _serverTestMessage.value = if (res.isSuccess) {
        val h = res.getOrThrow()
        "✅ Connected: ${h.service} v${h.version} (Supabase: ${h.supabaseConfigured})"
      } else {
        "⚠️ Offline: ${res.exceptionOrNull()?.message ?: "Unreachable"}"
      }
    }
  }

  fun refreshStats() = viewModelScope.launch { _messageCount.value = repo.getMessageCount() }
  fun clearMessageCache() = viewModelScope.launch {
    repo.clearCache()
    repo.seedInitialLocalDataIfEmpty()
    _messageCount.value = repo.getMessageCount()
  }
}
