package com.careeradar.domain

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.careeradar.model.Event
import com.careeradar.model.NewsItem
import com.careeradar.model.Opportunity
import com.careeradar.model.Post

@Database(
    entities = [Opportunity::class, NewsItem::class, Event::class, Post::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun opportunityDao(): OpportunityDao
    abstract fun newsDao(): NewsDao
    abstract fun eventDao(): EventDao
    abstract fun postDao(): PostDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "career_radar_db"
                )
                    // Sem fallback destrutivo: favoritos/candidaturas não podem
                    // ser apagados por uma mudança de schema. Migrações futuras
                    // devem ser explícitas (version + Migration).
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
