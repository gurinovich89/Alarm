package com.coolchoice.wakeup.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch


@Database(
    entities = [AlarmEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AlarmDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao

    companion object {
        @Volatile
        private var INSTANCE: AlarmDatabase? = null

        fun getInstance(context: Context): AlarmDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                AlarmDatabase::class.java,
                "alarm-db"
            ).addCallback(object : RoomDatabase.Callback() {
                override fun onOpen(db: SupportSQLiteDatabase) {
                    super.onOpen(db)
                    // Seed using DAO + AlarmEntity if empty (first open after creation)
                    INSTANCE?.let { database ->
                        CoroutineScope(Dispatchers.IO).launch {
                            val dao = database.alarmDao()
                            if (dao.count() == 0) {
                                dao.insert(AlarmEntity(hour = 8, minute = 0, enabled = true))
                            }
                        }
                    }
                }
            }).build().also { INSTANCE = it }
        }
    }
}

