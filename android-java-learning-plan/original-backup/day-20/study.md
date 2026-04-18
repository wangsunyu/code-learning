# 第二十天：Bitmap 内存计算、LRUCache、Glide 架构解析（生命周期绑定 + 三级缓存）

## 学习目标

1. 掌握 Bitmap 在 Java Heap 与 Native Heap 中的内存占用计算方式，理解不同像素格式（ARGB_8888、RGB_565 等）对内存的影响。
2. 手写并深入理解 LruCache 的 `LinkedHashMap` 双向链表实现，能够根据业务场景自定义 `sizeOf()` 和 `entryRemoved()`。
3. 通过 Glide 源码分析其生命周期绑定、三级缓存（Active Resources / Memory Cache / Disk Cache）与请求管理架构。
4. 建立图片加载框架的选型与内存优化方法论，能够排查 OOM、图片错位、缓存失效等常见问题。

## 核心概念

### 一、Bitmap 内存占用

Bitmap 内存 = `width × height × 每个像素字节数`。配置决定像素格式：

- `ARGB_8888`：4 字节/像素（默认，质量最高，支持透明通道）。
- `RGB_565`：2 字节/像素（无透明通道，适合不透明大图）。
- `ARGB_4444`：2 字节/像素（已废弃，质量差，不建议使用）。
- `ALPHA_8`：1 字节/像素（仅透明度蒙版，极少使用）。
- `RGBA_F16` / `HARDWARE`：Android 8.0+ 引入，支持广色域和硬件加速渲染。

Android 3.0 之前，Bitmap 像素数据存放在 Native Heap，通过 `Bitmap.getRowBytes() * height` 计算；Android 3.0 ~ 7.0，像素数据迁移到 Java Heap；Android 8.0 之后，Native 内存由 `HardwareBuffer` 管理，但应用层仍可通过 `Bitmap.getAllocationByteCount()` 获取总占用。

关键 API：
- `getByteCount()`：返回 Bitmap 在内存中的字节数（Android 8.0+ 可能不包含 HardwareBuffer 的额外开销）。
- `getAllocationByteCount()`：返回 Bitmap 实际分配的总字节数（包含复用时的原始分配大小），是更准确的指标。

### 二、LruCache 实现原理

Android `LruCache` 基于 `LinkedHashMap`（`accessOrder = true`）：
- `get()` / `put()` 触发 `LinkedHashMap` 的访问排序，最近使用的元素移到链表尾部。
- 当 `size > maxSize` 时，从链表头部（最久未使用）移除元素，调用 `entryRemoved()` 回调。
- 线程安全通过 `synchronized` 方法保证。

`LinkedHashMap` 的 `accessOrder = true` 是其 LRU 特性的核心。每次访问（`get` 或 `put`）都会将访问的节点移动到链表尾部，头部始终是最久未使用的节点。`trimToSize()` 方法通过循环移除头部节点，直到 `size <= maxSize`。

### 三、Glide 三级缓存

1. **Active Resources**：当前正在显示的 Bitmap（弱引用缓存），生命周期与 Request 绑定。当 ImageView 被回收或页面销毁时，弱引用失效，Bitmap 可被 GC 回收。
2. **Memory Cache**：`LruResourceCache`（基于 `LruCache` 的内存缓存），存储已解码的 Bitmap。命中后会将资源移动到 `Active Resources`，避免被 LruCache 立即回收。
3. **Disk Cache**：基于 `DiskLruCache`，分为 `DATA`（原始网络数据）和 `RESOURCE`（变换后的图片数据）。`DATA` 缓存保证网络请求可复用；`RESOURCE` 缓存避免重复解码与变换。

### 四、Glide 生命周期绑定

Glide 通过 `RequestManagerRetriever` 获取 `RequestManager`：
- 传入 `Activity` / `Fragment` 时，Glide 注入一个不可见的 `SupportRequestManagerFragment`。
- 该 Fragment 监听 `onDestroy()`，在页面销毁时自动取消并回收请求，避免内存泄漏。
- 对于 `ApplicationContext`，Glide 使用全局的 `RequestManager`，生命周期与 Application 绑定，不会自动取消请求。

## 源码分析

### Glide 请求发起路径（逐行解读）

```java
// RequestManager.java
public RequestBuilder<Drawable> load(String url) {
    return asDrawable().load(url);
}
```
- `RequestManager` 是 Glide 的入口类，负责构建 `RequestBuilder`。
- `asDrawable()` 指定目标资源类型为 `Drawable`。

```java
// Glide 内部构建 SingleRequest
Request request = SingleRequest.obtain(...);
target.setRequest(request);
request.begin();
```
- `SingleRequest` 是 Glide 的核心请求类，协调 `Engine` 加载图片。
- `Target` 是图片的承载对象（如 `ImageViewTarget`）。
- `request.begin()` 启动加载流程。

### Engine 加载流程（逐行解读）

```java
// Engine.java
public <R> LoadStatus load(...) {
    EngineKey key = keyFactory.buildKey(model, signature, width, height, ...);
    EngineResource<?> active = loadFromActiveResources(key, isMemoryCacheable);
    if (active != null) return active;

    EngineResource<?> cached = loadFromCache(key, isMemoryCacheable);
    if (cached != null) return cached;

    EngineJob<R> engineJob = engineJobFactory.build(...);
    DecodeJob<R> decodeJob = decodeJobFactory.build(...);
    engineJob.start(decodeJob);
    ...
}
```
- `EngineKey` 由 URL、签名、宽、高、变换策略等参数组合生成，确保不同尺寸或变换策略不会命中错误缓存。
- `loadFromActiveResources()` 从弱引用缓存中查找，若命中则直接返回。
- `loadFromCache()` 从 `LruResourceCache` 中查找，命中后调用 `cachedResource.acquire()` 增加引用计数，并从 Memory Cache 中移除，放入 `ActiveResources`。
- 若两级内存缓存均未命中，则启动 `DecodeJob`，从磁盘缓存或网络加载。

### LruCache 淘汰回调（逐行解读）

```java
// LruCache.java
protected void entryRemoved(boolean evicted, K key, V oldValue, V newValue) {
    // Glide 的 LruResourceCache 在此回调中减少引用计数，触发 Bitmap 回收
}
```
- `evicted = true` 表示因缓存超限被移除；`evicted = false` 表示被主动 `remove()` 或 `put()` 覆盖。
- Glide 的 `LruResourceCache` 重写此方法，在 Bitmap 被移除时减少引用计数，若计数为 0 则触发 `BitmapPool` 回收或释放。

## 最佳实践

1. **ListView/RecyclerView 中必须复用 View 并取消旧请求**：Glide 的 `into(imageView)` 会自动处理复用，但自定义 Target 时需手动 `clear()`。
2. **大图加载使用 `override(width, height)` 或 `centerCrop()`**，避免加载原始尺寸 Bitmap 导致 OOM。对于仅用于缩略图的场景，`inSampleSize` 或 `override()` 是必须的。
3. **Gif/WebP 动画使用 Glide 的 `GifDrawable`**，避免自行用 `Movie` 或 `AnimationDrawable` 实现，后者性能差且内存占用高。
4. **内存缓存大小建议为 Heap 的 1/8 到 1/4**，可通过 `GlideBuilder.setMemoryCache()` 自定义。过大的内存缓存会挤压其他组件的内存空间，导致频繁 GC。
5. **使用 `BitmapFactory.Options.inBitmap` 复用 Bitmap 内存**：Android 3.0+ 支持 `inBitmap`，在解码新 Bitmap 时复用旧 Bitmap 的内存块，减少 Native Heap 碎片化。注意：Android 4.4 以下要求新旧 Bitmap 格式、尺寸完全一致。

## 常见坑点

1. **Bitmap 的 `recycle()` 在 Android 3.0+ 通常不需要手动调用**，但频繁创建大量临时 Bitmap 仍会导致 Native Heap 碎片化，最终引发 OOM。
2. **不要在 `RecyclerView.onBindViewHolder` 中直接 `new Bitmap()`**，必须通过图片加载框架异步解码，否则会导致主线程卡顿和内存泄漏。
3. **Glide 的默认 DiskCache 策略是 `AUTOMATIC`**，对远程 URL 缓存原始数据，对本地资源不缓存；若需要强制缓存变换后数据，需设置 `diskCacheStrategy(DiskCacheStrategy.ALL)`。
4. **`BitmapFactory.Options.inBitmap` 复用要求新旧 Bitmap 格式、尺寸完全一致**，否则在 Android 4.4 以下会崩溃。Android 4.4+ 放宽了尺寸限制，但格式仍需一致。
5. **`Glide.with(context)` 传入 `ApplicationContext` 时不会自动取消请求**，如果在 RecyclerView 中误用 `ApplicationContext`，快速滑动时会导致请求堆积和图片错位。

## 知识延伸

- **WebP 与 HEIF 的支持**：Android 4.0+ 支持 WebP（含透明通道需 4.2+），Android 9.0+ 支持 HEIF。Glide 通过 `Downsampler` 自动识别图片格式并选择合适的解码器。WebP 的体积通常比 JPEG 小 25%~35%，是移动网络的首选格式。
- **Glide 的 BitmapPool**：Glide 使用 `LruBitmapPool` 管理可复用的 Bitmap 内存块，减少 GC 和 Native Heap 分配。`BitmapPool` 的大小可通过 `GlideBuilder.setBitmapPool()` 自定义。
- **自定义图片变换（Transformation）**：Glide 支持 `CenterCrop`、`FitCenter`、`CircleCrop` 等内置变换，也支持自定义 `BitmapTransformation`。自定义变换时，务必正确实现 `equals()` / `hashCode()` / `updateDiskCacheKey()`，否则缓存 key 会冲突。
- **Coil 作为 Glide 的 Kotlin 替代**：Coil 是基于 Kotlin 协程和 Android 的 `ImageDecoder` 构建的现代图片加载库，API 更简洁，与 Jetpack Compose 集成更好。但在复杂变换、GIF 支持、缓存灵活性上，Glide 仍然更成熟。
