package dev.mayurjain.pocketledger.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import dev.mayurjain.pocketledger.core.database.entity.EntryEntity
import dev.mayurjain.pocketledger.core.database.entity.EntryWithCategoryRow
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {
    @Transaction
    @Query("SELECT * FROM entries ORDER BY epoch_day DESC, created_at DESC")
    fun observeAll(): Flow<List<EntryWithCategoryRow>>

    @Transaction
    @Query(
        """
        SELECT * FROM entries
        WHERE epoch_day BETWEEN :fromEpochDay AND :toEpochDay
        ORDER BY epoch_day DESC, created_at DESC
        """,
    )
    fun observeBetween(fromEpochDay: Long, toEpochDay: Long): Flow<List<EntryWithCategoryRow>>

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun get(id: Long): EntryEntity?

    @Upsert
    suspend fun upsert(entry: EntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<EntryEntity>)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("DELETE FROM entries")
    suspend fun deleteAll()
}
