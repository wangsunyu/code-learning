# 第一天课后练习

## 练习 1：类型转换陷阱
以下代码输出什么？为什么？
```java
Integer a = 100, b = 100;
Integer c = 200, d = 200;
System.out.println(a == b);
System.out.println(c == d);
```

## 练习 2：方法重载辨析
给定以下两个方法，调用 `foo(null)` 会编译通过吗？如果通过，调用的是哪个？
```java
void foo(String s) { }
void foo(Integer i) { }
```

## 练习 3：值传递验证
编写一个方法 `swap(int[] arr, int i, int j)` 交换数组中两个元素的位置。再编写一个 `swap(Integer a, Integer b)` 尝试交换两个 Integer 对象的值。解释为什么前者成功而后者失败。

## 练习 4：StringBuilder 性能测试
编写程序对比循环 10 万次时 `String +=` 与 `StringBuilder.append()` 的性能差异，输出耗时比例。

## 练习 5：异常设计
设计一个用户注册方法 `register(String username, String password)`，要求：
- 用户名为空时抛出自定义运行时异常 `InvalidUsernameException`
- 密码长度小于 6 时抛出 `WeakPasswordException`
- 不使用 checked exception
