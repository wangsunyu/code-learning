package com.example.day16

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * 新闻文章 DAO，演示索引设计、批量插入、查询计划优化。
 */
@Entity(
    tableName = "articles",
    indices = [
        Index(value = ["category", "publishTime"], name = "index_articles_category_time"),
        Index(value = ["category", "id", "title"], name = "index_articles_category_id_title")
    ]
)
data class Article(
    @PrimaryKey val id: String,
    val category: String,
    val publishTime: Long,
    val title: String,
    val content: String
)

@Fts4(contentEntity = Article::class)
@Entity(tableName = "article_fts")
data class ArticleFts(
    val title: String,
    val content: String
)

@Dao
interface ArticleDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(articles: List<Article>)

    @Query("""
        SELECT * FROM articles
        WHERE category = :cat
          AND publishTime BETWEEN :start AND :end
        ORDER BY publishTime DESC
    """)
    suspend fun queryByCategoryAndTime(
        cat: String,
        start: Long,
        end: Long
    ): List<Article>

    @Query("SELECT id, title FROM articles WHERE category = :cat")
    suspend fun queryTitlesByCategory(cat: String): List<ArticleMini>

    @Query("SELECT * FROM articles ORDER BY publishTime DESC")
    fun observeAll(): Flow<List<Article>>

    @Query("""
        SELECT articles.* FROM articles
        JOIN article_fts ON articles.id = article_fts.rowid
        WHERE article_fts MATCH :query
        ORDER BY rank
    """)
    suspend fun searchArticles(query: String): List<Article>
}

data class ArticleMini(
    val id: String,
    val title: String
)
