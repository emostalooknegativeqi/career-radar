package com.careeradar.domain

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.careeradar.model.Event
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY eventDate ASC, publishedDate DESC")
    fun getAll(): Flow<List<Event>>

    @Query("SELECT * FROM events WHERE saved = 1 ORDER BY eventDate ASC")
    fun getSaved(): Flow<List<Event>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<Event>)

    @Update
    suspend fun update(item: Event)

    @Query("UPDATE events SET saved = :saved WHERE id = :id")
    suspend fun setSaved(id: String, saved: Boolean)

    @Query("DELETE FROM events")
    suspend fun clearAll()
}
