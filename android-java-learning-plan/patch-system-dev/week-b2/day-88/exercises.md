# day-88 作业：Filter 工厂 + 模板方法

## 必做题

### 1. 在项目中定位 Filter/Handler 工厂和配置文件（定位题）

在 `aiuiassistant2.0` 项目中找到以下文件，记录完整路径：

1. `RecognizeFilterFactory` 类（或 Filter 工厂类）。
2. `ResultHandlerFactory` 类（或 Handler 工厂类）。
3. Filter 的配置文件（`.properties`）。
4. Handler 的配置文件（`.properties`）。
5. 任意一个 Filter 实现类。
6. 任意一个 Handler 实现类。

对每个文件，回答：
- 工厂类中用什么数据结构缓存实例？（`Map` / `List` / 数组？）
- 配置文件中目前注册了多少个业务 domain？
- Filter 的 `filter()` 方法通常判断什么条件？

**验收标准**：
- [ ] 6 个文件全部找到，路径正确。
- [ ] 回答 3 个问题，每个不少于 20 字。

---

### 2. 新增一个"电话业务"的 Filter + Handler（实践题）

在 day-88 的示例代码基础上，新增电话拨打业务：

1. 新建 `filter/PhoneFilter.java`：
   - 当 `domain` 等于 `"phone"` 时返回 `true`。
2. 新建 `handler/PhoneResultHandler.java`：
   - 继承 `ResultHandler`。
   - `onInit`：打印 `"[PhoneHandler] 初始化电话服务"`。
   - `onFilterResult`：确认 `domain` 等于 `"phone"`。
   - `onHandleFilterResultLegal`：打印 `"[PhoneHandler] 拨打电话给 XXX"`（XXX 从参数中读取）。
   - `onFinally`：打印 `"[PhoneHandler] 电话处理完成"`。
3. 修改 `config/filters.properties` 和 `config/handlers.properties`，注册电话业务。
4. 在 `ConfigDrivenApp.java` 中新增场景，测试 `processDomain("phone")`。

**验收标准**：
- [ ] 运行新增场景，输出包含 `"[PhoneHandler] 初始化电话服务"` 和 `"[PhoneHandler] 拨打电话给"`。
- [ ] 不修改 `FilterFactory.java` 和 `HandlerFactory.java` 的任何代码。
- [ ] 配置文件语法正确，key 与类名映射无误。

---

### 3. 分析"配置驱动"的优缺点（分析题）

结合 aiuiassistant2.0 的实际代码，回答以下问题：

1. 配置驱动（反射工厂 + `.properties`）相比"硬编码工厂"（`switch-case` 创建对象）有什么优势？列举至少 2 点。
2. 配置驱动有什么缺点或风险？列举至少 2 点。
3. 如果项目需要支持"运行时动态加载新业务"（不重新编译 APK），当前的设计能否满足？如果不能，你会如何改进？

**验收标准**：
- [ ] 每个问题回答不少于 50 字。
- [ ] 第 3 题需要给出具体的改进方案（代码伪代码或文字描述均可）。

---

## 选做题

### 4. 在 aiuiassistant2.0 项目中新增一个 Mock 业务（项目实践）

在真实项目中验证配置驱动的扩展性：

1. 在 `speechbusiness` 模块中新建一个 Mock Filter 类（如 `DemoFilter`）。
2. 在 `speechbusiness` 模块中新建一个 Mock Handler 类（如 `DemoHandler`）。
3. 在 `assets/subsystem/` 下的配置文件中添加两行注册。
4. 在 `DemoHandler` 的 `onHandleFilterResultLegal` 中添加一行日志：
   ```java
   Log.d("DemoHandler", "Mock 业务执行成功");
   ```
5. 编译项目并运行，触发一次语音交互使 `domain` 匹配到 `DemoFilter`。
6. 在 Logcat 中搜索 `"DemoHandler"`，验证日志输出。

**验收标准**：
- [ ] Logcat 中明确显示 `"DemoHandler"` 标签的日志。
- [ ] 没有修改任何工厂类的 Java 代码。
- [ ] 截图或文字记录验证结果。
