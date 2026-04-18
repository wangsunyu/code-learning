# day-88 作业答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| 源码定位准确性 | 20% | 6 个文件路径正确，3 个问题回答准确 |
| PhoneFilter + Handler 实现 | 35% | 新增 Filter/Handler 结构正确，模板方法未被破坏，输出符合预期 |
| 配置驱动分析深度 | 25% | 3 个问题回答有深度，第 3 题改进方案可行 |
| 代码规范 | 10% | 命名规范，有适当注释，无编译错误 |
| 项目 Mock 业务验证（选做） | 10% | Logcat 验证成功，未修改工厂代码 |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 参考答案：练习 1（源码定位）

### 典型路径参考

| # | 类/文件 | 典型路径 |
|---|---------|---------|
| 1 | `RecognizeFilterFactory` | `speechbusiness/src/main/java/.../factory/RecognizeFilterFactory.java` |
| 2 | `ResultHandlerFactory` | `speechbusiness/src/main/java/.../factory/ResultHandlerFactory.java` |
| 3 | Filter 配置文件 | `speechbusiness/src/main/assets/subsystem/recognize_filters.properties` |
| 4 | Handler 配置文件 | `speechbusiness/src/main/assets/subsystem/result_handlers.properties` |
| 5 | `NavigationFilter` | `speechbusiness/src/main/java/.../filter/NavigationFilter.java` |
| 6 | `NavigationResultHandler` | `speechbusiness/src/main/java/.../handle/NavigationResultHandler.java` |

### 问题回答

1. **工厂类用什么数据结构缓存实例？**
   - 通常使用 `Map<String, RecognizeFilter>` 和 `Map<String, ResultHandler>`。key 是 domain 名称，value 是反射创建的实例。

2. **配置文件中注册了多少个业务 domain？**
   - 视项目版本而定，通常在 15~30 个之间。常见 domain 包括：navigation、music、weather、phone、aircontrol、radio、news、setting 等。

3. **Filter 的 `filter()` 方法通常判断什么条件？**
   - 通常判断 `HandleBlackboard.getString("domain")` 是否等于本 Filter 负责的 domain。部分 Filter 还会做二次过滤，如检查 slots 中是否包含必需的参数。

---

## 参考答案：练习 2（PhoneFilter + Handler）

### `filter/PhoneFilter.java`

```java
package filter;

public class PhoneFilter implements RecognizeFilter {
    @Override
    public boolean filter(String domain) {
        return "phone".equals(domain);
    }
}
```

### `handler/PhoneResultHandler.java`

```java
package handler;

public class PhoneResultHandler extends ResultHandler {

    @Override
    protected void onInit() {
        System.out.println("[PhoneHandler] 初始化电话服务");
    }

    @Override
    protected boolean onFilterResult(String domain) {
        return "phone".equals(domain);
    }

    @Override
    protected void onHandleFilterResultLegal(String domain) {
        String contact = "张三";  // 简化版，实际从 Blackboard 读取
        System.out.println("[PhoneHandler] 拨打电话给 " + contact);
    }

    @Override
    protected void onFinally() {
        System.out.println("[PhoneHandler] 电话处理完成");
    }
}
```

### 配置文件修改

```properties
# config/filters.properties
phone=filter.PhoneFilter

# config/handlers.properties
phone=handler.PhoneResultHandler
```

### 主程序新增场景

```java
processDomain("phone");
```

---

## 参考答案：练习 3（配置驱动优缺点分析）

### 优势

1. **开闭原则**：新增业务不需要修改工厂类的源码，符合"对扩展开放，对修改关闭"的设计原则。降低引入回归 bug 的风险。
2. **业务解耦**：工厂类不依赖具体的 Filter/Handler 实现类，只依赖接口/抽象类。具体实现类可以在不同模块甚至不同 APK 中。
3. **非技术人员可配置**：产品经理或测试人员可以通过修改配置文件调整业务映射，不需要改代码。

### 缺点与风险

1. **运行期错误**：配置文件中的类名拼写错误、类不存在、没有无参构造等问题，要到运行期才能发现。编译期无法检查。
2. **性能开销**：反射创建对象比直接 `new` 慢。虽然工厂通常只初始化一次，但如果配置文件中类很多，启动时间会受影响。
3. **类型不安全**：反射创建的实例需要强制类型转换，如果配置文件中的类没有实现正确接口，会抛出 `ClassCastException`。
4. **ProGuard 混淆**：Android 混淆后类名会改变，反射使用的类名必须配置 `-keep` 规则保留。

### 运行时动态加载改进方案

当前设计不支持运行时动态加载，因为配置文件打包在 APK 的 assets 中，无法修改。

**改进方案**：

1. **从网络下载配置**：启动时从服务器下载最新的 `.properties` 文件，保存到本地存储。
2. **Dex 动态加载**：将新业务编译成独立的 `.dex` 或 `.apk` 文件，通过 `DexClassLoader` 动态加载。

```java
// 伪代码：动态加载方案
public class DynamicFilterFactory {
    public static void loadDynamicFilters() {
        // 1. 从服务器下载配置
        String configJson = HttpClient.download("https://server/filters.json");

        // 2. 解析配置
        List<FilterConfig> configs = parseConfig(configJson);

        // 3. 下载 dex 文件
        for (FilterConfig config : configs) {
            File dexFile = HttpClient.downloadFile(config.dexUrl);

            // 4. 用 DexClassLoader 加载
            DexClassLoader loader = new DexClassLoader(
                dexFile.getAbsolutePath(),
                optimizedDir.getAbsolutePath(),
                null,
                context.getClassLoader()
            );

            Class<?> clazz = loader.loadClass(config.className);
            RecognizeFilter filter = (RecognizeFilter) clazz.newInstance();
            cache.put(config.domain, filter);
        }
    }
}
```

---

## 常见错误提醒

1. **PhoneFilter 的 domain 判断写成了 `"Phone"`（大小写错误）**
   - NLP 返回的 domain 通常是小写 `"phone"`。

2. **配置文件中 key 与类名映射错误**
   - 如 `phone=filter.PhoneFilter` 写成了 `phone=filter.PhoneHandler`（把 Handler 写到了 Filter 配置中）。

3. **修改了 FilterFactory.java 的代码**
   - 配置驱动的核心优势是"不改工厂代码"。如果练习中修改了工厂类，就违背了这个设计原则。

4. **PhoneResultHandler 没有继承 ResultHandler**
   - 如果 `PhoneResultHandler` 没有 `extends ResultHandler`，`HandlerFactory` 的 `isAssignableFrom` 检查会失败。

5. **项目 Mock 业务验证时，配置文件放错了目录**
   - assets 文件必须放在 `src/main/assets/` 下，而不是 `res/` 下。运行时通过 `context.getAssets().open()` 读取。
