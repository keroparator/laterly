package com.keroparator.laterly.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    /**
     * Karma sıralama: okunmamışlar üstte (en yeni kaydedilen en başta),
     * okunanlar altta (en son okunan en altta).
     */
    @Query(
        """
        SELECT * FROM items
        ORDER BY
            CASE WHEN readAt IS NULL THEN 0 ELSE 1 END,
            CASE WHEN readAt IS NULL THEN -createdAt ELSE readAt END,
            id DESC
        """
    )
    fun observeAll(): Flow<List<Item>>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun get(id: Long): Item?

    @Query("SELECT * FROM items WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): Item?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: Item): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restore(item: Item)

    @Update
    suspend fun update(item: Item)

    @Query("UPDATE items SET readAt = :readAt WHERE id = :id")
    suspend fun setReadAt(id: Long, readAt: Long?)

    @Query("UPDATE items SET createdAt = :createdAt, readAt = NULL WHERE id = :id")
    suspend fun bumpToTop(id: Long, createdAt: Long)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun delete(id: Long)
}
