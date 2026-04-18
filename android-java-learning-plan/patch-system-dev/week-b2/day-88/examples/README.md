# day-88 示例：配置驱动的 Filter + Handler 工厂

## 文件结构

```
examples/
├── ConfigDrivenApp.java          # 主程序入口
├── config/
│   ├── filters.properties        # Filter 配置
│   └── handlers.properties       # Handler 配置
├── filter/
│   ├── RecognizeFilter.java      # Filter 接口
│   ├── NavigationFilter.java     # 导航 Filter
│   └── MusicFilter.java          # 音乐 Filter
├── handler/
│   ├── ResultHandler.java        # Handler 抽象类（模板方法）
│   ├── NavigationResultHandler.java  # 导航 Handler
│   └── MusicResultHandler.java   # 音乐 Handler
└── factory/
    ├── FilterFactory.java        # Filter 工厂
    └── HandlerFactory.java       # Handler 工厂
```

## 编译与运行

```bash
cd examples
javac -d . ConfigDrivenApp.java factory/*.java filter/*.java handler/*.java
java -cp .:config ConfigDrivenApp
```

> **注意**：`-cp .:config` 是必须的，因为 `config/` 目录下的 `.properties` 文件需要通过 ClassLoader 加载到 classpath 中。Windows 用户请使用 `-cp .;config`。

## 预期输出

```
[FilterFactory] 注册 Filter: navigation -> filter.NavigationFilter
[FilterFactory] 注册 Filter: music -> filter.MusicFilter
[HandlerFactory] 注册 Handler: navigation -> handler.NavigationResultHandler
[HandlerFactory] 注册 Handler: music -> handler.MusicResultHandler

=== 处理 domain: navigation ===
Filter 匹配结果: true
[NavHandler] 初始化导航服务
[NavHandler] 执行导航业务逻辑
[NavHandler] 导航处理完成

=== 处理 domain: music ===
Filter 匹配结果: true
[MusicHandler] 初始化音乐服务
[MusicHandler] 执行音乐业务逻辑
[MusicHandler] 音乐处理完成

=== 配置驱动优势 ===
如需新增业务，只需:
  1) 编写新的 Filter + Handler 类
  2) 在 .properties 文件中添加两行配置
  3) 重新编译
不需要修改 FilterFactory.java 或 HandlerFactory.java 的任何代码！
```
