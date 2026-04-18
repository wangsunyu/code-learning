package com.example.day26

import androidx.paging.PagingSource
import androidx.paging.PagingState

/**
 * 演示：基于 Retrofit 的 Paging 3 PagingSource 实现
 */

data class NewsPageResponse(
    val data: List<Article>,
    val nextPage: Int?
)

interface NewsPageApi {
    suspend fun getNews(page: Int, pageSize: Int = 20): NewsPageResponse
}

class NewsPagingSource(
    private val api: NewsPageApi
) : PagingSource<Int, Article>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Article> {
        val page = params.key ?: 1
        return try {
            val response = api.getNews(page = page, pageSize = params.loadSize)
            LoadResult.Page(
                data = response.data,
                prevKey = if (page == 1) null else page - 1,
                nextKey = response.nextPage
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, Article>): Int? {
        return state.anchorPosition?.let { anchorPosition ->
            val anchorPage = state.closestPageToPosition(anchorPosition)
            anchorPage?.prevKey?.plus(1) ?: anchorPage?.nextKey?.minus(1)
        }
    }
}
