package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.ui.components.MessageStatusTick
import com.example.ui.components.ZenithAvatar
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTimeShort
import com.example.ui.i18n.ZenithStrings
import com.example.ui.theme.ZenithThemeExtras
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
  s: ZenithStrings,
  isArabic: Boolean,
  conversation: ConversationEntity,
  messages: List<MessageEntity>,
  onBack: () -> Unit,
  onSend: (body: String, type: String, mediaUri: String?, durationSec: Int, replyToId: String?, replyPreview: String?) -> Unit,
  onEdit: (id: String, newBody: String) -> Unit,
  onDelete: (id: String) -> Unit,
  onPin: (id: String) -> Unit,
  onReact: (MessageEntity, String) -> Unit,
  onSetDisappearing: (seconds: Int) -> Unit,
  onStartCall: (isVideo: Boolean) -> Unit,
) {
  BackHandler { onBack() }

  val context = LocalContext.current
  val listState = rememberLazyListState()
  var inputText by remember { mutableStateOf("") }
  var replyTarget by remember { mutableStateOf<MessageEntity?>(null) }
  var editTarget by remember { mutableStateOf<MessageEntity?>(null) }
  var actionTarget by remember { mutableStateOf<MessageEntity?>(null) }
  var showInChatSearch by remember { mutableStateOf(false) }
  var inChatQuery by remember { mutableStateOf("") }
  var showAttachSheet by remember { mutableStateOf(false) }
  var showMenu by remember { mutableStateOf(false) }
  var isRecording by remember { mutableStateOf(false) }
  var recordingSeconds by remember { mutableIntStateOf(0) }
  var playingVoiceId by remember { mutableStateOf<String?>(null) }
  var voiceSpeed by remember { mutableStateOf("1x") }

  // Zero-permission Android Photo Picker (Google Play compliant!)
  val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      onSend(if (isArabic) "صورة مرفقة" else "Attached image", "image", uri.toString(), 0, replyTarget?.id, replyTarget?.body)
      replyTarget = null
    }
  }

  // Runtime permission for voice notes
  val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
    if (granted) {
      isRecording = true
      recordingSeconds = 0
    } else {
      Toast.makeText(context, if (isArabic) "يرجى السماح بصلاحية الميكروفون" else "Microphone permission required", Toast.LENGTH_SHORT).show()
    }
  }

  LaunchedEffect(isRecording) {
    while (isRecording) {
      delay(1000)
      recordingSeconds++
    }
  }

  val displayedMessages = remember(messages, inChatQuery) {
    if (inChatQuery.isBlank()) messages
    else messages.filter { it.body.contains(inChatQuery, ignoreCase = true) }
  }

  LaunchedEffect(displayedMessages.size) {
    if (displayedMessages.isNotEmpty()) {
      listState.animateScrollToItem(displayedMessages.lastIndex)
    }
  }

  val pinnedMessage = remember(messages) { messages.lastOrNull { it.isPinned && !it.isDeleted } }

  Scaffold(
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.primary,
          titleContentColor = Color.White,
          navigationIconContentColor = Color.White,
          actionIconContentColor = Color.White,
        ),
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.copy)
          }
        },
        title = {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ZenithAvatar(
              initials = conversation.avatarInitials,
              colorHex = conversation.avatarColorHex,
              size = 38.dp,
              isOnline = conversation.isOnline,
            )
            Column(modifier = Modifier.weight(1f, fill = false)) {
              Text(conversation.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(
                text = if (conversation.isOnline) s.online else conversation.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
              )
            }
          }
        },
        actions = {
          IconButton(onClick = { onStartCall(true) }) { Icon(Icons.Filled.Videocam, contentDescription = "Video call") }
          IconButton(onClick = { onStartCall(false) }) { Icon(Icons.Filled.Call, contentDescription = "Voice call") }
          Box {
            IconButton(onClick = { showMenu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Options") }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
              DropdownMenuItem(
                text = { Text(if (isArabic) "بحث داخل المحادثة" else "Search in chat") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                onClick = { showInChatSearch = !showInChatSearch; showMenu = false },
              )
              DropdownMenuItem(
                text = { Text("${s.disappearing}: ${if (conversation.disappearingSeconds > 0) "24h" else "Off"}") },
                leadingIcon = { Icon(Icons.Filled.Timer, contentDescription = null) },
                onClick = {
                  onSetDisappearing(if (conversation.disappearingSeconds > 0) 0 else 86400)
                  showMenu = false
                },
              )
            }
          }
        },
      )
    },
    containerColor = ZenithThemeExtras.colors.chatWallpaper,
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding()) {
      AnimatedVisibility(visible = showInChatSearch) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
          OutlinedTextField(
            value = inChatQuery,
            onValueChange = { inChatQuery = it },
            placeholder = { Text(s.searchHint) },
            singleLine = true,
            trailingIcon = {
              IconButton(onClick = { inChatQuery = ""; showInChatSearch = false }) {
                Icon(Icons.Filled.Close, contentDescription = "Close search")
              }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      }

      if (pinnedMessage != null) {
        Surface(
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
          tonalElevation = 1.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Filled.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(pinnedMessage.body, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
          }
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(displayedMessages, key = { it.id }) { msg ->
          MessageBubble(
            msg = msg,
            s = s,
            isPlaying = playingVoiceId == msg.id,
            voiceSpeed = voiceSpeed,
            onToggleVoice = { playingVoiceId = if (playingVoiceId == msg.id) null else msg.id },
            onCycleSpeed = {
              voiceSpeed = when (voiceSpeed) {
                "1x" -> "1.5x"
                "1.5x" -> "2x"
                else -> "1x"
              }
            },
            onTapButton = { cmd -> onSend(cmd, "text", null, 0, msg.id, msg.body) },
            onClick = { if (msg.type != "system" && !msg.isDeleted) actionTarget = msg },
          )
        }
      }

      // Reply / Edit Banner
      AnimatedVisibility(visible = replyTarget != null || editTarget != null) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(modifier = Modifier.width(3.dp).height(34.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                if (editTarget != null) s.edit else "${s.reply}: ${replyTarget?.senderName.orEmpty()}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                editTarget?.body ?: replyTarget?.body.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(onClick = { replyTarget = null; editTarget = null; inputText = "" }) {
              Icon(Icons.Filled.Close, contentDescription = "Cancel")
            }
          }
        }
      }

      // Input Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(26.dp),
          tonalElevation = 2.dp,
          modifier = Modifier.weight(1f),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            IconButton(onClick = { showAttachSheet = true }) {
              Icon(Icons.Filled.AddCircleOutline, contentDescription = "Attach", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (isRecording) {
              Text(
                "● ${formatDuration(recordingSeconds)}  ${if (isArabic) "جارٍ التسجيل..." else "Recording..."}",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(vertical = 12.dp),
              )
            } else {
              TextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text(s.messageHint) },
                colors = TextFieldDefaults.colors(
                  focusedContainerColor = Color.Transparent,
                  unfocusedContainerColor = Color.Transparent,
                  focusedIndicatorColor = Color.Transparent,
                  unfocusedIndicatorColor = Color.Transparent,
                ),
                maxLines = 4,
                modifier = Modifier.weight(1f).testTag("chat_message_input"),
              )
            }
            IconButton(
              onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            ) {
              Icon(Icons.Filled.PhotoLibrary, contentDescription = "Pick photo", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }

        FloatingActionButton(
          onClick = {
            if (isRecording) {
              onSend(
                if (isArabic) "رسالة صوتية" else "Voice note",
                "voice",
                null,
                recordingSeconds.coerceAtLeast(1),
                replyTarget?.id,
                replyTarget?.body,
              )
              isRecording = false
              recordingSeconds = 0
              replyTarget = null
            } else if (inputText.isNotBlank()) {
              if (editTarget != null) {
                onEdit(editTarget!!.id, inputText)
                editTarget = null
              } else {
                onSend(inputText, "text", null, 0, replyTarget?.id, replyTarget?.body)
                replyTarget = null
              }
              inputText = ""
            } else {
              micPermission.launch(Manifest.permission.RECORD_AUDIO)
            }
          },
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = Color.White,
          shape = CircleShape,
          modifier = Modifier.size(50.dp).testTag("chat_send_button"),
        ) {
          Icon(
            imageVector = when {
              isRecording -> Icons.Filled.Stop
              inputText.isNotBlank() -> Icons.AutoMirrored.Filled.Send
              else -> Icons.Filled.Mic
            },
            contentDescription = "Send or record",
          )
        }
      }
    }
  }

  // Attachment Picker Bottom Sheet
  if (showAttachSheet) {
    ModalBottomSheet(onDismissRequest = { showAttachSheet = false }) {
      Column(modifier = Modifier.padding(20.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (isArabic) "إرفاق محتوى" else "Attach content", style = MaterialTheme.typography.titleMedium)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
          AttachTile(Icons.Filled.Image, if (isArabic) "صورة" else "Photo", Color(0xFF8B5CF6)) {
            showAttachSheet = false
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          }
          AttachTile(Icons.Filled.Poll, if (isArabic) "استطلاع" else "Poll", Color(0xFF0EA5E9)) {
            showAttachSheet = false
            onSend(
              if (isArabic) "هل تفضل الوضع الداكن؟|نعم بالتأكيد|الوضع الفاتح|تلقائي مع النظام" else "Prefer dark mode?|Yes!|Light mode|System default",
              "poll", null, 0, null, null,
            )
          }
          AttachTile(Icons.Filled.LocationOn, if (isArabic) "موقع" else "Location", Color(0xFF10B981)) {
            showAttachSheet = false
            onSend("24.7136° N, 46.6753° E • الرياض", "location", null, 0, null, null)
          }
          AttachTile(Icons.Filled.Description, if (isArabic) "مستند" else "Doc", Color(0xFFF59E0B)) {
            showAttachSheet = false
            onSend("ZENITH_API_SPEC_v1.pdf (420 KB)", "document", null, 0, null, null)
          }
        }
      }
    }
  }

  // Message Action & Reactions Sheet
  actionTarget?.let { target ->
    ModalBottomSheet(onDismissRequest = { actionTarget = null }) {
      Column(modifier = Modifier.padding(18.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
          listOf("❤️", "👍", "😂", "🔥", "👏", "😮").forEach { emoji ->
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.size(48.dp).clickable { onReact(target, emoji); actionTarget = null },
            ) {
              Box(contentAlignment = Alignment.Center) { Text(emoji, style = MaterialTheme.typography.titleLarge) }
            }
          }
        }
        HorizontalDivider()
        ListItem(
          headlineContent = { Text(s.reply) },
          leadingContent = { Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null) },
          modifier = Modifier.clickable { replyTarget = target; actionTarget = null },
        )
        ListItem(
          headlineContent = { Text(s.pin) },
          leadingContent = { Icon(Icons.Filled.PushPin, contentDescription = null) },
          modifier = Modifier.clickable { onPin(target.id); actionTarget = null },
        )
        ListItem(
          headlineContent = { Text(s.copy) },
          leadingContent = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
          modifier = Modifier.clickable {
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cb.setPrimaryClip(ClipData.newPlainText("message", target.body))
            actionTarget = null
          },
        )
        if (target.isOutgoing && target.type == "text") {
          ListItem(
            headlineContent = { Text(s.edit) },
            leadingContent = { Icon(Icons.Filled.Edit, contentDescription = null) },
            modifier = Modifier.clickable { editTarget = target; inputText = target.body; actionTarget = null },
          )
        }
        ListItem(
          headlineContent = { Text(s.deleteForAll, color = MaterialTheme.colorScheme.error) },
          leadingContent = { Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
          modifier = Modifier.clickable { onDelete(target.id); actionTarget = null },
        )
      }
    }
  }
}

@Composable
private fun AttachTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, onClick: () -> Unit) {
  Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(8.dp)) {
    Box(modifier = Modifier.size(52.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
      Icon(icon, contentDescription = label, tint = Color.White)
    }
    Spacer(Modifier.height(6.dp))
    Text(label, style = MaterialTheme.typography.labelMedium)
  }
}

@Composable
private fun MessageBubble(
  msg: MessageEntity,
  s: ZenithStrings,
  isPlaying: Boolean,
  voiceSpeed: String,
  onToggleVoice: () -> Unit,
  onCycleSpeed: () -> Unit,
  onTapButton: (String) -> Unit,
  onClick: () -> Unit,
) {
  if (msg.type == "system") {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
      Surface(color = ZenithThemeExtras.colors.systemBubble, shape = RoundedCornerShape(10.dp), tonalElevation = 1.dp) {
        Text(
          msg.body,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }
    return
  }

  val align = if (msg.isOutgoing) Alignment.End else Alignment.Start
  val bubbleColor = if (msg.isOutgoing) ZenithThemeExtras.colors.outgoingBubble else ZenithThemeExtras.colors.incomingBubble
  val bubbleShape = if (msg.isOutgoing) RoundedCornerShape(16.dp, 4.dp, 16.dp, 16.dp) else RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp)

  Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = align) {
    Surface(
      color = bubbleColor,
      shape = bubbleShape,
      tonalElevation = 1.dp,
      modifier = Modifier.widthIn(max = 310.dp).clickable(onClick = onClick),
    ) {
      Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!msg.isOutgoing && msg.senderName.isNotBlank()) {
          Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        if (!msg.replyToPreview.isNullOrBlank()) {
          Surface(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f), shape = RoundedCornerShape(8.dp)) {
            Text(
              msg.replyToPreview,
              style = MaterialTheme.typography.bodySmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }

        if (msg.isDeleted) {
          Text(s.deletedMessage, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          when (msg.type) {
            "image" -> {
              if (!msg.mediaUri.isNullOrBlank()) {
                AsyncImage(
                  model = msg.mediaUri,
                  contentDescription = msg.body,
                  modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(10.dp)),
                )
              }
              Text(msg.body, style = MaterialTheme.typography.bodyMedium)
            }
            "voice" -> {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onToggleVoice) {
                  Icon(if (isPlaying) Icons.Filled.PauseCircle else Icons.Filled.PlayCircle, contentDescription = "Play voice", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                  LinearProgressIndicator(progress = { if (isPlaying) 0.55f else 0.15f }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape))
                  Spacer(Modifier.height(2.dp))
                  Text(formatDuration(msg.mediaDurationSec), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                AssistChip(onClick = onCycleSpeed, label = { Text(voiceSpeed, style = MaterialTheme.typography.labelSmall) })
              }
            }
            "poll" -> {
              val parts = msg.body.split("|")
              var selectedOpt by remember { mutableIntStateOf(-1) }
              Text("📊 ${parts.firstOrNull().orEmpty()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              parts.drop(1).forEachIndexed { idx, opt ->
                Surface(
                  color = if (selectedOpt == idx) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.fillMaxWidth().clickable { selectedOpt = idx },
                ) {
                  Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (selectedOpt == idx) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(opt, style = MaterialTheme.typography.bodySmall)
                  }
                }
              }
            }
            "interactive" -> {
              val parts = msg.body.split("|")
              Text(parts.firstOrNull().orEmpty(), style = MaterialTheme.typography.bodyMedium)
              Spacer(Modifier.height(4.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                parts.drop(1).forEach { cmd ->
                  FilledTonalButton(onClick = { onTapButton(cmd) }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                    Text(cmd, style = MaterialTheme.typography.labelMedium)
                  }
                }
              }
            }
            "location" -> {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(msg.body, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
              }
            }
            "document" -> {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(msg.body, style = MaterialTheme.typography.bodyMedium)
              }
            }
            else -> Text(msg.body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
          }
        }

        Row(modifier = Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          if (msg.isPinned) Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
          if (msg.isEdited) Text(s.editedTag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(formatTimeShort(msg.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          if (msg.isOutgoing) MessageStatusTick(msg.status)
        }
      }
    }

    if (msg.reactions.isNotBlank()) {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = CircleShape,
        tonalElevation = 2.dp,
        modifier = Modifier.offset(y = (-6).dp).padding(horizontal = 8.dp),
      ) {
        Text(
          msg.reactions.replace(",", " "),
          style = MaterialTheme.typography.labelMedium,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }
    }
  }
}
