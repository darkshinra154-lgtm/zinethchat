package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ContactEntity
import com.example.data.local.MessageEntity
import com.example.data.local.UserPreferences
import com.example.ui.components.ZenithAvatar
import com.example.ui.components.formatTimeShort
import com.example.ui.i18n.ZenithStrings
import com.example.ui.theme.ZenithAccent
import com.example.ui.viewmodel.AppRoute

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  s: ZenithStrings,
  prefs: UserPreferences,
  serverTestMessage: String?,
  onBack: () -> Unit,
  onNavigate: (AppRoute) -> Unit,
  onToggleLanguage: (Boolean) -> Unit,
  onSetThemeMode: (String) -> Unit,
  onSetAccent: (ZenithAccent) -> Unit,
  onTestServer: (String) -> Unit,
  onLogout: () -> Unit,
) {
  BackHandler { onBack() }
  var serverInput by remember(prefs.serverUrl) { mutableStateOf(prefs.serverUrl) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(s.settings) },
        navigationIcon = {
          IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary, titleContentColor = Color.White, navigationIconContentColor = Color.White),
      )
    },
  ) { inner ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(inner),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(18.dp),
          tonalElevation = 1.dp,
          modifier = Modifier.fillMaxWidth().clickable { onNavigate(AppRoute.PROFILE) },
        ) {
          Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ZenithAvatar(prefs.userDisplayName.take(1), 0xFF008069, size = 58.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text(prefs.userDisplayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(prefs.userBio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.QrCode2, contentDescription = "Profile", tint = MaterialTheme.colorScheme.primary)
          }
        }
      }

      item {
        Card(shape = RoundedCornerShape(18.dp)) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(s.appearance, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text(s.languageLabel, style = MaterialTheme.typography.bodyMedium)
              SegmentedButtonRow(
                options = listOf(true to "العربية", false to "English"),
                selected = prefs.isArabic,
                onSelect = onToggleLanguage,
              )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("light" to s.themeLight, "dark" to s.themeDark, "system" to s.themeSystem).forEach { (mode, label) ->
                FilterChip(selected = prefs.themeMode == mode, onClick = { onSetThemeMode(mode) }, label = { Text(label) })
              }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              ZenithAccent.entries.forEach { acc ->
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(acc.primary)
                    .clickable { onSetAccent(acc) },
                  contentAlignment = Alignment.Center,
                ) {
                  if (prefs.accent == acc) Icon(Icons.Filled.Check, contentDescription = acc.labelEn, tint = Color.White, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }

      item {
        Card(shape = RoundedCornerShape(18.dp)) {
          Column {
            SettingsRow(Icons.Filled.Lock, s.privacy) { onNavigate(AppRoute.PRIVACY) }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            SettingsRow(Icons.Filled.Notifications, s.notifications) { onNavigate(AppRoute.NOTIFICATIONS) }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            SettingsRow(Icons.Filled.DataUsage, s.storage) { onNavigate(AppRoute.STORAGE) }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            SettingsRow(Icons.Filled.Devices, s.linkedDevices) { onNavigate(AppRoute.DEVICES) }
          }
        }
      }

      item {
        Card(shape = RoundedCornerShape(18.dp)) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(s.serverConnection, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = serverInput, onValueChange = { serverInput = it }, label = { Text("Server URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = { onTestServer(serverInput) }, modifier = Modifier.fillMaxWidth()) {
              Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(if (prefs.isArabic) "فحص الاتصال بالخادم" else "Test server connection")
            }
            if (!serverTestMessage.isNullOrBlank()) {
              Text(serverTestMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }

      item {
        Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), shape = RoundedCornerShape(16.dp)) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(s.e2eeHonestTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(s.e2eeHonestDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }

      item {
        OutlinedButton(
          onClick = onLogout,
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.fillMaxWidth().testTag("logout_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(s.signOut)
        }
      }
    }
  }
}

@Composable
private fun <T> SegmentedButtonRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    options.forEach { (value, label) ->
      FilterChip(selected = selected == value, onClick = { onSelect(value) }, label = { Text(label) })
    }
  }
}

@Composable
private fun SettingsRow(icon: ImageVector, label: String, onClick: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 15.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(s: ZenithStrings, prefs: UserPreferences, onBack: () -> Unit, onSave: (String, String) -> Unit) {
  BackHandler { onBack() }
  var name by remember(prefs.userDisplayName) { mutableStateOf(prefs.userDisplayName) }
  var bio by remember(prefs.userBio) { mutableStateOf(prefs.userBio) }
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(s.profile) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary, titleContentColor = Color.White, navigationIconContentColor = Color.White),
      )
    },
  ) { inner ->
    Column(modifier = Modifier.fillMaxSize().padding(inner).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
      ZenithAvatar(name.take(1).ifBlank { "Z" }, 0xFF008069, size = 96.dp)
      OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(s.fullName) }, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text(if (prefs.isArabic) "النبذة" else "About") }, modifier = Modifier.fillMaxWidth())
      Button(onClick = { onSave(name.trim(), bio.trim()); onBack() }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
        Text(if (prefs.isArabic) "حفظ التغييرات" else "Save changes")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(s: ZenithStrings, prefs: UserPreferences, onBack: () -> Unit, onSave: (String, String, String, Boolean) -> Unit) {
  BackHandler { onBack() }
  var lastSeen by remember { mutableStateOf(prefs.privacyLastSeen) }
  var readReceipts by remember { mutableStateOf(prefs.readReceipts) }
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(s.privacy) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary, titleContentColor = Color.White, navigationIconContentColor = Color.White),
      )
    },
  ) { inner ->
    Column(modifier = Modifier.fillMaxSize().padding(inner).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Text(if (prefs.isArabic) "آخر ظهور وحالة الاتصال" else "Last seen & online", style = MaterialTheme.typography.titleSmall)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("everyone" to "الكل", "contacts" to "جهات الاتصال", "nobody" to "لا أحد").forEach { (k, lbl) ->
          FilterChip(selected = lastSeen == k, onClick = { lastSeen = k; onSave(lastSeen, prefs.privacyAvatar, prefs.privacyStatus, readReceipts) }, label = { Text(lbl) })
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(if (prefs.isArabic) "مؤشرات قراءة الرسائل" else "Read receipts")
        Switch(checked = readReceipts, onCheckedChange = { readReceipts = it; onSave(lastSeen, prefs.privacyAvatar, prefs.privacyStatus, readReceipts) })
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSettingsScreen(s: ZenithStrings, prefs: UserPreferences, onBack: () -> Unit, onToggle: (Boolean) -> Unit) {
  BackHandler { onBack() }
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(s.notifications) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary, titleContentColor = Color.White, navigationIconContentColor = Color.White),
      )
    },
  ) { inner ->
    Column(modifier = Modifier.fillMaxSize().padding(inner).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(if (prefs.isArabic) "تفعيل الإشعارات الفورية" else "Enable push notifications", style = MaterialTheme.typography.bodyLarge)
        Switch(checked = prefs.notificationsEnabled, onCheckedChange = onToggle)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageSettingsScreen(s: ZenithStrings, prefs: UserPreferences, messageCount: Int, onBack: () -> Unit, onSetAutoDownload: (String) -> Unit, onClearCache: () -> Unit) {
  BackHandler { onBack() }
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(s.storage) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary, titleContentColor = Color.White, navigationIconContentColor = Color.White),
      )
    },
  ) { inner ->
    Column(modifier = Modifier.fillMaxSize().padding(inner).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(if (prefs.isArabic) "إجمالي الرسائل المخزنة محليًا (Room)" else "Cached local messages (Room)", style = MaterialTheme.typography.titleSmall)
          Text("$messageCount", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("always" to "Always", "wifi" to "Wi-Fi", "never" to "Never").forEach { (m, l) ->
          FilterChip(selected = prefs.mediaAutoDownload == m, onClick = { onSetAutoDownload(m) }, label = { Text(l) })
        }
      }
      OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth()) {
        Text(if (prefs.isArabic) "إعادة ضبط ذاكرة التخزين المحلية" else "Reset local message cache")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkedDevicesScreen(s: ZenithStrings, isArabic: Boolean, onBack: () -> Unit) {
  BackHandler { onBack() }
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(s.linkedDevices) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary, titleContentColor = Color.White, navigationIconContentColor = Color.White),
      )
    },
  ) { inner ->
    Column(modifier = Modifier.fillMaxSize().padding(inner).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        ListItem(
          headlineContent = { Text("${Build.MANUFACTURER} ${Build.MODEL}") },
          supportingContent = { Text(if (isArabic) "هذا الجهاز • نشط الآن" else "This device • Active now") },
          leadingContent = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchScreen(
  s: ZenithStrings,
  query: String,
  results: List<MessageEntity>,
  onQueryChange: (String) -> Unit,
  onOpenChat: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }
  Scaffold(
    topBar = {
      TopAppBar(
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
        title = {
          TextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(s.searchHint) },
            singleLine = true,
            colors = TextFieldDefaults.colors(
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent,
              focusedIndicatorColor = Color.Transparent,
              unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().testTag("global_search_input"),
          )
        },
      )
    },
  ) { inner ->
    LazyColumn(modifier = Modifier.fillMaxSize().padding(inner), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      items(results, key = { it.id }) { msg ->
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(14.dp),
          tonalElevation = 1.dp,
          modifier = Modifier.fillMaxWidth().clickable { onOpenChat(msg.conversationId) },
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(msg.senderName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(formatTimeShort(msg.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(msg.body, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(s: ZenithStrings, contacts: List<ContactEntity>, onStartChat: (ContactEntity) -> Unit, onBack: () -> Unit) {
  BackHandler { onBack() }
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(s.contacts) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary, titleContentColor = Color.White, navigationIconContentColor = Color.White),
      )
    },
  ) { inner ->
    LazyColumn(modifier = Modifier.fillMaxSize().padding(inner), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      items(contacts, key = { it.id }) { c ->
        ListItem(
          headlineContent = { Text(c.displayName, fontWeight = FontWeight.SemiBold) },
          supportingContent = { Text("@${c.username} • ${c.bio}") },
          leadingContent = { ZenithAvatar(c.avatarInitials, c.avatarColorHex, size = 46.dp, isOnline = c.isOnline, isVerified = c.isVerified) },
          modifier = Modifier.clickable { onStartChat(c) },
        )
      }
    }
  }
}
