package com.example.day21

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Article 数据访问对象，支持 Flow 观察与批量插入。
 */
@Dao
interface ArticleDao {
    @Query("SELECT * FROM article ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM article ORDER BY timestamp DESC")
    suspend fun getAll(): List<ArticleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(articles: List<ArticleEntity>)

    @Query("DELETE FROM article WHERE timestamp < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long)
}
