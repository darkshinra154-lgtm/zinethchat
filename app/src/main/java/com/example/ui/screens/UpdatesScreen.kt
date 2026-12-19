package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ConversationEntity
import com.example.data.local.StatusEntity
import com.example.ui.components.ZenithAvatar
import com.example.ui.components.formatTimeShort
import com.example.ui.i18n.ZenithStrings

@Composable
fun UpdatesScreen(
  s: ZenithStrings,
  isArabic: Boolean,
  myName: String,
  statuses: List<StatusEntity>,
  channels: List<ConversationEntity>,
  onCreateStatus: (text: String, bgHex: Long) -> Unit,
  onViewStatus: (String) -> Unit,
  onReactStatus: (String) -> Unit,
  onOpenChannel: (String) -> Unit,
  onToggleFollow: (String) -> Unit,
) {
  var showCreateDialog by remember { mutableStateOf(false) }
  var viewingStatus by remember { mutableStateOf<StatusEntity?>(null) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    item {
      Text(s.statusTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }

    // Horizontal Status Stories Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.width(74.dp).clickable { showCreateDialog = true },
        ) {
          Box(modifier = Modifier.size(64.dp)) {
            ZenithAvatar(initials = myName.take(1).ifBlank { "أ" }, colorHex = 0xFF008069, size = 62.dp)
            Box(
              modifier = Modifier
                .size(22.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.Add, contentDescription = s.myStatus, tint = Color.White, modifier = Modifier.size(16.dp))
            }
          }
          Spacer(Modifier.height(4.dp))
          Text(s.myStatus, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        statuses.forEach { st ->
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(74.dp).clickable {
              onViewStatus(st.id)
              viewingStatus = st
            },
          ) {
            ZenithAvatar(
              initials = st.avatarInitials,
              colorHex = st.backgroundHex,
              size = 64.dp,
              ringColor = if (st.isViewed) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            Text(st.authorName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }

    item {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(Modifier.height(10.dp))
      Text(s.channelsTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }

    items(channels, key = { it.id }) { ch ->
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().clickable { onOpenChannel(ch.id) },
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ZenithAvatar(initials = ch.avatarInitials, colorHex = ch.avatarColorHex, size = 48.dp, isVerified = ch.isVerified)
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(ch.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(ch.lastMessagePreview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(ch.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
          }
          if (ch.isFollowing) {
            OutlinedButton(onClick = { onToggleFollow(ch.id) }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
              Text(s.following, style = MaterialTheme.typography.labelMedium)
            }
          } else {
            FilledTonalButton(onClick = { onToggleFollow(ch.id) }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
              Text(s.follow, style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      }
    }
  }

  // Create Text Status Dialog
  if (showCreateDialog) {
    var text by remember { mutableStateOf("") }
    var selectedBg by remember { mutableLongStateOf(0xFF008069) }
    val palette = listOf(0xFF008069L, 0xFF0E7490L, 0xFF4338CAL, 0xFFB45309L, 0xFFBE185DL, 0xFF1E293BL)
    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      title = { Text(s.myStatus) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Box(
            modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(16.dp)).background(Color(selectedBg)).padding(16.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text.ifBlank { s.myStatusHint },
              color = Color.White,
              style = MaterialTheme.typography.titleMedium,
              textAlign = TextAlign.Center,
            )
          }
          OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text(if (isArabic) "اكتب حالتك..." else "Write your status...") },
            modifier = Modifier.fillMaxWidth(),
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            palette.forEach { colorHex ->
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .background(Color(colorHex))
                  .clickable { selectedBg = colorHex },
                contentAlignment = Alignment.Center,
              ) {
                if (selectedBg == colorHex) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = { onCreateStatus(text, selectedBg); showCreateDialog = false }, enabled = text.isNotBlank()) {
          Text(if (isArabic) "نشر" else "Share")
        }
      },
      dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text(if (isArabic) "إلغاء" else "Cancel") } },
    )
  }

  // View Status Modal
  viewingStatus?.let { st ->
    AlertDialog(
      onDismissRequest = { viewingStatus = null },
      containerColor = Color(st.backgroundHex),
      titleContentColor = Color.White,
      textContentColor = Color.White,
      title = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ZenithAvatar(st.avatarInitials, 0xFF064E3B, size = 34.dp)
          Column {
            Text(st.authorName, style = MaterialTheme.typography.titleSmall)
            Text("${formatTimeShort(st.createdAt)} • 👁 ${st.viewCount + 1}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
          }
        }
      },
      text = {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp), contentAlignment = Alignment.Center) {
          Text(st.textContent, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, color = Color.White)
        }
      },
      confirmButton = {
        TextButton(onClick = { onReactStatus(st.id); viewingStatus = null }) {
          Text("❤️  ${if (isArabic) "تفاعل" else "React"}", color = Color.White)
        }
      },
      dismissButton = {
        TextButton(onClick = { viewingStatus = null }) { Text(if (isArabic) "إغلاق" else "Close", color = Color.White.copy(alpha = 0.8f)) }
      },
    )
  }
}
