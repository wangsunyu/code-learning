# day-60 示例运行说明

## 示例列表

1. **direct-test** — `in`/`out`/`inout` 定向标签对比实验
2. **parcelable-demo** — 完整的自定义 Parcelable 项目，包含 `RecognizeResult` 和 `IResultService`

## 如何导入

### direct-test

1. 创建 `IDirectTest.aidl`，包含 `testIn`/`testOut`/`testInOut` 三个方法，参数为 `Bundle`。
2. 实现 `DirectTestService` 和测试 Activity。
3. Rebuild 并运行，观察三种标签的行为差异。

### parcelable-demo

1. 创建 `RecognizeResult.java`，实现 `Parcelable`。
2. 创建同名 `RecognizeResult.aidl` 声明文件。
3. 创建 `IResultService.aidl`，使用 `RecognizeResult`。
4. 实现 `ResultService` 和 `MainActivity`。
5. 确保 Service 配置 `android:process=":remote"`。

## 如何运行

1. 运行 `parcelable-demo`。
2. 点击"绑定" → "识别"，观察 `RecognizeResult` 正确显示。
3. 点击"历史记录"，观察 `List<RecognizeResult>` 正确传递。
4. 修改 `writeToParcel` 和构造方法的读写顺序，观察 `BadParcelableException`。

## 关键验证点

- `Parcelable` 读写顺序必须严格一致。
- 自定义 Parcelable 必须有同名 `.aidl` 声明文件。
- `List<Parcelable>` 使用 `writeTypedList()` / `createTypedArrayList()` 配对。
