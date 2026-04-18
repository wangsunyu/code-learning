# 第四天作业批改标准

## 评分维度
| 维度 | 权重 |
|------|------|
| 环境搭建 | 30% |
| 项目结构理解 | 30% |
| 配置实践 | 25% |
| 权限认知 | 15% |

## 逐题讲解

### 练习 1
只要能成功运行并展示 "Hello Android" 即可。鼓励使用真机，若只有模拟器也接受。

### 练习 2
1. Project 级 `build.gradle`：管理插件仓库、全局依赖版本（如 `com.android.application` 插件版本）；Module 级 `build.gradle`：管理该模块的 SDK 版本、依赖库、构建变体。
2. `R.java` 生成在 `app/build/generated/source/kapt/debug/...`（或 `kapt` 目录下），是资源 ID 的索引类，方便代码中引用资源。
3. `android:theme` 通常指向 `@style/Theme.YourAppName`，定义在 `res/values/themes.xml`。

### 练习 3
```java
public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Log.d("MyApplication", "package=" + getPackageName() + ", process=" + android.os.Process.myPid());
    }
}
```
Manifest 中注册：`<application android:name=".MyApplication" ... />`

### 练习 4
**不兼容**。AGP 8.1.0 要求 Gradle 8.0+。AGP 与 Gradle 版本有严格的兼容矩阵，版本不匹配会导致构建失败或诡异错误。

### 练习 5
```xml
<uses-permission android:name="android.permission.INTERNET" />
```
- `INTERNET` 是普通权限，安装时自动授予，无需动态申请。
- ContentProvider 的访问通常通过 `android:exported` 和 `android:permission` 控制，不需要额外的 `uses-permission`（除非访问其他应用的 Provider）。
