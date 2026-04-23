package com.example.bloood

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.bloood.dao.BmiDao
import com.example.bloood.dao.HealthTipDao
import com.example.bloood.data.BmiRecord
import com.example.bloood.data.HealthTip
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import timber.log.Timber

@Database(
    entities = [BmiRecord::class, HealthTip::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun bmiDao(): BmiDao
    abstract fun healthTipDao(): HealthTipDao

    companion object {
        const val DATABASE_NAME = "raktasetu_db"

        fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .addCallback(SeedCallback(context))
                .fallbackToDestructiveMigration()
                .build()
        }
    }

    /**
     * Seeds health tips from assets/health_tips.json on first database creation.
     * Uses IGNORE conflict strategy in the DAO so re-installs don't duplicate data.
     */
    private class SeedCallback(private val context: Context) : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val json = context.assets
                        .open("health_tips.json")
                        .bufferedReader()
                        .use { it.readText() }
                    val array = JSONArray(json)
                    val tips = (0 until array.length()).map { i ->
                        val obj = array.getJSONObject(i)
                        HealthTip(
                            id = obj.getInt("id"),
                            category = obj.getString("category"),
                            title = obj.getString("title"),
                            description = obj.getString("description"),
                            iconRes = obj.getString("iconRes")
                        )
                    }
                    // Get a fresh DAO reference from the DB instance
                    // (can't use 'this' AppDatabase here — it's a static callback)
                    db.execSQL("INSERT OR IGNORE INTO health_tips (id, category, title, description, iconRes) VALUES ${
                        tips.joinToString(",") { t ->
                            "('${t.id}','${t.category.replace("'","''")}','${t.title.replace("'","''")}','${t.description.replace("'","''")}','${t.iconRes}')"
                        }
                    }")
                    Timber.d("Health tips seeded: ${tips.size} items")
                } catch (e: Exception) {
                    Timber.e(e, "Failed to seed health tips")
                }
            }
        }
    }
}
