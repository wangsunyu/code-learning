# Day 21（Week 3 周末项目）作业：多页面天气预报查询 App

## 作业要求

独立完成一个多页面天气预报查询 App。

### 功能需求（必须实现）

1. **城市列表页（Fragment）**
   - 使用 ListView 显示至少 6 个城市的列表。
   - 每个列表项显示城市名和温度。
   - 点击城市跳转到天气详情页。

2. **天气详情页（Activity）**
   - 显示城市名称、温度、天气状况（晴/多云/雨）、风力。
   - 包含返回按钮，点击后返回城市列表。

3. **设置页（Fragment）**
   - 显示应用名称和版本号。
   - 一个"关于"按钮，点击显示 Toast。

4. **底部导航栏**
   - 使用 BottomNavigationView 切换"首页"和"设置"两个 Fragment。

### 技术要求

- [ ] 使用 Fragment + Activity 组合
- [ ] 使用 Intent 在 Fragment 和 Activity 之间传值
- [ ] 使用静态数据模拟天气信息
- [ ] 所有页面都有基本的布局设计

### 数据参考

```java
// 在 Application 或单例中初始化
List<WeatherData> weatherList = Arrays.asList(
    new WeatherData("北京", 22, "晴", "北风3级"),
    new WeatherData("上海", 25, "多云", "东南风2级"),
    new WeatherData("广州", 28, "雨", "南风4级"),
    new WeatherData("深圳", 27, "多云", "东风3级"),
    new WeatherData("杭州", 24, "晴", "北风2级"),
    new WeatherData("成都", 20, "阴", "西风1级")
);
```

### 提交方式

将项目截图 + 关键代码（MainActivity、Fragment、数据模型）发送给我。

---

## 扩展挑战（选做，+10 分）

1. **搜索功能**：在城市列表页添加搜索框，实时过滤城市。
2. **城市收藏**：长按列表项可以收藏/取消收藏，收藏的城市显示星标。
