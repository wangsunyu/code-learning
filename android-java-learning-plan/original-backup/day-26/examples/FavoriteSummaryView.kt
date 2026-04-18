package com.example.day26

import androidx.room.Dao
import androidx.room.Database
import androidx.room.DatabaseView
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * 演示：Room Database View 定义与 DAO 查询
 */

@DatabaseView(
    "SELECT id, title, author FROM article WHERE isFavorite = 1"
)
data class FavoriteSummary(
    val id: String,
    val title: String,
    val author: String
)

@Dao
interface FavoriteSummaryDao {
    @Query("SELECT * FROM favorite_summary")
    fun getAll(): Flow<List<FavoriteSummary>>
}

@Database(
    entities = [Article::class],
    views = [FavoriteSummary::class],
    version = 1
)
abstract class ArticleDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao
    abstract fun favoriteSummaryDao(): FavoriteSummaryDao
}
