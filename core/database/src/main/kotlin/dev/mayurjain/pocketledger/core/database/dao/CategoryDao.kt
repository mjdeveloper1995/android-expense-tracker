package dev.mayurjain.pocketledger.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import dev.mayurjain.pocketledger.core.database.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY type DESC, sort_order")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert
    suspend fun insertAll(categories: List<CategoryEntity>)
}
