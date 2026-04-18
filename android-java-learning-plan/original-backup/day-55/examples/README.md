# 新闻客户端

一款基于 Android Jetpack + RxJava + MVVM 架构的新闻资讯阅读应用，涵盖 Feed 流、详情页、搜索、收藏等完整功能。

## 核心功能

- **首页 Feed 流**：支持分类切换、下拉刷新、上拉加载更多
- **资讯详情**：本地缓存优先、静默网络更新、DeepLink 支持
- **搜索发现**：Debounce 搜索、历史记录 LRU 管理、热门搜索
- **收藏与阅读历史**：离线阅读、乐观更新、后台同步
- **用户中心**：夜间模式、字体大小调节、推送开关

## 技术栈

| 层级     | 技术                          |
|----------|-------------------------------|
| 语言     | Java 17                       |
| 架构     | MVVM + Repository             |
| 异步     | RxJava 3                      |
| 网络     | Retrofit 2 + OkHttp 3         |
| 图片     | Glide 4                       |
| 数据库   | Room 2                        |
| DI       | Hilt                          |
| 分页     | Paging 3                      |
| 导航     | Jetpack Navigation            |

## 模块结构

```
app/                    — 应用壳模块，负责 DI 组装和初始化
core/
  ├── network/          — Retrofit + OkHttp 封装、拦截器、统一错误处理
  ├── db/               — Room 数据库、Entity、Dao、Migration
  ├── ui/               — 共享主题、自定义 View、ImageLoader 接口
  └── navigation/       — 跨模块导航接口（AppNavigator）
feature/
  ├── feed/             — Feed 列表、分类切换、分页加载
  ├── detail/           — 详情页、正文渲染、相关推荐
  ├── search/           — 搜索页、历史记录、建议列表
  └── collection/       — 收藏页、阅读历史
```

## 构建步骤

1. **环境要求**：JDK 17、Android Studio Hedgehog 或更高版本
2. 克隆项目后，在根目录创建 `local.properties`，配置 SDK 路径：
   ```properties
   sdk.dir=/Users/yourname/Library/Android/sdk
   ```
3. **（可选）配置签名**：在 `~/.gradle/gradle.properties` 中设置 release keystore 路径和密码
4. 运行单元测试：
   ```bash
   ./gradlew testDebugUnitTest
   ```
5. 构建 Debug APK：
   ```bash
   ./gradlew assembleDebug
   ```
6. 构建 Release AAB：
   ```bash
   ./gradlew bundleRelease
   ```

## 主要依赖版本

- Gradle: 8.4
- Android Gradle Plugin: 8.2.0
- JDK: 17
- Retrofit: 2.9.0
- Room: 2.6.1
- Paging: 3.2.1
- Glide: 4.16.0

## 截图

（待补充）
- 首页 Feed 列表
- 资讯详情页
- 搜索页
- 收藏页

## 开源协议

[MIT](LICENSE)
