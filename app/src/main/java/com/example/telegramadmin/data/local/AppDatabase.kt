package com.example.telegramadmin.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.telegramadmin.data.local.dao.ActivityLogDao
import com.example.telegramadmin.data.local.dao.AuthorizedChatDao
import com.example.telegramadmin.data.local.dao.RuleDao
import com.example.telegramadmin.data.local.entity.ActivityLogEntity
import com.example.telegramadmin.data.local.entity.AuthorizedChatEntity
import com.example.telegramadmin.data.local.entity.RuleEntity

@Database(
    entities = [RuleEntity::class, ActivityLogEntity::class, AuthorizedChatEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun ruleDao(): RuleDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun authorizedChatDao(): AuthorizedChatDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "telegram_admin.db"
                ).build().also { INSTANCE = it }
            }
    }
}
