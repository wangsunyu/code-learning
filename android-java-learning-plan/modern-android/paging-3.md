# Paging 3 分页加载

> Paging 3 是 Android Jetpack 提供的分页加载库，帮助你在 RecyclerView / Compose 中高效加载大量数据。

---

## 前置知识

- 完成 Week 6（网络请求）和 Week 7（Room + ViewModel + LiveData）。
- 理解 RecyclerView 的 Adapter 机制。

---

## 1. 为什么需要分页？

假设你要展示一个新闻列表，有 1000 条数据：

| 方案 | 问题 |
|------|------|
| 一次性加载全部 | 内存占用高、加载慢、流量浪费 |
| 手动实现分页 | 代码复杂，边界情况多（下拉刷新、上拉加载、重试、空数据） |
| **Paging 3** | 官方库，自动处理分页逻辑，与 Room/Retrofit 无缝集成 |

---

## 2. Paging 3 核心组件

| 组件 | 作用 |
|------|------|
| `PagingData` | 一页数据的封装 |
| `PagingSource` | 定义数据来源（网络 / 数据库）和加载逻辑 |
| `Pager` | 配置分页参数，生成数据流 |
| `PagingDataAdapter` | 专门用于展示分页数据的 Adapter |

---

## 3. 基本使用流程

### 3.1 创建 PagingSource

```java
package com.example.pagingdemo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.paging.PagingSource;
import androidx.paging.PagingState;
import java.util.List;

public class NewsPagingSource extends PagingSource<Integer, News> {

    private final NewsApiService apiService;

    public NewsPagingSource(NewsApiService apiService) {
        this.apiService = apiService;
    }

    @Nullable
    @Override
    public Integer getRefreshKey(@NonNull PagingState<Integer, News> state) {
        // 刷新时从哪一页开始
        return 1;
    }

    @NonNull
    @Override
    public LoadResult<Integer, News> load(@NonNull LoadParams<Integer> params) {
        try {
            int page = params.getKey() != null ? params.getKey() : 1;
            List<News> newsList = apiService.getNews(page, params.getLoadSize());

            return new LoadResult.Page<>(
                newsList,
                page > 1 ? page - 1 : null,  // 上一页 key
                newsList.isEmpty() ? null : page + 1  // 下一页 key
            );
        } catch (Exception e) {
            return new LoadResult.Error<>(e);
        }
    }
}
```

### 3.2 在 Repository 中创建 Pager

```java
package com.example.pagingdemo;

import androidx.paging.Pager;
import androidx.paging.PagingConfig;
import androidx.paging.PagingData;
import kotlinx.coroutines.flow.Flow;

public class NewsRepository {

    private final NewsApiService apiService;

    public NewsRepository(NewsApiService apiService) {
        this.apiService = apiService;
    }

    public Flow<PagingData<News>> getNewsStream() {
        return new Pager<>(
            new PagingConfig(
                20,      // 每页加载 20 条
                10,      // 预加载阈值：距离底部 10 条时开始加载下一页
                false,   // 是否启用占位符
                20,      // 初始加载数量
                20 * 3   // 最大缓存数量
            ),
            () -> new NewsPagingSource(apiService)
        ).getFlow();
    }
}
```

### 3.3 ViewModel 暴露数据流

```java
package com.example.pagingdemo;

import androidx.lifecycle.ViewModel;
import androidx.lifecycle.viewModelScope;
import androidx.paging.PagingData;
import androidx.paging.cachedIn;
import kotlinx.coroutines.flow.Flow;

public class NewsViewModel extends ViewModel {

    private final NewsRepository repository;

    public NewsViewModel(NewsRepository repository) {
        this.repository = repository;
    }

    public Flow<PagingData<News>> getNews() {
        // cachedIn：配置改变（如旋转屏幕）时不重新加载
        return repository.getNewsStream().cachedIn(viewModelScope);
    }
}
```

### 3.4 Adapter 使用 PagingDataAdapter

```java
package com.example.pagingdemo;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.paging.PagingDataAdapter;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

public class NewsPagingAdapter extends PagingDataAdapter<News, NewsPagingAdapter.ViewHolder> {

    public NewsPagingAdapter() {
        super(new DiffUtil.ItemCallback<News>() {
            @Override
            public boolean areItemsTheSame(@NonNull News oldItem, @NonNull News newItem) {
                return oldItem.getId().equals(newItem.getId());
            }

            @Override
            public boolean areContentsTheSame(@NonNull News oldItem, @NonNull News newItem) {
                return oldItem.equals(newItem);
            }
        });
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_news, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        News news = getItem(position);
        if (news != null) {
            holder.title.setText(news.getTitle());
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title;

        ViewHolder(View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tvTitle);
        }
    }
}
```

### 3.5 Activity 中订阅数据

```java
package com.example.pagingdemo;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.lifecycleScope;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import kotlinx.coroutines.launch;

public class NewsActivity extends AppCompatActivity {

    private NewsViewModel viewModel;
    private NewsPagingAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_news);

        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new NewsPagingAdapter();
        recyclerView.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(NewsViewModel.class);

        lifecycleScope.launch {
            viewModel.getNews().collect(pagingData -> {
                adapter.submitData(pagingData);
            });
        }
    }
}
```

---

## 4. Paging 3 与 Room 结合

如果数据需要离线缓存，可以用 `RemoteMediator` 实现"网络+数据库"双数据源：

```
用户滑动列表 → RemoteMediator 检查本地数据 → 不够时从网络加载 → 存入 Room → PagingSource 从 Room 读取
```

这是 Paging 3 的高级用法，具体实现参考官方文档。

---

## 5. 常见坑点

1. **没有使用 `cachedIn`**：旋转屏幕后会重新加载第一页。
2. **`areItemsTheSame` 判断错误**：导致列表闪烁或更新异常。
3. **忽略 `getItem(position)` 返回 null**：快速滑动时，新页面还没加载，对应位置为 null。
4. **分页 key 计算错误**：导致重复加载或遗漏数据。

---

## 练习建议

将 Day 42 的新闻阅读 App v1 加入分页功能：
- 用 Paging 3 加载新闻列表
- 每页 20 条
- 滑到底部自动加载下一页
- 加载失败时显示重试按钮
