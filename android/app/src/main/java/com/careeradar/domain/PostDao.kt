package com.careeradar.domain

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.careeradar.model.Post
import kotlinx.coroutines.flow.Flow

@Dao
interface PostDao {
    @Query("SELECT * FROM posts ORDER BY createdDate DESC")
    fun getAll(): Flow<List<Post>>

    @Query("SELECT * FROM posts WHERE saved = 1 ORDER BY createdDate DESC")
    fun getSaved(): Flow<List<Post>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<Post>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: Post)

    @Update
    suspend fun update(item: Post)

    @Query("UPDATE posts SET saved = :saved WHERE id = :id")
    suspend fun setSaved(id: String, saved: Boolean)

    @Query("UPDATE posts SET status = :status, publishedManually = :published WHERE id = :id")
    suspend fun setStatus(id: String, status: String, published: Boolean)

    @Query("DELETE FROM posts")
    suspend fun clearAll()
}
