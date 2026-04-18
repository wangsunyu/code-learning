# flavor-demo

Day 63 完整代码示例：ProductFlavor 与 BuildType。

## 项目结构

```
flavor-demo/
├── app/
│   └── src/
│       ├── main/           # 公共代码和资源
│       ├── chery/          # chery Flavor 专属代码和资源
│       └── exeed/          # exeed Flavor 专属代码和资源
```

## 运行方式

1. 用 Android Studio 打开 `flavor-demo` 文件夹。
2. 等待 Gradle Sync 完成。
3. 打开 Build Variants 窗口，切换 `cheryDebug` 或 `exeedDebug`。
4. 点击运行，观察 `BuildConfig.CAR_MODEL` 和 `CarConfig.hasSunroof()` 的值。

## 构建命令

```bash
./gradlew assembleCheryDebug
./gradlew assembleExeedRelease
```

## 关键知识点

- `flavorDimensions` 必须声明，所有 Flavor 都要指定 dimension。
- `buildConfigField` 可以生成编译期常量，供 Java 代码直接使用。
- Flavor 专属代码放在 `src/{flavorName}/java/`，资源放在 `src/{flavorName}/res/`。
