package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.WebAppEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [WebAppEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun webAppDao(): WebAppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "webnative_database"
                )
                .addCallback(DatabaseCallback(scope))
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateInitialApps(database.webAppDao())
                    }
                }
            }

            suspend fun populateInitialApps(dao: WebAppDao) {
                val defaultApps = listOf(
                    WebAppEntity(
                        name = "YouTube Ultra",
                        url = "https://m.youtube.com",
                        iconType = "EMOJI",
                        iconValue = "▶️",
                        accentColor = 0xFFFF0000,
                        category = "Entretenimiento",
                        isFullscreen = true,
                        isHardwareBoostEnabled = true,
                        isAdBlockEnabled = true,
                        isBatterySaverBypassEnabled = true
                    ),
                    WebAppEntity(
                        name = "ChatGPT AI",
                        url = "https://chatgpt.com",
                        iconType = "EMOJI",
                        iconValue = "🤖",
                        accentColor = 0xFF10A37F,
                        category = "IA & Herramientas",
                        isFullscreen = true,
                        isHardwareBoostEnabled = true,
                        isAdBlockEnabled = true,
                        isBatterySaverBypassEnabled = true
                    ),
                    WebAppEntity(
                        name = "Notion Workspace",
                        url = "https://www.notion.so",
                        iconType = "EMOJI",
                        iconValue = "📝",
                        accentColor = 0xFF111827,
                        category = "Productividad",
                        isFullscreen = true,
                        isHardwareBoostEnabled = true,
                        isAdBlockEnabled = false,
                        isBatterySaverBypassEnabled = true
                    ),
                    WebAppEntity(
                        name = "GitHub Mobile",
                        url = "https://github.com",
                        iconType = "EMOJI",
                        iconValue = "🐙",
                        accentColor = 0xFF24292E,
                        category = "Desarrollo",
                        isFullscreen = true,
                        isHardwareBoostEnabled = true,
                        isAdBlockEnabled = false,
                        isBatterySaverBypassEnabled = true
                    ),
                    WebAppEntity(
                        name = "Canva Design Studio",
                        url = "https://www.canva.com",
                        iconType = "EMOJI",
                        iconValue = "🎨",
                        accentColor = 0xFF7D2AE8,
                        category = "Productividad",
                        isFullscreen = true,
                        isHardwareBoostEnabled = true,
                        isAdBlockEnabled = true,
                        isBatterySaverBypassEnabled = true
                    ),
                    WebAppEntity(
                        name = "Twitch Live",
                        url = "https://m.twitch.tv",
                        iconType = "EMOJI",
                        iconValue = "🎮",
                        accentColor = 0xFF9146FF,
                        category = "Entretenimiento",
                        isFullscreen = true,
                        isHardwareBoostEnabled = true,
                        isAdBlockEnabled = true,
                        isBatterySaverBypassEnabled = true
                    ),
                    WebAppEntity(
                        name = "X / Twitter",
                        url = "https://x.com",
                        iconType = "EMOJI",
                        iconValue = "✖️",
                        accentColor = 0xFF1DA1F2,
                        category = "Redes Sociales",
                        isFullscreen = true,
                        isHardwareBoostEnabled = true,
                        isAdBlockEnabled = true,
                        isBatterySaverBypassEnabled = true
                    )
                )
                for (app in defaultApps) {
                    dao.insertWebApp(app)
                }
            }
        }
    }
}
