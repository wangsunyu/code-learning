# Day 40：Glide 图片加载

## 学习目标

1. 理解 Glide 的作用和基本用法。
2. 掌握图片加载的常用配置（占位图、错误图、缓存策略）。
3. 了解 Glide 的生命周期绑定机制。

## 前置知识

- Day 39：主线程限制与线程切换

---

## 1. 什么是 Glide

Glide 是 Android 主流的图片加载库，它的核心优势：
- **生命周期感知**：自动绑定 Activity/Fragment 生命周期，页面销毁时取消请求
- **三级缓存**：内存缓存 → 磁盘缓存 → 网络加载
- **自动压缩**：根据 ImageView 尺寸自动缩放图片，减少内存占用
- **支持 GIF/WebP**：可加载动态图

### 与 iOS / 前端的对比

| 特性 | Android/Glide | iOS/SDWebImage | 前端 |
|------|--------------|----------------|------|
| 图片加载库 | Glide | SDWebImage / Kingfisher | img tag + lazy loading |
| 生命周期绑定 | 是（自动） | 是（需手动配置） | 无（需自行管理） |
| 内存缓存 | LruCache | NSCache | 浏览器缓存 |
| 磁盘缓存 | 有 | 有 | HTTP Cache |
| GIF 支持 | 原生支持 | 需额外配置 | 原生支持 |

---

## 2. 添加依赖

```gradle
dependencies {
    implementation 'com.github.bumptech.glide:glide:4.16.0'
    annotationProcessor 'com.github.bumptech.glide:compiler:4.16.0'
}
```

---

## 3. 基本用法

### 3.1 加载网络图片

```java
// MainActivity.java
import com.bumptech.glide.Glide;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ImageView imageView = findViewById(R.id.image_view);
        String imageUrl = "https://picsum.photos/400/300";

        Glide.with(this)
            .load(imageUrl)
            .into(imageView);
    }
}
```

### 3.2 加载本地资源

```java
// 加载 drawable
Glide.with(this).load(R.drawable.photo).into(imageView);

// 加载本地文件
Glide.with(this).load(new File("/path/to/image.jpg")).into(imageView);

// 加载 URI
Glide.with(this).load(imageUri).into(imageView);
```

---

## 4. 常用配置

### 4.1 占位图和错误图

```java
Glide.with(this)
    .load(imageUrl)
    .placeholder(R.drawable.loading)      // 加载中显示的图片
    .error(R.drawable.error)              // 加载失败显示的图片
    .fallback(R.drawable.empty)           // URL 为 null 时显示的图片
    .into(imageView);
```

### 4.2 图片变换（圆角、圆形）

```java
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;

// 圆角（半径 16dp）
Glide.with(this)
    .load(imageUrl)
    .transform(new RoundedCorners(16))
    .into(imageView);

// 圆形裁剪
Glide.with(this)
    .load(imageUrl)
    .transform(new CircleCrop())
    .into(imageView);
```

### 4.3 缓存策略

```java
Glide.with(this)
    .load(imageUrl)
    .diskCacheStrategy(DiskCacheStrategy.ALL)    // 缓存所有版本
    .skipMemoryCache(false)                       // 使用内存缓存
    .into(imageView);
```

缓存策略选项：
- `DiskCacheStrategy.ALL`：缓存原始图片和转换后的图片
- `DiskCacheStrategy.NONE`：不缓存到磁盘
- `DiskCacheStrategy.DATA`：只缓存原始图片
- `DiskCacheStrategy.RESOURCE`：只缓存转换后的图片

---

## 5. 在 RecyclerView 中使用 Glide

RecyclerView 列表中加载图片是最常见的场景：

```java
public class PhotoAdapter extends RecyclerView.Adapter<PhotoAdapter.PhotoHolder> {
    private List<String> imageUrls;
    private Context context;

    public PhotoAdapter(Context context, List<String> imageUrls) {
        this.context = context;
        this.imageUrls = imageUrls;
    }

    @Override
    public void onBindViewHolder(@NonNull PhotoHolder holder, int position) {
        String url = imageUrls.get(position);

        Glide.with(context)
            .load(url)
            .placeholder(R.drawable.loading)
            .error(R.drawable.error)
            .centerCrop()
            .into(holder.imageView);
    }

    // ...
}
```

**关键点**：在 Adapter 中使用 `Glide.with(context)` 而不是 `Glide.with(holder.itemView)`，避免在 ViewHolder 复用时出现生命周期问题。

---

## 6. 完整示例：图片画廊

文件路径：`examples/GlideGallery/`（完整 Android 项目）

```java
public class GalleryActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private PhotoAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gallery);

        recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));

        List<String> urls = Arrays.asList(
            "https://picsum.photos/300/300?random=1",
            "https://picsum.photos/300/300?random=2",
            "https://picsum.photos/300/300?random=3",
            "https://picsum.photos/300/300?random=4"
        );

        adapter = new PhotoAdapter(this, urls);
        recyclerView.setAdapter(adapter);
    }
}
```

---

## 7. 常见错误

1. **在子线程调用 Glide.with(activity)**：Glide 需要在主线程初始化请求，但加载过程自动在后台执行。
2. **忘记设置 ImageView 的尺寸**：如果 ImageView 使用 `wrap_content`，Glide 无法正确缩放图片，可能导致内存浪费。建议设置固定尺寸或 `match_parent`。
3. **RecyclerView 滚动时图片错位**：由于 ViewHolder 复用，旧的图片请求可能在新的 ViewHolder 上完成。Glide 通过生命周期绑定和请求标签自动处理，但如果手动管理图片，需要注意取消旧请求。
4. **加载大图导致 OOM**：Glide 默认会根据 ImageView 尺寸缩放，但如果直接加载原始 Bitmap（如通过 `.asBitmap().load()`），仍需注意内存限制。

---

## 今日作业

见 `exercises.md`。
