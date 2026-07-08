package com.honneybuu.tool.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Room Database für BUU TOOL
 * Wird später mit Entities erweitert (Jobs, History, Settings, etc.)
 */
@Database(entities = [], version = 1)
abstract class BuuDatabase : RoomDatabase() {
    // DAOs werden hier hinzugefügt
    // Beispiel: abstract fun jobDao(): JobDao
}
