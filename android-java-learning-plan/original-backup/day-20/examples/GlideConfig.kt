package com.example.day20

import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions

/**
 * Glide 配置示例：RecyclerView 商品列表的图片加载优化。
 * 使用 override 限制加载尺寸，使用 ALL 缓存策略同时缓存原始数据和变换后数据。
 */
object GlideConfig {

    fun listItemOptions(): RequestOptions {
        return RequestOptions()
            .override(200, 200)
            .centerCrop()
            .diskCacheStrategy(DiskCacheStrategy.ALL)
    }
}
