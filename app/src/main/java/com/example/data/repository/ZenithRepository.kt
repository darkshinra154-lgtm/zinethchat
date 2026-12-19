package com.example.data.repository

import com.example.data.local.*
import com.example.data.remote.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

class ZenithRepository(
  private val dao: ZenithDao,
  val prefs: PreferencesManager,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val wsClient = ZenithWebSocketClient { event, data ->
    scope.launch { handleSocketEvent(event, data) }
  }

  val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()
  val statuses: Flow<List<StatusEntity>> = dao.observeActiveStatuses(System.currentTimeMillis() - 86_400_000L)
  val calls: Flow<List<CallRecordEntity>> = dao.observeCalls()
  val contacts: Flow<List<ContactEntity>> = dao.observeContacts()

  fun observeMessages(conversationId: String): Flow<List<MessageEntity>> = dao.observeMessages(conversationId)

  suspend fun seedInitialLocalDataIfEmpty() {
    if (dao.getMessageCount() > 0) return
    val now = System.currentTimeMillis()

    val seededContacts = listOf(
      ContactEntity("u_sara", "سارة المنصور", "sara_m", "مهندسة برمجيات • متاحة", "س", 0xFF0E7490, isOnline = true, isVerified = true),
      ContactEntity("u_omar", "عمر خالد", "omar_k", "في العمل 🚀", "ع", 0xFF008069, isOnline = true),
      ContactEntity("u_lina", "لينا حسن", "lina_h", "تصميم UI/UX ✨", "ل", 0xFF7C3AED, isOnline = false),
      ContactEntity("u_youssef", "يوسف علي", "youssef_a", "أطور بوتات Zenith SDK", "ي", 0xFFB45309, isOnline = true),
      ContactEntity("u_bot", "Zenith Assistant Bot", "zenith_bot", "بوت اختبار الأوامر الرسمي", "Z", 0xFF059669, isOnline = true, isVerified = true),
    )
    dao.upsertContacts(seededContacts)

    val seededConvs = listOf(
      ConversationEntity(
        id = "c_sara", type = "direct", title = "سارة المنصور", subtitle = "متصلة الآن",
        avatarInitials = "س", avatarColorHex = 0xFF0E7490,
        lastMessagePreview = "تم رفع تحديث المزامنة الجديدة على الخادم ✓",
        lastMessageTime = now - 120_000L, unreadCount = 2, isPinned = true, isOnline = true, isFavorite = true, isVerified = true,
      ),
      ConversationEntity(
        id = "c_group_dev", type = "group", title = "فريق تطوير Zenith 🚀", subtitle = "عمر، سارة، يوسف +12",
        avatarInitials = "Z", avatarColorHex = 0xFF008069,
        lastMessagePreview = "عمر: اختبرت إضافة !ping وزمن الاستجابة 18ms!",
        lastMessageTime = now - 600_000L, unreadCount = 5, isPinned = true, memberCount = 15, isFavorite = true, communityId = "comm_zenith",
      ),
      ConversationEntity(
        id = "c_omar", type = "direct", title = "عمر خالد", subtitle = "آخر ظهور قبل 5 د",
        avatarInitials = "ع", avatarColorHex = 0xFF0F766E,
        lastMessagePreview = "هل نبدأ مكالمة الفيديو لمراجعة التصميم؟",
        lastMessageTime = now - 3_200_000L, unreadCount = 0, isOnline = true,
      ),
      ConversationEntity(
        id = "c_bot", type = "direct", title = "Zenith Bot (@zenith_bot)", subtitle = "بوت SDK رسمي",
        avatarInitials = "🤖", avatarColorHex = 0xFF059669,
        lastMessagePreview = "اكتب !ping أو !info لاختبار أوامر الإضافات",
        lastMessageTime = now - 7_200_000L, isOnline = true, isVerified = true,
      ),
      ConversationEntity(
        id = "c_ch_news", type = "channel", title = "أخبار Zenith الرسمية", subtitle = "24.8K مشترك",
        avatarInitials = "Z", avatarColorHex = 0xFF047857,
        lastMessagePreview = "إطلاق النسخة 1.0 مع دعم Supabase وTermux وSDK!",
        lastMessageTime = now - 14_400_000L, isVerified = true, memberCount = 24800, isFollowing = true,
      ),
      ConversationEntity(
        id = "c_ch_sdk", type = "channel", title = "مجتمع مطوري البوتات", subtitle = "9.4K مشترك",
        avatarInitials = "SD", avatarColorHex = 0xFF3E4EB8,
        lastMessagePreview = "دليل كتابة إضافات Plugin Loader متاح الآن",
        lastMessageTime = now - 28_000_000L, isVerified = true, memberCount = 9400, isFollowing = false,
      ),
      ConversationEntity(
        id = "c_comm_announce", type = "community_announcement", title = "إعلانات مجتمع Zenith", subtitle = "مجتمع التقنية والمراسلة",
        avatarInitials = "📢", avatarColorHex = 0xFF005C4B,
        lastMessagePreview = "أهلًا بالجميع في مجتمع المطورين العربي!",
        lastMessageTime = now - 40_000_000L, memberCount = 340, isVerified = true, communityId = "comm_zenith",
      ),
    )
    dao.upsertConversations(seededConvs)

    val seededMsgs = listOf(
      MessageEntity("m1", null, "c_sara", "system", "System", false, "system", "المحادثات محمية عبر جلسات مصادقة Supabase RLS.", createdAt = now - 900_000L),
      MessageEntity("m2", null, "c_sara", "u_sara", "سارة المنصور", false, "text", "مرحبًا! هل جربت تشغيل خادم Node.js على Termux اليوم؟", reactions = "❤️", createdAt = now - 720_000L),
      MessageEntity("m3", null, "c_sara", "local_me", "أنت", true, "text", "نعم! اشتغل فورًا بأمر npm start وربط لوحة التحكم بسهولة ⚡", status = "read", createdAt = now - 600_000L),
      MessageEntity("m4", null, "c_sara", "u_sara", "سارة المنصور", false, "voice", "رسالة صوتية", mediaDurationSec = 18, createdAt = now - 300_000L),
      MessageEntity("m5", null, "c_sara", "u_sara", "سارة المنصور", false, "text", "تم رفع تحديث المزامنة الجديدة على الخادم ✓", status = "delivered", createdAt = now - 120_000L),

      MessageEntity("mg1", null, "c_group_dev", "u_youssef", "يوسف علي", false, "poll", "ما أول إضافة نبنيها لـ Zenith Bot؟|ردود تلقائية ذكية|أدوات إدارة المجموعات|إحصائيات القنوات", createdAt = now - 1_500_000L),
      MessageEntity("mg2", null, "c_group_dev", "u_omar", "عمر خالد", false, "text", "عمر: اختبرت إضافة !ping وزمن الاستجابة 18ms!", reactions = "🔥,👍", isPinned = true, createdAt = now - 600_000L),
      MessageEntity("mg3", null, "c_group_dev", "local_me", "أنت", true, "location", "مقر فريق التطوير • 24.7136° N, 46.6753° E", status = "read", createdAt = now - 400_000L),

      MessageEntity("mb1", null, "c_bot", "u_bot", "Zenith Bot", false, "interactive", "مرحبًا بك في Zenith SDK! اختر أمرًا لتجربته الآن:|!ping|!info|!help", createdAt = now - 7_200_000L),
      MessageEntity("mo1", null, "c_omar", "u_omar", "عمر خالد", false, "text", "هل نبدأ مكالمة الفيديو لمراجعة التصميم؟", createdAt = now - 3_200_000L),
      MessageEntity("mc1", null, "c_ch_news", "u_bot", "أخبار Zenith", false, "text", "إطلاق النسخة 1.0 مع دعم كامل للغة العربية RTL، وقاعدة بيانات Supabase، وSDK لبناء البوتات والإضافات.", reactions = "🚀,❤️,👏", createdAt = now - 14_400_000L),
      MessageEntity("mc2", null, "c_ch_sdk", "u_bot", "مجتمع مطوري البوتات", false, "text", "مثال سريع:\nconst conn = new ZenithClient({ token })\nawait conn.sendText(chatId, 'Hello!')", createdAt = now - 28_000_000L),
      MessageEntity("mca1", null, "c_comm_announce", "u_sara", "إعلانات مجتمع Zenith", false, "text", "أهلًا بالجميع! هذا هو قسم الإعلانات الرسمي لمجتمع المطورين.", createdAt = now - 40_000_000L),
    )
    dao.upsertMessages(seededMsgs)

    dao.upsertStatuses(
      listOf(
        StatusEntity("st1", "u_sara", "سارة المنصور", "س", "text", "أعمل الآن على تحسين سرعة المزامنة في Zenith 🚀", 0xFF0E7490, isViewed = false, viewCount = 19, createdAt = now - 3_600_000L),
        StatusEntity("st2", "u_omar", "عمر خالد", "ع", "text", "صباح الخير جميعًا ✨ يوم جميل للتطوير", 0xFF008069, isViewed = false, viewCount = 11, createdAt = now - 7_200_000L),
        StatusEntity("st3", "u_youssef", "يوسف علي", "ي", "text", "تم نشر إضافة Plugin Loader جديدة 🎉", 0xFF4338CA, isViewed = true, viewCount = 27, createdAt = now - 12_000_000L),
      )
    )

    dao.upsertCalls(
      listOf(
        CallRecordEntity("cl1", "سارة المنصور", "س", 0xFF0E7490, "video", "incoming", 412, now - 5_400_000L),
        CallRecordEntity("cl2", "عمر خالد", "ع", 0xFF0F766E, "voice", "missed", 0, now - 18_000_000L),
        CallRecordEntity("cl3", "فريق تطوير Zenith 🚀", "Z", 0xFF008069, "group_voice", "outgoing", 1280, now - 86_400_000L),
      )
    )
  }

  private suspend fun handleSocketEvent(event: String, data: JSONObject) {
    when (event) {
      "message.upsert" -> {
        val id = data.optString("id", UUID.randomUUID().toString())
        val convId = data.optString("conversationId", "")
        val body = data.optString("body", "")
        val type = data.optString("type", "text")
        val senderId = data.optString("senderId", "")
        val currentPrefs = prefs.prefsFlow.first()
        if (convId.isNotEmpty()) {
          dao.upsertMessage(
            MessageEntity(
              id = id,
              clientTempId = data.optString("clientTempId").ifBlank { null },
              conversationId = convId,
              senderId = senderId,
              senderName = data.optString("senderUsername", "Member"),
              isOutgoing = senderId == currentPrefs.userId,
              type = type,
              body = body,
              status = "delivered",
              createdAt = System.currentTimeMillis(),
            )
          )
          dao.updateConversationPreview(convId, if (type == "text") body else "[$type]", System.currentTimeMillis())
        }
      }
      "message.delete" -> {
        val id = data.optString("id", "")
        if (id.isNotEmpty()) dao.deleteMessageForEveryone(id)
      }
    }
  }

  suspend fun checkServerHealth(serverUrl: String): Result<HealthResponse> = runCatching {
    ZenithApiFactory.create(serverUrl).health()
  }

  suspend fun login(serverUrl: String, email: String, password: String): Result<AuthResponse> = runCatching {
    val api = ZenithApiFactory.create(serverUrl)
    val res = api.login(AuthRequest(email = email, password = password))
    val user = res.user
    prefs.setServerUrl(serverUrl)
    prefs.saveSession(
      token = res.token,
      userId = user?.id ?: "user",
      email = user?.email ?: email,
      username = user?.username ?: email.substringBefore("@"),
      displayName = user?.displayName?.ifBlank { user.username } ?: email.substringBefore("@"),
    )
    wsClient.connect(serverUrl, res.token)
    flushOutbox()
    res
  }

  suspend fun register(serverUrl: String, email: String, password: String, displayName: String, username: String): Result<AuthResponse> = runCatching {
    val api = ZenithApiFactory.create(serverUrl)
    val res = api.register(AuthRequest(email = email, password = password, displayName = displayName, username = username))
    val user = res.user
    prefs.setServerUrl(serverUrl)
    prefs.saveSession(
      token = res.token,
      userId = user?.id ?: "user",
      email = user?.email ?: email,
      username = user?.username ?: username,
      displayName = user?.displayName?.ifBlank { displayName } ?: displayName,
    )
    wsClient.connect(serverUrl, res.token)
    res
  }

  suspend fun sendMessage(
    conversationId: String,
    body: String,
    type: String = "text",
    mediaUri: String? = null,
    mediaDurationSec: Int = 0,
    replyToId: String? = null,
    replyToPreview: String? = null,
  ) {
    val currentPrefs = prefs.prefsFlow.first()
    val tempId = "tmp_${UUID.randomUUID()}"
    val now = System.currentTimeMillis()
    val preview = when (type) {
      "image" -> "📷 صورة"
      "voice" -> "🎤 رسالة صوتية (${mediaDurationSec}ث)"
      "location" -> "📍 موقع جغرافي"
      "poll" -> "📊 استطلاع رأي"
      "document" -> "📄 مستند"
      else -> body
    }

    val localMsg = MessageEntity(
      id = tempId,
      clientTempId = tempId,
      conversationId = conversationId,
      senderId = currentPrefs.userId,
      senderName = currentPrefs.userDisplayName,
      isOutgoing = true,
      type = type,
      body = body,
      mediaUri = mediaUri,
      mediaDurationSec = mediaDurationSec,
      replyToId = replyToId,
      replyToPreview = replyToPreview,
      status = if (currentPrefs.authToken.isNotBlank()) "pending" else "delivered",
      createdAt = now,
    )
    dao.upsertMessage(localMsg)
    dao.updateConversationPreview(conversationId, preview, now)

    // Built-in local response for Zenith Bot commands when chatting with @zenith_bot
    if (conversationId == "c_bot" && body.startsWith("!")) {
      val replyText = when {
        body.startsWith("!ping") -> "Pong! ⚡ الاتصال المحلي جاهز (12ms)"
        body.startsWith("!info") -> "🤖 Zenith Bot SDK v1.0.0\nالخادم: ${currentPrefs.serverUrl}\nالحالة: ${wsClient.state.value.name}"
        body.startsWith("!help") -> "الأوامر المتاحة:\n• !ping — اختبار الاستجابة\n• !info — معلومات النظام\n• !help — قائمة الأوامر"
        else -> "أمر غير معروف. جرب !help"
      }
      dao.upsertMessage(
        MessageEntity(
          id = "bot_${UUID.randomUUID()}",
          conversationId = conversationId,
          senderId = "u_bot",
          senderName = "Zenith Bot",
          isOutgoing = false,
          type = "text",
          body = replyText,
          replyToId = tempId,
          replyToPreview = body,
          createdAt = now + 250L,
        )
      )
      dao.updateConversationPreview(conversationId, replyText.lineSequence().first(), now + 250L)
      return
    }

    // Attempt live server sync or enqueue into Outbox for retry
    if (currentPrefs.authToken.isNotBlank()) {
      val result = runCatching {
        ZenithApiFactory.create(currentPrefs.serverUrl).sendMessage(
          bearer = "Bearer ${currentPrefs.authToken}",
          body = SendMessageRequest(
            conversationId = conversationId,
            clientTempId = tempId,
            type = type,
            body = body,
            replyToId = replyToId,
          ),
        )
      }
      if (result.isSuccess) {
        dao.updateMessageStatus(tempId, "delivered")
      } else {
        dao.enqueueOutbox(OutboxOpEntity(tempId, conversationId, type, body, replyToId))
        dao.updateMessageStatus(tempId, "sent")
      }
    }
  }

  suspend fun flushOutbox() {
    val currentPrefs = prefs.prefsFlow.first()
    if (currentPrefs.authToken.isBlank()) return
    val api = ZenithApiFactory.create(currentPrefs.serverUrl)
    for (op in dao.getPendingOutbox()) {
      val ok = runCatching {
        api.sendMessage(
          bearer = "Bearer ${currentPrefs.authToken}",
          body = SendMessageRequest(op.conversationId, op.clientTempId, op.type, op.body, op.replyToId),
        )
      }.isSuccess
      if (ok) {
        dao.removeOutbox(op.clientTempId)
        dao.updateMessageStatus(op.clientTempId, "delivered")
      }
    }
  }

  suspend fun createConversation(title: String, type: String = "direct", subtitle: String = ""): ConversationEntity {
    val conv = ConversationEntity(
      id = "c_${UUID.randomUUID().toString().take(8)}",
      type = type,
      title = title,
      subtitle = subtitle.ifBlank { if (type == "group") "مجموعة جديدة" else if (type == "channel") "قناة جديدة" else "متصل الآن" },
      avatarInitials = title.trim().take(1).ifBlank { "Z" },
      avatarColorHex = listOf(0xFF008069, 0xFF0E7490, 0xFF4338CA, 0xFFB45309, 0xFF059669).random(),
      lastMessagePreview = if (type == "group") "تم إنشاء المجموعة" else "ابدأ المحادثة الآن",
      lastMessageTime = System.currentTimeMillis(),
      memberCount = if (type == "group") 3 else if (type == "channel") 1 else 2,
    )
    dao.upsertConversation(conv)
    return conv
  }

  suspend fun createStatus(text: String, backgroundHex: Long) {
    val p = prefs.prefsFlow.first()
    dao.upsertStatus(
      StatusEntity(
        id = "st_${UUID.randomUUID().toString().take(8)}",
        userId = p.userId,
        authorName = p.userDisplayName,
        avatarInitials = p.userDisplayName.take(1).ifBlank { "أ" },
        textContent = text,
        backgroundHex = backgroundHex,
      )
    )
  }

  suspend fun logCall(peerName: String, initials: String, colorHex: Long, callType: String, direction: String = "outgoing", durationSec: Int = 0) {
    dao.upsertCall(
      CallRecordEntity(
        id = "cl_${UUID.randomUUID().toString().take(8)}",
        peerName = peerName,
        peerInitials = initials,
        avatarColorHex = colorHex,
        callType = callType,
        direction = direction,
        durationSeconds = durationSec,
        timestamp = System.currentTimeMillis(),
      )
    )
  }

  suspend fun searchGlobal(query: String): List<MessageEntity> =
    if (query.isBlank()) emptyList() else dao.searchMessages(query.trim())

  suspend fun searchInChat(convId: String, query: String): List<MessageEntity> =
    if (query.isBlank()) emptyList() else dao.searchMessagesInChat(convId, query.trim())

  suspend fun editMessage(id: String, newBody: String) = dao.editMessage(id, newBody)
  suspend fun deleteMessage(id: String) = dao.deleteMessageForEveryone(id)
  suspend fun togglePinMessage(id: String) = dao.togglePinMessage(id)
  suspend fun addReaction(msg: MessageEntity, emoji: String) {
    val set = msg.reactions.split(",").filter { it.isNotBlank() }.toMutableSet()
    if (!set.add(emoji)) set.remove(emoji)
    dao.updateReactions(msg.id, set.joinToString(","))
  }

  suspend fun clearUnread(convId: String) = dao.clearUnread(convId)
  suspend fun togglePinConversation(convId: String) = dao.togglePinConversation(convId)
  suspend fun toggleMuteConversation(convId: String) = dao.toggleMuteConversation(convId)
  suspend fun toggleFollowChannel(convId: String) = dao.toggleFollowChannel(convId)
  suspend fun setDisappearingTimer(convId: String, seconds: Int) = dao.setDisappearingTimer(convId, seconds)
  suspend fun markStatusViewed(id: String) = dao.markStatusViewed(id)
  suspend fun reactStatus(id: String) = dao.incrementStatusReaction(id)
  suspend fun toggleMuteStatus(id: String) = dao.toggleMuteStatus(id)
  suspend fun getMessageCount(): Int = dao.getMessageCount()
  suspend fun clearCache() = dao.clearAllMessages()
}
