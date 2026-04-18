# Day 21（周末项目）：多页面天气预报查询 App

## 学习目标

1. 综合运用 Week 3 所学的 Android 基础知识。
2. 实现 Activity 跳转、Fragment 切换、Intent 传值。
3. 完成一个可独立运行的多页面 Android 应用。

## 前置知识

- Day 15 ~ Day 20 的全部内容。

---

## 项目需求

实现一个**多页面天气预报查询 App**，支持以下功能：

1. **城市列表页**：显示多个城市名称，点击某个城市进入天气详情。
2. **天气详情页**：显示选中城市的天气信息（温度、天气状况、风力）。
3. **城市搜索**：在列表页添加搜索功能，过滤城市。
4. **使用 Fragment 实现底部导航**：首页（城市列表）和 设置页。

### 数据

使用静态数据（模拟天气数据），不需要网络请求。

```java
// 模拟数据结构
class WeatherData {
    String city;
    int temperature;
    String condition;  // 晴、多云、雨
    String wind;
}
```

---

## 页面设计

### 城市列表 Fragment

- 使用 `ListView` 或 `RecyclerView`（先用 ListView）显示城市列表。
- 每个列表项显示城市名和当前温度。
- 点击列表项跳转到天气详情 Activity。

### 天气详情 Activity

- 显示城市名称、温度、天气状况、风力。
- 包含一个"返回"按钮。

### 设置 Fragment

- 显示应用信息（版本号、开发者）。
- 一个"清除缓存"按钮（显示 Toast 即可）。

---

## 完整参考实现

参考实现位于 `examples/weekly-demo/` 目录下。

---

## 类设计参考

```
MainActivity          → 包含 BottomNavigationView，切换 Fragment
CityListFragment      → 城市列表，点击跳转到 WeatherDetailActivity
WeatherDetailActivity → 显示天气详情
SettingsFragment      → 设置页
WeatherData           → 数据模型
```

---

## 常见坑点

1. **ListView 的 Item 点击事件**：需要设置 `setOnItemClickListener`。
2. **Intent 传对象**：自定义对象需要实现 `Serializable` 或 `Parcelable`。
3. **Fragment 中的 `findViewById`**：需要在 `onViewCreated` 中通过 `view.findViewById`。
4. **静态数据初始化**：建议在 `Application` 或单例中初始化，避免重复创建。
5. **返回按钮没有 finish Activity**：应该用 `finish()` 而不是 `startActivity`。

---

## 今日作业

见 `exercises.md`。
