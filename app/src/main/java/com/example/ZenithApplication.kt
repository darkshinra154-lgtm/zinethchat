package com.example

import android.app.Application
import com.example.data.local.PreferencesManager
import com.example.data.local.ZenithDatabase
import com.example.data.repository.ZenithRepository

class ZenithApplication : Application() {
  lateinit var database: ZenithDatabase
    private set
  lateinit var preferences: PreferencesManager
    private set
  lateinit var repository: ZenithRepository
    private set

  override fun onCreate() {
    super.onCreate()
    database = ZenithDatabase.get(this)
    preferences = PreferencesManager(this)
    repository = ZenithRepository(database.dao(), preferences)
  }
}
