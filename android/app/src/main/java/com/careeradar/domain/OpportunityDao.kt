package com.careeradar.domain

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.careeradar.model.Opportunity
import kotlinx.coroutines.flow.Flow

@Dao
interface OpportunityDao {
    @Query("SELECT * FROM opportunities ORDER BY discoveredDate DESC")
    fun getAll(): Flow<List<Opportunity>>

    @Query("SELECT * FROM opportunities WHERE saved = 1 ORDER BY discoveredDate DESC")
    fun getSaved(): Flow<List<Opportunity>>

    @Query("SELECT * FROM opportunities WHERE applied = 1 ORDER BY discoveredDate DESC")
    fun getApplied(): Flow<List<Opportunity>>

    @Query("SELECT * FROM opportunities WHERE mode = :mode ORDER BY discoveredDate DESC")
    fun getByMode(mode: String): Flow<List<Opportunity>>

    @Query("SELECT * FROM opportunities WHERE compatibilityScore >= :minScore ORDER BY compatibilityScore DESC, discoveredDate DESC")
    fun getByMinCompatibility(minScore: Double): Flow<List<Opportunity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<Opportunity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: Opportunity)

    @Update
    suspend fun update(item: Opportunity)

    @Query("UPDATE opportunities SET saved = :saved WHERE id = :id")
    suspend fun setSaved(id: String, saved: Boolean)

    @Query("UPDATE opportunities SET applied = :applied WHERE id = :id")
    suspend fun setApplied(id: String, applied: Boolean)

    @Query("SELECT COUNT(*) FROM opportunities WHERE status != 'expirada' AND status != 'indisponível'")
    suspend fun countActive(): Int

    @Query("DELETE FROM opportunities")
    suspend fun clearAll()
}
