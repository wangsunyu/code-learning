# 第二十天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 源码阅读 | 20% | 准确描述弱引用缓存、引用计数转移、`RequestManagerRetriever` 的 Fragment 注入与 `onDestroy` 清理路径。 |
| 手写 LruCache | 20% | 基于 `LinkedHashMap(accessOrder=true)` 实现正确，`trimToSize` 从头部移除，线程安全，单元测试覆盖边界，`evictAll()` 实现完整。 |
| Bitmap 计算 | 20% | 内存计算准确（4000×3000×4 = 45.8MB；RGB_565 为 22.9MB），能解释 `inSampleSize` 的降采样原理与 UI 渲染收益。 |
| 框架设计 | 20% | 类图/描述清晰，key 设计合理（URL+width+height+transform），磁盘缓存分层有依据，手动 pause/resume 设计可行。 |
| 场景思考 | 20% | RecyclerView 优化方案具体可行，能正确评估 `largeHeap` 的利弊，WebP 影响分析到位，滑动暂停策略正确。 |

## 逐题讲解

### 练习 1：源码阅读

**参考答案：**

1. `ActiveResources` 使用 `HashMap<Key, ResourceWeakReference>`，弱引用保证当页面销毁、ImageView 被回收时，Bitmap 可被 GC 回收。回收路径：ImageView 被回收 → `Target` 的弱引用失效 → `EngineResource.release()` 减少引用计数 → 若计数为 0，Bitmap 被重新放回 `MemoryCache` 或回收。
2. `loadFromCache` 命中后调用 `cachedResource.acquire()` 增加引用计数，并从 `MemoryCache` 中移除，放入 `ActiveResources`；显示完成后 `release()` 减少引用计数，若计数为 0 则重新放回 `MemoryCache` 或触发 `BitmapPool` 回收。
3. `RequestManagerRetriever.fragmentGet()` 通过 `FragmentManager.findFragmentByTag(FRAGMENT_TAG)` 查找或创建 `SupportRequestManagerFragment`；`onDestroy()` 中调用 `RequestManager.onDestroy()`，进而调用 `RequestTracker.clearRequests()` 取消所有 pending request。

**核心思路分析：**
Glide 的生命周期绑定是其最精妙的设计之一。通过不可见的 Fragment 监听 Activity/Fragment 生命周期，实现了请求的自动取消和回收，彻底解决了早期图片加载框架的内存泄漏问题。

**常见错误提醒：**
- 误以为 `ActiveResources` 使用强引用，实际上使用的是弱引用。
- 将 `loadFromCache` 命中后的资源移动方向说反（应是从 Memory Cache 移动到 Active Resources）。
- 未追踪到 `RequestTracker.clearRequests()`，遗漏了请求取消的最终执行点。

### 练习 2：编码实践

**参考答案骨架：**

```java
public class SimpleLruCache<K, V> {
    private final LinkedHashMap<K, V> map = new LinkedHashMap<>(0, 0.75f, true);
    private final int maxSize;

    public SimpleLruCache(int maxSize) { this.maxSize = maxSize; }

    public synchronized V get(K key) { return map.get(key); }

    public synchronized V put(K key, V value) {
        V previous = map.put(key, value);
        trimToSize(maxSize);
        return previous;
    }

    public synchronized V remove(K key) {
        V previous = map.remove(key);
        if (previous != null) {
            entryRemoved(false, key, previous, null);
        }
        return previous;
    }

    private void trimToSize(int maxSize) {
        while (true) {
            int size = size();
            if (size <= maxSize || map.isEmpty()) {
                break;
            }
            Map.Entry<K, V> toEvict = map.entrySet().iterator().next();
            map.remove(toEvict.getKey());
            entryRemoved(true, toEvict.getKey(), toEvict.getValue(), null);
        }
    }

    public synchronized void evictAll() {
        for (Map.Entry<K, V> entry : map.entrySet()) {
            entryRemoved(true, entry.getKey(), entry.getValue(), null);
        }
        map.clear();
    }

    protected void entryRemoved(boolean evicted, K key, V oldValue, V newValue) {}
    protected int sizeOf(K key, V value) { return 1; }

    public synchronized int size() {
        int size = 0;
        for (Map.Entry<K, V> entry : map.entrySet()) {
            size += sizeOf(entry.getKey(), entry.getValue());
        }
        return size;
    }
}
```

**核心思路分析：**
`LinkedHashMap` 的 `accessOrder = true` 是其 LRU 特性的核心。`trimToSize()` 必须从头部移除（`map.entrySet().iterator().next()`），因为头部始终是最久未使用的节点。`evictAll()` 需要遍历所有条目触发 `entryRemoved`，否则子类无法完成清理工作。

**常见错误提醒：**
- 未将 `LinkedHashMap` 的 `accessOrder` 设为 `true`，导致 LRU 策略失效。
- `trimToSize()` 中从尾部移除，移除了最近使用的节点。
- `evictAll()` 直接 `map.clear()` 未触发 `entryRemoved`，导致 Bitmap 等资源泄漏。

### 练习 3：性能计算

**参考答案：**

1. ARGB_8888: 4000 × 3000 × 4 = 48,000,000 bytes ≈ 45.8 MiB。
2. RGB_565: 4000 × 3000 × 2 = 24,000,000 bytes ≈ 22.9 MiB。适用于无透明通道的 Banner、照片预览；不能用于需要透明通道的 PNG 图标、带圆角的头像。
3. inSampleSize=4: 宽和高各除以 4，面积缩小 16 倍，内存占用 ≈ 2.86 MiB（ARGB_8888）。`inSampleSize` 必须是 2 的整数次幂，否则会被 `BitmapFactory` 向下取整到最近的 2 的幂。
4. 直接加载原图会导致：
   - **内存**：48MB 的 Bitmap 极易触发 OOM，尤其在列表中同时存在多个 Bitmap 时。
   - **GPU 纹理**：GPU 上传大尺寸纹理耗时且占用显存，200×150 的 ImageView 根本不需要 4000×3000 的纹理。
   - **滑动性能**：RecyclerView 快速滑动时，频繁解码和回收超大 Bitmap 会导致 GC 抖动和掉帧。

**核心思路分析：**
Bitmap 内存计算是 Android 面试和性能优化的高频考点。理解像素格式、降采样原理和 GPU 纹理开销，是避免 OOM 的基础。

**常见错误提醒：**
- 误以为 `Bitmap.getByteCount()` 在 Android 8.0+ 能准确反映 Native 内存，应使用 `getAllocationByteCount()`。
- 混淆 `inSampleSize` 的取值规则：必须是 2 的整数次幂。
- 只从内存角度分析，忽略了 GPU 纹理和滑动性能的影响。

### 练习 4：设计题

**参考答案要点：**

- **核心类**：`ImageLoader`（入口）、`Request`（封装 URL + ImageView + options）、`Engine`（调度加载）、`MemoryCache`（LruCache）、`DiskCache`（文件缓存）、`BitmapDecoder`（采样与变换）。
- **请求队列**：使用 `ThreadPoolExecutor` 管理下载线程，主线程 `Handler` 回调设置 Bitmap。`pause()` 通过暂停线程池执行实现；`resume()` 恢复执行。
- **Key 设计**：`String key = md5(url) + "_" + width + "x" + height + "_" + transformHash`，确保不同尺寸或变换策略不会命中错误缓存。
- **磁盘缓存分层**：原始数据（网络字节流）与变换后数据（采样/裁剪后的 Bitmap）分开存储。原始数据保证网络请求可复用；变换数据避免重复解码与裁剪，适合列表快速滚动。

**核心思路分析：**
自定义图片加载框架的设计考查对图片加载全流程的理解。ThreadPoolExecutor 是下载线程的最佳选择，Handler 是主线程回调的标准方式。Key 设计必须考虑尺寸和变换，否则缓存会失效或冲突。

**常见错误提醒：**
- 使用 `HandlerThread` 管理下载线程，导致并发能力下降。
- Key 设计只包含 URL，忽略了尺寸和变换，导致缓存命中错误图片。
- 磁盘缓存未分层，所有数据混在一起，无法区分原始数据和变换数据。

### 练习 5：场景思考题

**参考答案要点：**

1. Glide 配置：
   ```kotlin
   Glide.with(context)
       .load(url)
       .override(200, 200)
       .centerCrop()
       .diskCacheStrategy(DiskCacheStrategy.ALL)
       .into(imageView)
   ```
   `override()` 限制加载尺寸，`diskCacheStrategy(ALL)` 同时缓存原始数据和变换后数据。
2. `android:largeHeap="true"`：可以临时缓解 OOM，但不是推荐做法。它会挤压系统和其他应用的内存，导致更频繁的 GC 和后台应用被杀死。根本优化方向应是降低 Bitmap 内存占用和及时释放缓存。
3. WebP 影响：
   - **内存**：WebP 解码后的 Bitmap 内存占用与 JPEG 相同（取决于像素格式和尺寸），但网络下载体积更小，加载更快。
   - **磁盘缓存**：原始 WebP 数据体积更小，节省磁盘空间。
4. 滑动暂停：Glide 原生支持通过 `RecyclerView.OnScrollListener` 实现。快速滑动时调用 `Glide.with(context).pauseRequests()`，滑动停止后调用 `resumeRequests()`。这可以显著减少快速滑动时的解码压力和内存波动。

**核心思路分析：**
RecyclerView 图片加载优化是电商、社交类 App 的核心性能优化点。`override()` 和 `diskCacheStrategy()` 是基础配置，`pauseRequests()` 是进阶优化。`largeHeap` 是治标不治本的方案，不应作为常规手段。

**常见错误提醒：**
- 在 RecyclerView 中未取消旧请求，导致快速滑动时图片错位（glitch）。
- 认为 WebP 解码后的内存占用也比 JPEG 小，实际上解码后的 Bitmap 内存取决于像素格式和尺寸，与源格式无关。
- 滥用 `largeHeap`，未从根本上优化图片加载策略。
