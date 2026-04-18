package com.example.day31

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.asynclayoutinflater.view.AsyncLayoutInflater
import androidx.recyclerview.widget.RecyclerView
import java.util.Collections

/**
 * 演示：RecyclerView Adapter 结合 AsyncLayoutInflater 预取 ViewHolder
 */
class PrefetchAdapter(
    private val items: List<String>,
    private val prefetchDistance: Int = 3
) : RecyclerView.Adapter<PrefetchAdapter.Holder>() {

    private val prefetchCache = Collections.synchronizedList(mutableListOf<View>())

    init {
        // 初始化时预创建部分 view（实际项目中应在 attach 到 RecyclerView 后获取 context）
    }

    fun attachAndPrefetch(context: android.content.Context) {
        val asyncInflater = AsyncLayoutInflater(context)
        repeat(prefetchDistance) {
            asyncInflater.inflate(
                android.R.layout.simple_list_item_1,
                null,
                false
            ) { view, _, _ ->
                prefetchCache.add(view)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val cached = prefetchCache.removeFirstOrNull()
        val view = cached ?: LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_1, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val textView = itemView.findViewById<android.widget.TextView>(android.R.id.text1)
        fun bind(text: String) {
            textView.text = text
        }
    }
}
