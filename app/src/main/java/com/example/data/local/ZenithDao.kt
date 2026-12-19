package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ZenithDao {
  // Conversations
  @Query("SELECT * FROM conversations ORDER BY isPinned DESC, lastMessageTime DESC")
  fun observeConversations(): Flow<List<ConversationEntity>>

  @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
  suspend fun getConversation(id: String): ConversationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertConversation(conversation: ConversationEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertConversations(conversations: List<ConversationEntity>)

  @Query("UPDATE conversations SET unreadCount = 0 WHERE id = :id")
  suspend fun clearUnread(id: String)

  @Query("UPDATE conversations SET isPinned = NOT isPinned WHERE id = :id")
  suspend fun togglePinConversation(id: String)

  @Query("UPDATE conversations SET isMuted = NOT isMuted WHERE id = :id")
  suspend fun toggleMuteConversation(id: String)

  @Query("UPDATE conversations SET isFollowing = NOT isFollowing WHERE id = :id")
  suspend fun toggleFollowChannel(id: String)

  @Query("UPDATE conversations SET disappearingSeconds = :seconds WHERE id = :id")
  suspend fun setDisappearingTimer(id: String, seconds: Int)

  @Query("UPDATE conversations SET lastMessagePreview = :preview, lastMessageTime = :time WHERE id = :id")
  suspend fun updateConversationPreview(id: String, preview: String, time: Long)

  // Messages
  @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
  fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

  @Query("SELECT * FROM messages WHERE isDeleted = 0 AND body LIKE '%' || :query || '%' ORDER BY createdAt DESC LIMIT 40")
  suspend fun searchMessages(query: String): List<MessageEntity>

  @Query("SELECT * FROM messages WHERE conversationId = :convId AND isDeleted = 0 AND body LIKE '%' || :query || '%' ORDER BY createdAt DESC")
  suspend fun searchMessagesInChat(convId: String, query: String): List<MessageEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMessage(message: MessageEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMessages(messages: List<MessageEntity>)

  @Query("UPDATE messages SET body = :body, isEdited = 1 WHERE id = :id")
  suspend fun editMessage(id: String, body: String)

  @Query("UPDATE messages SET isDeleted = 1, body = '' WHERE id = :id")
  suspend fun deleteMessageForEveryone(id: String)

  @Query("UPDATE messages SET isPinned = NOT isPinned WHERE id = :id")
  suspend fun togglePinMessage(id: String)

  @Query("UPDATE messages SET reactions = :reactions WHERE id = :id")
  suspend fun updateReactions(id: String, reactions: String)

  @Query("UPDATE messages SET status = :status WHERE id = :id")
  suspend fun updateMessageStatus(id: String, status: String)

  // Statuses
  @Query("SELECT * FROM statuses WHERE expiresAt > :now ORDER BY createdAt DESC")
  fun observeActiveStatuses(now: Long): Flow<List<StatusEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertStatus(status: StatusEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertStatuses(statuses: List<StatusEntity>)

  @Query("UPDATE statuses SET isViewed = 1, viewCount = viewCount + 1 WHERE id = :id")
  suspend fun markStatusViewed(id: String)

  @Query("UPDATE statuses SET isMuted = NOT isMuted WHERE id = :id")
  suspend fun toggleMuteStatus(id: String)

  @Query("UPDATE statuses SET reactionsCount = reactionsCount + 1 WHERE id = :id")
  suspend fun incrementStatusReaction(id: String)

  // Calls
  @Query("SELECT * FROM calls ORDER BY timestamp DESC")
  fun observeCalls(): Flow<List<CallRecordEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCall(call: CallRecordEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCalls(calls: List<CallRecordEntity>)

  // Contacts
  @Query("SELECT * FROM contacts ORDER BY isOnline DESC, displayName ASC")
  fun observeContacts(): Flow<List<ContactEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertContacts(contacts: List<ContactEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertContact(contact: ContactEntity)

  // Offline Outbox Queue
  @Query("SELECT * FROM outbox_ops ORDER BY createdAt ASC")
  suspend fun getPendingOutbox(): List<OutboxOpEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun enqueueOutbox(op: OutboxOpEntity)

  @Query("DELETE FROM outbox_ops WHERE clientTempId = :clientTempId")
  suspend fun removeOutbox(clientTempId: String)

  @Query("SELECT COUNT(*) FROM messages")
  suspend fun getMessageCount(): Int

  @Query("DELETE FROM messages")
  suspend fun clearAllMessages()
}
