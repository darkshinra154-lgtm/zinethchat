package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    ConversationEntity::class,
    MessageEntity::class,
    StatusEntity::class,
    CallRecordEntity::class,
    ContactEntity::class,
    OutboxOpEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class ZenithDatabase : RoomDatabase() {
  abstract fun dao(): ZenithDao

  companion object {
    @Volatile private var instance: ZenithDatabase? = null

    fun get(context: Context): ZenithDatabase =
      instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          ZenithDatabase::class.java,
          "zenith_messenger.db",
        ).build().also { instance = it }
      }
  }
}
