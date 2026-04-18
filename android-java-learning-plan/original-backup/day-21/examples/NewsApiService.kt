package com.example.day21

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * 新闻 API 接口，使用 suspend 函数与 Kotlin 协程配合。
 */
interface NewsApiService {
    @GET("v2/top-headlines")
    suspend fun fetchTopNews(@Query("country") country: String = "us"): NewsResponse
}

data class NewsResponse(val articles: List<ArticleDto>)

data class ArticleDto(
    val id: String?,
    val title: String,
    val summary: String,
    val imageUrl: String,
    val content: String
) {
    fun toEntity(fetchedAt: Long): ArticleEntity {
        return ArticleEntity(
            id = id ?: title,
            title = title,
            summary = summary,
            imageUrl = imageUrl,
            content = content,
            timestamp = fetchedAt
        )
    }
}
