package com.example.day21

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * 离线优先的新闻 Repository。
 * UI 始终观察 Room 的 Flow，网络仅作为刷新触发器。
 * 新增缓存去重逻辑：若内容未变化，保留旧的 fetchedAt 时间。
 */
class NewsRepository(
    private val api: NewsApiService,
    private val dao: ArticleDao
) {
    fun getArticles(): Flow<List<ArticleEntity>> = dao.observeAll()

    suspend fun refresh(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = api.fetchTopNews()
            val fetchedAt = System.currentTimeMillis()
            val newArticles = response.articles.map { it.toEntity(fetchedAt) }

            val existing = dao.getAll().associateBy { it.id }
            val toInsert = newArticles.map { new ->
                val old = existing[new.id]
                if (old != null && old.title == new.title && old.summary == new.summary) {
                    old
                } else {
                    new
                }
            }
            dao.insertAll(toInsert)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
