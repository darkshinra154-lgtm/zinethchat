package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CallRecordEntity
import com.example.data.local.ConversationEntity
import com.example.ui.components.ZenithAvatar
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTimeShort
import com.example.ui.i18n.ZenithStrings
import com.example.ui.theme.ZenithDanger
import com.example.ui.theme.ZenithPrimaryDeep
import com.example.ui.viewmodel.ActiveCallState

@Composable
fun CommunitiesScreen(
  s: ZenithStrings,
  conversations: List<ConversationEntity>,
  onCreateCommunity: () -> Unit,
  onOpenChat: (String) -> Unit,
) {
  val communityGroups = conversations.filter { it.communityId != null || it.type == "group" || it.type == "community_announcement" }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Card(shape = RoundedCornerShape(22.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column {
          Image(
            painter = painterResource(R.drawable.img_zenith_community_banner_1797659025597),
            contentDescription = s.communitiesBannerTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(150.dp),
          )
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(s.communitiesBannerTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(s.communitiesBannerDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onCreateCommunity, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
              Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(s.newCommunity)
            }
          }
        }
      }
    }

    items(communityGroups, key = { it.id }) { g ->
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().clickable { onOpenChat(g.id) },
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ZenithAvatar(initials = g.avatarInitials, colorHex = g.avatarColorHex, size = 48.dp, isVerified = g.isVerified)
          Column(modifier = Modifier.weight(1f)) {
            Text(g.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(g.lastMessagePreview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
          }
          Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
  }
}

@Composable
fun CallsScreen(
  s: ZenithStrings,
  calls: List<CallRecordEntity>,
  onRedial: (peerName: String, initials: String, colorHex: Long, isVideo: Boolean) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Text(s.recentCalls, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      Spacer(Modifier.height(4.dp))
    }
    items(calls, key = { it.id }) { call ->
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ZenithAvatar(call.peerInitials, call.avatarColorHex, size = 48.dp)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              call.peerName,
              style = MaterialTheme.typography.titleMedium,
              color = if (call.direction == "missed") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(
                imageVector = when (call.direction) {
                  "outgoing" -> Icons.AutoMirrored.Filled.CallMade
                  "missed" -> Icons.AutoMirrored.Filled.CallMissed
                  else -> Icons.AutoMirrored.Filled.CallReceived
                },
                contentDescription = null,
                tint = if (call.direction == "missed") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                "${formatTimeShort(call.timestamp)}${if (call.durationSeconds > 0) " • ${formatDuration(call.durationSeconds)}" else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          IconButton(onClick = { onRedial(call.peerName, call.peerInitials, call.avatarColorHex, call.callType.contains("video")) }) {
            Icon(
              if (call.callType.contains("video")) Icons.Filled.Videocam else Icons.Filled.Call,
              contentDescription = "Call",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }
}

@Composable
fun ActiveCallScreen(
  call: ActiveCallState,
  onToggleMute: () -> Unit,
  onToggleSpeaker: () -> Unit,
  onToggleCamera: () -> Unit,
  onEnd: () -> Unit,
) {
  BackHandler { onEnd() }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Brush.verticalGradient(listOf(ZenithPrimaryDeep, Color(0xFF0A1D24), Color(0xFF050A0E))))
      .safeDrawingPadding()
      .padding(24.dp),
  ) {
    Column(
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      ZenithAvatar(call.initials, call.colorHex, size = 112.dp)
      Text(call.peerName, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
      Text(call.statusText, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.78f))
      Surface(color = Color.White.copy(alpha = 0.12f), shape = CircleShape) {
        Text(
          "WebRTC STUN/TURN Signaling",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }
    }

    Row(
      modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      CallActionButton(if (call.isSpeaker) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeDown, "Speaker", call.isSpeaker, onToggleSpeaker)
      if (call.isVideo) {
        CallActionButton(if (call.isCameraOff) Icons.Filled.VideocamOff else Icons.Filled.Videocam, "Camera", call.isCameraOff, onToggleCamera)
      }
      CallActionButton(if (call.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic, "Mute", call.isMuted, onToggleMute)
      IconButton(
        onClick = onEnd,
        modifier = Modifier.size(64.dp).clip(CircleShape).background(ZenithDanger),
      ) {
        Icon(Icons.Filled.CallEnd, contentDescription = "End call", tint = Color.White, modifier = Modifier.size(30.dp))
      }
    }
  }
}

@Composable
private fun CallActionButton(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, active: Boolean, onClick: () -> Unit) {
  IconButton(
    onClick = onClick,
    modifier = Modifier
      .size(56.dp)
      .clip(CircleShape)
      .background(if (active) Color.White else Color.White.copy(alpha = 0.16f)),
  ) {
    Icon(icon, contentDescription = desc, tint = if (active) Color(0xFF0B141A) else Color.White)
  }
}
