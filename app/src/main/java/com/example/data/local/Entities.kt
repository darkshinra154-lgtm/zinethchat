package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
  @PrimaryKey val id: String,
  val type: String, // direct | group | channel | community_announcement
  val title: String,
  val subtitle: String = "",
  val avatarInitials: String = "Z",
  val avatarColorHex: Long = 0xFF008069,
  val lastMessagePreview: String = "",
  val lastMessageTime: Long = System.currentTimeMillis(),
  val unreadCount: Int = 0,
  val isPinned: Boolean = false,
  val isMuted: Boolean = false,
  val isFavorite: Boolean = false,
  val isOnline: Boolean = false,
  val isVerified: Boolean = false,
  val memberCount: Int = 2,
  val disappearingSeconds: Int = 0,
  val isFollowing: Boolean = true,
  val communityId: String? = null,
)

@Entity(tableName = "messages")
data class MessageEntity(
  @PrimaryKey val id: String,
  val clientTempId: String? = null,
  val conversationId: String,
  val senderId: String,
  val senderName: String,
  val isOutgoing: Boolean,
  val type: String = "text", // text | image | voice | poll | location | interactive | document | system
  val body: String,
  val mediaUri: String? = null,
  val mediaDurationSec: Int = 0,
  val metadataJson: String = "{}",
  val replyToId: String? = null,
  val replyToPreview: String? = null,
  val reactions: String = "", // comma-separated emoji summary
  val status: String = "read", // pending | sent | delivered | read | failed
  val isEdited: Boolean = false,
  val isPinned: Boolean = false,
  val isDeleted: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "statuses")
data class StatusEntity(
  @PrimaryKey val id: String,
  val userId: String,
  val authorName: String,
  val avatarInitials: String,
  val mediaType: String = "text", // text | image
  val textContent: String,
  val backgroundHex: Long = 0xFF008069,
  val isViewed: Boolean = false,
  val isMuted: Boolean = false,
  val viewCount: Int = 0,
  val reactionsCount: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
  val expiresAt: Long = System.currentTimeMillis() + 86_400_000L,
)

@Entity(tableName = "calls")
data class CallRecordEntity(
  @PrimaryKey val id: String,
  val peerName: String,
  val peerInitials: String,
  val avatarColorHex: Long = 0xFF008069,
  val callType: String = "voice", // voice | video | group_voice
  val direction: String = "incoming", // incoming | outgoing | missed
  val durationSeconds: Int = 0,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "contacts")
data class ContactEntity(
  @PrimaryKey val id: String,
  val displayName: String,
  val username: String,
  val bio: String = "",
  val avatarInitials: String = "U",
  val avatarColorHex: Long = 0xFF2D6A70,
  val isOnline: Boolean = false,
  val isVerified: Boolean = false,
)

@Entity(tableName = "outbox_ops")
data class OutboxOpEntity(
  @PrimaryKey val clientTempId: String,
  val conversationId: String,
  val type: String,
  val body: String,
  val replyToId: String? = null,
  val attempts: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
)
