# Day 77 课后练习：原子类与 volatile

## 练习 1：必做 — volatile 可见性验证（40 分）

### 需求

编写一个命令行程序，验证 `volatile` 的可见性语义。

1. 创建一个 `VolatileVisibilityDemo` 类，包含：
   - `volatile boolean flag = false`
   - `int counter = 0`
2. 启动一个"写线程"：循环 1000 次，每次 `counter++`，然后设置 `flag = true`。
3. 启动一个"读线程"：在 `while (!flag)` 中自旋等待，当 `flag` 变为 `true` 时，打印 `counter` 的值。
4. 分别测试两种情况：
   - `flag` 不加 `volatile`
   - `flag` 加 `volatile`
5. 观察并记录读线程打印的 `counter` 值是否与写线程的最终值一致。

### 提示

- 不加 `volatile` 时，读线程可能永远卡在 `while (!flag)`，或者读到的 `counter` 不是最新值。
- 需要给读线程设置超时（如 5 秒），防止无限等待。
- 使用 `Thread.join()` 等待写线程结束。

### 验收标准

- [ ] 不加 `volatile` 时，至少有一次读线程无法及时感知 `flag` 变化（可通过日志或超时验证）。
- [ ] 加 `volatile` 后，读线程能立即感知 `flag` 变化，打印的 `counter` 值正确。
- [ ] 代码中有清晰的注释说明 `volatile` 的作用。

---

## 练习 2：必做 — AtomicInteger 实现无锁计数器（60 分）

### 需求

实现一个 `ConcurrentStatsCollector` 类，用于在多个线程中无锁地收集统计信息。

1. 使用 `AtomicInteger` 记录：
   - `totalRequests`：总请求数
   - `successCount`：成功数
   - `failureCount`：失败数
2. 提供 `recordRequest(boolean success)` 方法：
   - 原子地增加 `totalRequests`。
   - 根据 `success` 原子地增加 `successCount` 或 `failureCount`。
3. 提供 `getStats()` 方法：返回一个 `Stats` 对象，包含当前所有计数器的快照。
   - 注意：`getStats()` 读取三个 `AtomicInteger` 不是原子操作，但本练习不要求严格一致性，只需说明这一点。
4. 编写测试代码：启动 10 个线程，每个线程调用 `recordRequest` 10000 次（随机成功/失败），验证最终统计总数正确。
5. 对比测试：将 `AtomicInteger` 替换为普通 `int` + `synchronized`，比较两种方案的执行耗时。

### 提示

- `AtomicInteger` 的 `incrementAndGet()` 和 `addAndGet(int)` 方法可直接使用。
- 耗时对比使用 `System.currentTimeMillis()` 记录开始和结束时间。
- `Stats` 类可设计为不可变对象（所有字段 `final`），符合课程编码规范。

### 验收标准

- [ ] 10 个线程各 10000 次操作后，`totalRequests == successCount + failureCount`。
- [ ] 使用普通 `int` 不加同步时，结果不正确（作为对照）。
- [ ] 使用 `AtomicInteger` 的结果 100% 正确。
- [ ] 输出两种方案的耗时对比，`AtomicInteger` 应明显快于 `synchronized`。
- [ ] `getStats()` 返回的 `Stats` 对象是不可变的。
