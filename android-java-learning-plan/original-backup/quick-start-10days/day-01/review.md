# 第一天作业批改标准

## 评分维度
| 维度 | 权重 |
|------|------|
| 概念理解 | 40% |
| 代码正确性 | 40% |
| 异常设计 | 20% |

## 逐题讲解

### 练习 1
`a == b` 输出 `true`，`c == d` 输出 `false`。Java 对 -128~127 的 `Integer` 做了缓存，`a` 和 `b` 指向同一对象；200 超出缓存范围，每次 `new Integer(200)`，地址不同。

### 练习 2
`foo(null)` **编译失败**。`null` 同时兼容 `String` 和 `Integer`，编译器无法确定最精确匹配，报 "reference to foo is ambiguous"。

### 练习 3
- `swap(int[] arr, ...)` 成功：数组是引用类型，传递的是引用副本，但通过该引用可以修改数组内部元素。
- `swap(Integer a, Integer b)` 失败：`Integer` 是不可变类，方法内交换的是局部引用副本，外部引用不变。

### 练习 4
`String +=` 在循环中会创建大量中间 `String` 对象，时间复杂度 O(n²)。`StringBuilder` 内部扩容，均摊 O(n)。典型结果：StringBuilder 快 100~1000 倍。

### 练习 5
```java
public class InvalidUsernameException extends RuntimeException {
    public InvalidUsernameException() { super("用户名不能为空"); }
}

public void register(String username, String password) {
    if (username == null || username.isEmpty()) {
        throw new InvalidUsernameException();
    }
    if (password == null || password.length() < 6) {
        throw new WeakPasswordException();
    }
    // ...
}
```
