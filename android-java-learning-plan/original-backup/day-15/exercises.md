# 第十五天 课后练习

## 练习 1：SP commit/apply 性能对比测试
编写一个测试程序，向 SharedPreferences 中写入 1000 个键值对（每个 value 为 1KB 字符串），分别使用 `commit()` 和 `apply()` 测量耗时。要求：
- 在 UI 线程测试 `commit()` 的 ANR 风险。
- 在 `Activity.onStop` 前快速调用 `apply()` 100 次，观察 `QueuedWork.waitToFinish()` 导致的卡顿。

## 练习 2：MMKV 迁移方案设计
你维护的 App 目前使用 SharedPreferences 存储用户配置（约 200 个 key），文件大小约 300KB。用户反馈设置页打开延迟明显。请设计一份迁移到 MMKV 的方案，包含：
1. 迁移时机和兼容性策略。
2. 数据校验机制（确保迁移后数据不丢）。
3. 回滚方案（若 MMKV 初始化失败）。

## 练习 3：DataStore 实战
使用 Preferences DataStore 实现一个主题设置存储器，支持：
- 暗黑模式开关（Boolean）
- 主题色枚举（Int）
- 字体大小（Float）

要求使用 `edit { }` 写入，并通过 `Flow` 在 `Activity` 中收集变更，动态应用主题。

## 练习 4：源码阅读 — SharedPreferencesImpl
打开 `android/app/SharedPreferencesImpl.java`，回答：
1. `mLoaded` 字段的作用是什么？`awaitLoadedLocked()` 在什么情况下会阻塞调用线程？
2. `commit()` 和 `apply()` 最终都调用了 `writeToFile()`，它们的调用线程有何不同？
3. `QueuedWork` 的 `sPendingWorkFinishers` 队列在 `Activity.onStop` 时如何被消耗？

## 练习 5：源码阅读 — MMKV
阅读 MMKV 源码（GitHub 腾讯/MMKV），回答：
1. `ensureMemorySize()` 在什么情况下会触发 `munmap` + `mmap` 重新映射？
2. MMKV 的追加写模式下，同一个 key 被修改多次后，文件内会存在多条记录。`getString()` 时如何确保读取到最新值？
3. `MMKV.mmkvWithID()` 的 `mode` 参数中 `MMKV.MULTI_PROCESS_MODE` 是如何通过文件锁实现进程同步的？

## 练习 6：场景设计题
你的 App 需要存储以下数据，请为每种数据选择最合适的存储方案（SP/MMKV/DataStore/Room），并说明理由：
1. 用户登录后的 JWT Token（需加密，高频读取）
2. 应用的全局开关配置（约 50 个 Boolean/Int）
3. 用户的购物车数据（结构化，可能上百条）
4. 图片编辑器的撤销历史（临时数据，快速读写）

## 练习 7：DataStore 迁移陷阱排查
某团队迁移到 DataStore 后，发现旧用户首次启动时偶发卡顿。排查发现他们在 `Application.onCreate()` 中同步等待 DataStore 读取完成。请指出问题根源并给出修复代码。

## 练习 8：进程安全方案对比
设计一个需要在双进程中共享的计数器（Process A 和 Process B 都会递增）。对比使用 `ContentProvider` + SQLite、`MMKV MULTI_PROCESS_MODE`、Binder Service 三种方案的性能和可靠性。
