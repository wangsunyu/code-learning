# Day 37 习题讲解与评分标准

## 评分维度（练习 1：用 Gson 解析用户信息）

| 维度 | 权重 | 说明 |
|------|------|------|
| 模型设计 | 30% | User 类是否正确定义，嵌套对象是否正确 |
| Gson 解析 | 35% | 是否正确使用 Gson.fromJson |
| 数据访问 | 20% | 是否正确访问解析后的字段 |
| 代码规范 | 15% | 命名、格式 |

---

## User.java 参考答案

```java
public class User {
    private int id;
    private String name;
    private String email;
    private Address address;

    public static class Address {
        private String city;
        private String street;

        public String getCity() { return city; }
        public String getStreet() { return street; }
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public Address getAddress() { return address; }
}
```

## 解析代码

```java
String json = "{\"id\":1,\"name\":\"Alice\",\"email\":\"alice@example.com\",\"address\":{\"city\":\"Beijing\",\"street\":\"Main Street\"}}";
Gson gson = new Gson();
User user = gson.fromJson(json, User.class);

System.out.println("Name: " + user.getName());
System.out.println("City: " + user.getAddress().getCity());
```

---

## 常见错误提醒

1. **嵌套类没有定义为 static**：非 static 内部类需要外部类实例，Gson 反序列化会失败。
2. **字段名和 JSON key 不匹配**：没有用 @SerializedName 注解，且字段名大小写不一致。
3. **类型不匹配**：JSON 中是字符串 "25"，但 Java 字段是 int，会解析失败。
4. **解析 List 时没有 TypeToken**：直接传 List.class 会报错，需要用 TypeToken。
5. **JSON 格式错误**：如缺少引号、逗号等，导致解析异常。
