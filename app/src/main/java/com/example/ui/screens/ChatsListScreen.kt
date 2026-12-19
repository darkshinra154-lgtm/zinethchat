package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ConversationEntity
import com.example.ui.components.ZenithAvatar
import com.example.ui.components.formatTimeShort
import com.example.ui.i18n.ZenithStrings
import com.example.ui.viewmodel.ChatFilter

@Composable
fun ChatsListScreen(
  s: ZenithStrings,
  conversations: List<ConversationEntity>,
  activeFilter: ChatFilter,
  onSelectFilter: (ChatFilter) -> Unit,
  onOpenChat: (String) -> Unit,
  onTogglePin: (String) -> Unit,
  onToggleMute: (String) -> Unit,
) {
  val chatItems = remember(conversations, activeFilter) {
    val base = conversations.filter { it.type != "channel" }
    when (activeFilter) {
      ChatFilter.ALL -> base
      ChatFilter.UNREAD -> base.filter { it.unreadCount > 0 }
      ChatFilter.GROUPS -> base.filter { it.type == "group" || it.type == "community_announcement" }
      ChatFilter.FAVORITES -> base.filter { it.isFavorite }
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Filter pills row (WhatsApp-class quick filters)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(
        ChatFilter.ALL to s.filterAll,
        ChatFilter.UNREAD to s.filterUnread,
        ChatFilter.GROUPS to s.filterGroups,
        ChatFilter.FAVORITES to s.filterFavorites,
      ).forEach { (filter, label) ->
        FilterChip(
          selected = activeFilter == filter,
          onClick = { onSelectFilter(filter) },
          label = { Text(label) },
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
        )
      }
    }

    if (chatItems.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Image(
            painter = painterResource(R.drawable.img_zenith_empty_state_1797659025369),
            contentDescription = null,
            modifier = Modifier.size(160.dp).clip(CircleShape),
          )
          Text(s.newChat, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    } else {
      LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
        items(chatItems, key = { it.id }) { conv ->
          ConversationRow(
            conv = conv,
            onClick = { onOpenChat(conv.id) },
            onTogglePin = { onTogglePin(conv.id) },
            onToggleMute = { onToggleMute(conv.id) },
          )
          HorizontalDivider(
            modifier = Modifier.padding(start = 78.dp, end = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
          )
        }
      }
    }
  }
}

@Composable
private fun ConversationRow(
  conv: ConversationEntity,
  onClick: () -> Unit,
  onTogglePin: () -> Unit,
  onToggleMute: () -> Unit,
) {
  var showMenu by remember { mutableStateOf(false) }

  Box {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 12.dp)
        .testTag("chat_item_${conv.id}"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      ZenithAvatar(
        initials = conv.avatarInitials,
        colorHex = conv.avatarColorHex,
        size = 52.dp,
        isOnline = conv.isOnline,
        isVerified = conv.isVerified,
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = conv.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = formatTimeShort(conv.lastMessageTime),
            style = MaterialTheme.typography.labelSmall,
            color = if (conv.unreadCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = conv.lastMessagePreview,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (conv.isMuted) {
              Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Muted", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
            if (conv.isPinned) {
              Icon(Icons.Filled.PushPin, contentDescription = "Pinned", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
            if (conv.unreadCount > 0) {
              Box(
                modifier = Modifier
                  .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary)
                  .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = conv.unreadCount.toString(),
                  color = Color.White,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            IconButton(onClick = { showMenu = true }) {
              Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }

    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
      DropdownMenuItem(
        text = { Text(if (conv.isPinned) "إلغاء التثبيت / Unpin" else "تثبيت / Pin") },
        leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) },
        onClick = { onTogglePin(); showMenu = false },
      )
      DropdownMenuItem(
        text = { Text(if (conv.isMuted) "إلغاء الكتم / Unmute" else "كتم / Mute") },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null) },
        onClick = { onToggleMute(); showMenu = false },
      )
    }
  }
}
