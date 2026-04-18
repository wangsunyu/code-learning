# 第四天课后练习

## 练习 1：环境搭建验证
独立完成以下操作并截图：
1. 安装 Android Studio 和 SDK（API 33/34）。
2. 创建一个新项目（Empty Views Activity，Java 语言）。
3. 修改 `TextView` 的 text 为 "Hello Android"。
4. 在真机或模拟器上运行，展示运行结果。

## 练习 2：项目结构探索
打开一个新创建的 Android 项目，回答：
1. `build.gradle`（Project 级）和 `build.gradle`（Module: app）分别管理什么？
2. `R.java`（或 R.kt）文件在哪里生成？它的作用是什么？
3. `AndroidManifest.xml` 中 `android:theme` 指向的资源文件路径是什么？

## 练习 3：自定义 Application
创建一个自定义 `MyApplication` 类继承 `Application`，在 `onCreate()` 中打印应用包名和进程名。在 `AndroidManifest.xml` 中正确注册。验证启动时日志是否输出。

## 练习 4：Gradle 版本兼容
某项目 `gradle-wrapper.properties` 中 `distributionUrl=https\://services.gradle.org/distributions/gradle-7.4-bin.zip`，而 `build.gradle` 中 `com.android.tools.build:gradle:8.1.0`。判断这是否兼容，并说明你的依据。

## 练习 5：权限声明
你的 App 需要访问网络和一个自定义 ContentProvider。写出需要在 `AndroidManifest.xml` 中声明的最小权限集合，并说明哪些是系统权限（无需动态申请），哪些是危险权限（需要动态申请）。
