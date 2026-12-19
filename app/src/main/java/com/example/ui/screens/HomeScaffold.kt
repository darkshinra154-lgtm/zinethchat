package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.data.remote.ConnectionState
import com.example.ui.i18n.ZenithStrings
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.ChatFilter
import com.example.ui.viewmodel.HomeTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScaffold(
  s: ZenithStrings,
  prefs: UserPreferences,
  connectionState: ConnectionState,
  activeTab: HomeTab,
  chatFilter: ChatFilter,
  conversations: List<ConversationEntity>,
  statuses: List<StatusEntity>,
  calls: List<CallRecordEntity>,
  onSelectTab: (HomeTab) -> Unit,
  onSelectFilter: (ChatFilter) -> Unit,
  onOpenChat: (String) -> Unit,
  onTogglePinConv: (String) -> Unit,
  onToggleMuteConv: (String) -> Unit,
  onCreateConversation: (title: String, type: String) -> Unit,
  onCreateStatus: (text: String, bgHex: Long) -> Unit,
  onViewStatus: (String) -> Unit,
  onReactStatus: (String) -> Unit,
  onToggleFollow: (String) -> Unit,
  onStartCall: (String, String, Long, Boolean) -> Unit,
  onNavigate: (AppRoute) -> Unit,
  onToggleLanguage: () -> Unit,
) {
  var showCreateDialog by remember { mutableStateOf(false) }
  var showMenu by remember { mutableStateOf(false) }

  val totalUnread = remember(conversations) { conversations.filter { it.type != "channel" }.sumOf { it.unreadCount } }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    val tabItems = listOf(
      Triple(HomeTab.CHATS, s.tabChats, Icons.AutoMirrored.Filled.Chat),
      Triple(HomeTab.UPDATES, s.tabUpdates, Icons.Filled.DonutLarge),
      Triple(HomeTab.COMMUNITIES, s.tabCommunities, Icons.Filled.Groups),
      Triple(HomeTab.CALLS, s.tabCalls, Icons.Filled.Call),
    )

    Scaffold(
      topBar = {
        TopAppBar(
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = Color.White,
            actionIconContentColor = Color.White,
          ),
          title = {
            Column {
              Text(s.appName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              if (connectionState == ConnectionState.ONLINE) {
                Text(s.online, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
              }
            }
          },
          actions = {
            IconButton(onClick = { onNavigate(AppRoute.SEARCH) }, modifier = Modifier.testTag("home_search_button")) {
              Icon(Icons.Filled.Search, contentDescription = s.searchHint)
            }
            IconButton(onClick = onToggleLanguage, modifier = Modifier.testTag("home_lang_button")) {
              Icon(Icons.Filled.Translate, contentDescription = "Language")
            }
            Box {
              IconButton(onClick = { showMenu = true }, modifier = Modifier.testTag("home_menu_button")) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Menu")
              }
              DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(text = { Text(s.contacts) }, leadingIcon = { Icon(Icons.Filled.Contacts, contentDescription = null) }, onClick = { showMenu = false; onNavigate(AppRoute.CONTACTS) })
                DropdownMenuItem(text = { Text(s.newGroup) }, leadingIcon = { Icon(Icons.Filled.GroupAdd, contentDescription = null) }, onClick = { showMenu = false; showCreateDialog = true })
                DropdownMenuItem(text = { Text(s.settings) }, leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) }, onClick = { showMenu = false; onNavigate(AppRoute.SETTINGS) })
              }
            }
          },
        )
      },
      floatingActionButton = {
        FloatingActionButton(
          onClick = { showCreateDialog = true },
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = Color.White,
          modifier = Modifier.testTag("home_new_chat_fab"),
        ) {
          Icon(Icons.Filled.AddComment, contentDescription = s.newChat)
        }
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            tabItems.forEach { (tab, label, icon) ->
              NavigationBarItem(
                selected = activeTab == tab,
                onClick = { onSelectTab(tab) },
                icon = {
                  if (tab == HomeTab.CHATS && totalUnread > 0) {
                    BadgedBox(badge = { Badge { Text(totalUnread.toString()) } }) {
                      Icon(icon, contentDescription = label)
                    }
                  } else {
                    Icon(icon, contentDescription = label)
                  }
                },
                label = { Text(label, maxLines = 1) },
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            tabItems.forEach { (tab, label, icon) ->
              NavigationRailItem(
                selected = activeTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) },
              )
            }
          }
        }
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          when (activeTab) {
            HomeTab.CHATS -> ChatsListScreen(
              s = s,
              conversations = conversations,
              activeFilter = chatFilter,
              onSelectFilter = onSelectFilter,
              onOpenChat = onOpenChat,
              onTogglePin = onTogglePinConv,
              onToggleMute = onToggleMuteConv,
            )
            HomeTab.UPDATES -> UpdatesScreen(
              s = s,
              isArabic = prefs.isArabic,
              myName = prefs.userDisplayName,
              statuses = statuses,
              channels = conversations.filter { it.type == "channel" },
              onCreateStatus = onCreateStatus,
              onViewStatus = onViewStatus,
              onReactStatus = onReactStatus,
              onOpenChannel = onOpenChat,
              onToggleFollow = onToggleFollow,
            )
            HomeTab.COMMUNITIES -> CommunitiesScreen(
              s = s,
              conversations = conversations,
              onCreateCommunity = { showCreateDialog = true },
              onOpenChat = onOpenChat,
            )
            HomeTab.CALLS -> CallsScreen(
              s = s,
              calls = calls,
              onRedial = onStartCall,
            )
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    var title by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("direct") }
    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      title = { Text(s.newChat) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(if (prefs.isArabic) "الاسم أو عنوان المجموعة" else "Name or group title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("direct" to "Chat", "group" to "Group", "channel" to "Channel").forEach { (type, lbl) ->
              FilterChip(selected = selectedType == type, onClick = { selectedType = type }, label = { Text(lbl) })
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = { onCreateConversation(title, selectedType); showCreateDialog = false }, enabled = title.isNotBlank()) {
          Text(if (prefs.isArabic) "إنشاء" else "Create")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCreateDialog = false }) { Text(if (prefs.isArabic) "إلغاء" else "Cancel") }
      },
    )
  }
}
