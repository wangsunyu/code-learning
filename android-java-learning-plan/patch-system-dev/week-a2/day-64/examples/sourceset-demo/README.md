# sourceset-demo

Day 64 完整代码示例：SourceSet 与资源合并。

## 项目结构

```
sourceset-demo/
├── app/
│   └── src/
│       ├── main/           # 公共代码和资源
│       ├── chery/          # chery Flavor 专属代码和资源
│       ├── exeed/          # exeed Flavor 专属代码和资源
│       └── debug/          # debug BuildType 专属资源
```

## 运行方式

1. 用 Android Studio 打开 `sourceset-demo` 文件夹。
2. 等待 Gradle Sync 完成。
3. 打开 Build Variants 窗口，切换不同 Variant：
   - `cheryDebug`：背景橙色，App 名 "SourceSetDemo-DEBUG"
   - `cheryRelease`：背景橙色，App 名 "SourceSetDemo"
   - `exeedDebug`：背景蓝色，App 名 "SourceSetDemo-DEBUG"
   - `exeedRelease`：背景蓝色，App 名 "SourceSetDemo"
4. 点击运行，观察差异。

## 关键知识点

- 资源合并优先级：`BuildType > Flavor > main`
- Java 代码不能同名同包共存，需要用接口 + 实现类分离
- BuildType 的 SourceSet 需要手动创建目录
