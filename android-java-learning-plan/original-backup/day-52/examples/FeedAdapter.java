package com.example.day52;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.paging.PagingDataAdapter;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.core.db.entity.FeedItemEntity;
import com.example.feature.feed.R;

/**
 * Feed 列表的 PagingDataAdapter，支持占位符和点击跳转详情。
 */
public class FeedAdapter extends PagingDataAdapter<FeedItemEntity, FeedAdapter.ViewHolder> {

    private final OnItemClickListener listener;

    public FeedAdapter(@NonNull OnItemClickListener listener) {
        super(new DiffUtil.ItemCallback<FeedItemEntity>() {
            @Override
            public boolean areItemsTheSame(@NonNull FeedItemEntity oldItem,
                                             @NonNull FeedItemEntity newItem) {
                return oldItem.itemId.equals(newItem.itemId);
            }

            @Override
            public boolean areContentsTheSame(@NonNull FeedItemEntity oldItem,
                                              @NonNull FeedItemEntity newItem) {
                return oldItem.title.equals(newItem.title)
                        && oldItem.isFavorite == newItem.isFavorite;
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_feed, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        FeedItemEntity item = getItem(position);
        if (item == null) {
            // 占位符状态：可显示加载占位图或 shimmer
            holder.showPlaceholder();
            return;
        }
        holder.bind(item, listener);
    }

    public interface OnItemClickListener {
        void onItemClick(@NonNull String itemId);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView cover;
        final TextView title;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            cover = itemView.findViewById(R.id.cover);
            title = itemView.findViewById(R.id.title);
        }

        void bind(@NonNull FeedItemEntity item, @NonNull OnItemClickListener listener) {
            title.setText(item.title);
            Glide.with(cover.getContext())
                    .load(item.coverUrl)
                    .placeholder(R.drawable.placeholder)
                    .into(cover);
            itemView.setOnClickListener(v -> listener.onItemClick(item.itemId));
        }

        void showPlaceholder() {
            title.setText("加载中...");
            cover.setImageResource(R.drawable.placeholder);
            itemView.setOnClickListener(null);
        }
    }
}
