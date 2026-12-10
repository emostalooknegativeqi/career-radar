package com.careeradar.domain

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.careeradar.model.NewsItem
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsDao {
    @Query("SELECT * FROM news ORDER BY publishedDate DESC, discoveredDate DESC")
    fun getAll(): Flow<List<NewsItem>>

    @Query("SELECT * FROM news WHERE saved = 1 ORDER BY publishedDate DESC")
    fun getSaved(): Flow<List<NewsItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<NewsItem>)

    @Update
    suspend fun update(item: NewsItem)

    @Query("UPDATE news SET saved = :saved WHERE id = :id")
    suspend fun setSaved(id: String, saved: Boolean)

    @Query("DELETE FROM news")
    suspend fun clearAll()
}
