package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ZenithThemeExtras
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ZenithAvatar(
  initials: String,
  colorHex: Long,
  size: Dp = 50.dp,
  isOnline: Boolean = false,
  isVerified: Boolean = false,
  ringColor: Color? = null,
) {
  Box(modifier = Modifier.size(size)) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .then(
          if (ringColor != null) Modifier.border(2.5.dp, ringColor, CircleShape).padding(3.dp)
          else Modifier
        )
        .clip(CircleShape)
        .background(Color(colorHex)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = initials.take(2),
        color = Color.White,
        fontWeight = FontWeight.Bold,
        fontSize = (size.value * 0.36f).sp,
      )
    }
    if (isOnline) {
      Box(
        modifier = Modifier
          .size(13.dp)
          .align(Alignment.BottomEnd)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surface)
          .padding(2.dp)
          .clip(CircleShape)
          .background(ZenithThemeExtras.colors.onlineGreen),
      )
    } else if (isVerified) {
      Icon(
        imageVector = Icons.Filled.Verified,
        contentDescription = "Verified",
        tint = ZenithThemeExtras.colors.readReceipt,
        modifier = Modifier
          .size(16.dp)
          .align(Alignment.BottomEnd)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surface),
      )
    }
  }
}

@Composable
fun MessageStatusTick(status: String, modifier: Modifier = Modifier) {
  val readColor = ZenithThemeExtras.colors.readReceipt
  val muted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
  when (status) {
    "pending" -> Icon(Icons.Filled.Schedule, contentDescription = "Pending", tint = muted, modifier = modifier.size(14.dp))
    "sent" -> Icon(Icons.Filled.Done, contentDescription = "Sent", tint = muted, modifier = modifier.size(15.dp))
    "delivered" -> Icon(Icons.Filled.DoneAll, contentDescription = "Delivered", tint = muted, modifier = modifier.size(15.dp))
    "read" -> Icon(Icons.Filled.DoneAll, contentDescription = "Read", tint = readColor, modifier = modifier.size(15.dp))
    else -> Icon(Icons.Filled.DoneAll, contentDescription = "Read", tint = readColor, modifier = modifier.size(15.dp))
  }
}

fun formatTimeShort(timestamp: Long): String {
  val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
  return fmt.format(Date(timestamp))
}

fun formatDuration(seconds: Int): String {
  val m = seconds / 60
  val s = seconds % 60
  return "%d:%02d".format(m, s)
}
