# Day 37：JSON 解析 — org.json 与 Gson

## 学习目标

1. 掌握 JSON 数据格式的基本结构。
2. 学会使用 org.json 和 Gson 解析 JSON。
3. 能将 JSON 转换为 Java 对象。

## 前置知识

- Day 36 的内容（OkHttp 基础）。

---

## 1. JSON 基础

JSON（JavaScript Object Notation）是一种轻量级数据交换格式。

### 基本结构

```json
// 对象
{
  "name": "Alice",
  "age": 25,
  "isStudent": false
}

// 数组
[
  {"name": "Alice", "age": 25},
  {"name": "Bob", "age": 30}
]

// 嵌套
{
  "user": {
    "name": "Alice",
    "address": {
      "city": "Beijing",
      "zip": "100000"
    }
  },
  "hobbies": ["reading", "coding"]
}
```

---

## 2. org.json 解析

Android 内置的 JSON 解析库，无需额外依赖。

### 2.1 解析对象

```java
String json = "{\"name\":\"Alice\",\"age\":25}";
JSONObject jsonObject = new JSONObject(json);

String name = jsonObject.getString("name");
int age = jsonObject.getInt("age");
```

### 2.2 解析数组

```java
String json = "[{\"name\":\"Alice\"},{\"name\":\"Bob\"}]";
JSONArray jsonArray = new JSONArray(json);

for (int i = 0; i < jsonArray.length(); i++) {
    JSONObject obj = jsonArray.getJSONObject(i);
    String name = obj.getString("name");
}
```

### 2.3 嵌套解析

```java
JSONObject jsonObject = new JSONObject(json);
JSONObject user = jsonObject.getJSONObject("user");
String name = user.getString("name");

JSONArray hobbies = jsonObject.getJSONArray("hobbies");
for (int i = 0; i < hobbies.length(); i++) {
    String hobby = hobbies.getString(i);
}
```

### optXXX vs getXXX

| 方法 | 行为 |
|------|------|
| `getString("key")` | key 不存在时抛出 JSONException |
| `optString("key", "default")` | key 不存在时返回默认值 |

**建议**：不确定字段是否存在时，使用 optXXX。

---

## 3. Gson 解析

Google 提供的 JSON 库，通过反射自动映射到 Java 对象。

### 3.1 添加依赖

```gradle
dependencies {
    implementation 'com.google.code.gson:gson:2.10.1'
}
```

### 3.2 基本用法

```java
Gson gson = new Gson();

// JSON -> 对象
String json = "{\"name\":\"Alice\",\"age\":25}";
Person person = gson.fromJson(json, Person.class);

// 对象 -> JSON
String jsonOutput = gson.toJson(person);
```

### 3.3 解析数组

```java
String jsonArray = "[{\"name\":\"Alice\"},{\"name\":\"Bob\"}]";
Type listType = new TypeToken<List<Person>>(){}.getType();
List<Person> people = gson.fromJson(jsonArray, listType);
```

### 3.4 字段别名

```java
public class Person {
    @SerializedName("user_name")  // JSON 中的字段名
    private String name;

    private int age;
}
```

---

## 4. 完整示例：解析天气 API 返回的 JSON

文件路径：`examples/JsonParserDemo/`（完整 Android 项目）

```java
public class WeatherResponse {
    @SerializedName("main")
    private Main main;

    @SerializedName("name")
    private String cityName;

    public static class Main {
        @SerializedName("temp")
        private double temperature;

        @SerializedName("humidity")
        private int humidity;

        public double getTemperature() { return temperature; }
        public int getHumidity() { return humidity; }
    }

    public Main getMain() { return main; }
    public String getCityName() { return cityName; }
}
```

```java
// 解析
Gson gson = new Gson();
WeatherResponse weather = gson.fromJson(jsonString, WeatherResponse.class);
String city = weather.getCityName();
double temp = weather.getMain().getTemperature();
```

---

## 5. org.json vs Gson

| 特性 | org.json | Gson |
|------|----------|------|
| 内置 | 是 | 否（需添加依赖） |
| 使用方式 | 手动解析字段 | 自动映射到对象 |
| 代码量 | 多 | 少 |
| 性能 | 稍快 | 有反射开销 |
| 灵活性 | 高 | 中等 |

**建议**：
- 简单 JSON / 只取少量字段 → org.json
- 复杂对象 / 频繁解析 → Gson

---

## 6. 常见坑点

1. **JSON 字段名和 Java 字段名不匹配**：Gson 默认按字段名映射，不匹配时用 `@SerializedName`。
2. **类型不匹配**：如 JSON 中 `"age":"25"`（字符串），但 Java 中是 `int age`，会解析失败。
3. **org.json 的 getString 抛出异常**：字段不存在时崩溃，应使用 optString。
4. **Gson 解析 List 时没有指定 TypeToken**：会解析为 LinkedTreeMap 而不是目标类型。
5. **JSON 中有 null**：Gson 会将对应字段设为 null，使用时需判空。

---

## 7. 今日作业

见 `exercises.md`。
