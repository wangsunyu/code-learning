package com.example.day26

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * 演示：Repository 模式 + Room + Retrofit 的统一数据入口
 */

// 假设的实体与接口
data class Article(
    val id: String,
    val title: String,
    val author: String,
    val content: String,
    val isFavorite: Boolean,
    val publishedAt: Long
)

interface ArticleDao {
    fun getAllArticles(): Flow<List<Article>>
    suspend fun insertAll(articles: List<Article>)
    suspend fun clearArticles()
}

interface NewsApiService {
    suspend fun fetchLatestNews(): NewsResponse
}

data class NewsResponse(
    val articles: List<Article>
)

class NewsRepository @Inject constructor(
    private val articleDao: ArticleDao,
    private val apiService: NewsApiService
) {
    /**
     * 始终返回 Room 本地数据流
     */
    fun observeArticles(): Flow<List<Article>> = articleDao.getAllArticles()
        .flowOn(Dispatchers.IO)

    /**
     * 从网络拉取并写入 Room。
     * 失败时返回 Result.failure，UI 层仍可通过 observeArticles() 读取缓存。
     */
    suspend fun refresh(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.fetchLatestNews()
            articleDao.insertAll(response.articles)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
