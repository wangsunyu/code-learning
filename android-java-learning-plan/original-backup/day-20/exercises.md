# 第二十天 课后练习

## 1. 源码阅读：Glide 的三级缓存与生命周期绑定

阅读 Glide 4.x 源码，回答以下问题：

- `Engine.loadFromActiveResources()` 中使用了什么引用类型（强/弱/软）存储 EngineResource？为什么使用这种引用？当页面销毁、ImageView 被回收时，Bitmap 的回收路径是怎样的？
- 当 `Engine.loadFromCache()` 命中后，资源是如何从 Memory Cache 移动到 Active Resources 的？简述 `EngineResource.acquire()` 与 `release()` 的引用计数机制，并说明引用计数为 0 时会发生什么。
- `SupportRequestManagerFragment` 是如何注入到 Activity 中的？它在 `onDestroy()` 中调用了 Glide 的哪个方法来完成请求取消？请追踪从 `RequestManager.onDestroy()` 到 `RequestTracker.clearRequests()` 的完整调用链。

## 2. 编码实践：手写 LruCache

不使用 Android 的 `LruCache`，基于 `LinkedHashMap` 手写一个支持 `maxSize` 和 `entryRemoved` 回调的 `SimpleLruCache<K, V>`：

- 线程安全（使用 `synchronized`）。
- 支持 `sizeOf()` 方法，允许子类按自定义单位计算大小（如 Bitmap 的字节数）。
- 提供 `put`、`get`、`remove`、`trimToSize` 方法。
- 编写单元测试：模拟缓存 3 个大小为 1 的条目，插入第 4 个时验证最久未使用的条目被移除。
- 额外要求：实现 `evictAll()` 方法，清空缓存并触发所有条目的 `entryRemoved` 回调。

## 3. 性能计算：Bitmap 内存占用

给定一张 4000×3000 像素的 JPEG 照片，回答：

- 以 `ARGB_8888` 解码后的内存占用是多少 MB？请写出计算过程。
- 若使用 `RGB_565`，内存占用是多少？在什么场景下可以安全使用 `RGB_565`？什么场景下不能使用？
- 如果通过 `BitmapFactory.Options.inSampleSize = 4` 采样后加载，内存占用变为多少？`inSampleSize` 的取值规则是什么？
- 假设 `ImageView` 尺寸仅为 200×150，为什么仍然建议设置 `inSampleSize` 或 `override()`，而不是直接加载原图再 `setImageBitmap`？请从内存、GPU 纹理、滑动性能三个角度分析。

## 4. 设计题：自定义图片加载框架的核心模块

假设你需要为一个低版本 Android 设备（API 19）设计一个极简图片加载框架，要求：

- 支持内存缓存（LruCache）和磁盘缓存（DiskLruCache 或简单文件缓存）。
- 支持 `ImageView` 复用时的请求取消与占位图切换。
- 不支持生命周期自动绑定，但要求提供手动 `pause()` / `resume()` 接口。
- 画出核心类图（或文字描述类关系），并说明：
  - 请求队列如何管理？使用 ThreadPoolExecutor 还是 HandlerThread？
  - 内存缓存的 key 如何设计（需考虑尺寸和变换）？
  - 磁盘缓存中原始数据与变换后数据是否应分开存储？为什么？

## 5. 场景思考题：RecyclerView 图片加载优化

你正在开发一个电商应用的商品列表页，每个 item 包含一张 800×800 的网络图片，列表可能包含数千个商品。用户反馈快速滑动时卡顿，且偶发 OOM。请给出优化方案：

- Glide 应如何配置 `override()` 和 `diskCacheStrategy()`？
- 是否需要开启 `android:largeHeap="true"`？这是否是推荐做法？
- 如果商品图片支持 WebP 格式，对内存和磁盘缓存分别有什么影响？
- 如何在 RecyclerView 快速滑动时暂停图片加载，滑动停止后再恢复？Glide 是否原生支持这一优化？
