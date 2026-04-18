# 第三天课后练习

## 练习 1：ArrayList vs LinkedList
编写程序对比 `ArrayList` 和 `LinkedList` 在以下场景的性能：
1. 尾部追加 10 万元素
2. 头部插入 1 万元素
3. 随机访问中间 1 万个元素
输出耗时并解释原因。

## 练习 2：手写 LRU 缓存
使用 `LinkedHashMap` 实现一个容量为 5 的 LRU 缓存，要求 `get` 和 `put` 操作均为 O(1)。

## 练习 3：泛型方法设计
编写一个泛型方法 `swap(List<T> list, int i, int j)` 交换列表中两个元素的位置。再编写一个泛型方法 `copyTo(List<? extends T> src, List<? super T> dst)`，体现 PECS 原则。

## 练习 4：HashMap 陷阱
以下代码有什么问题？运行结果可能是什么？
```java
Map<Person, String> map = new HashMap<>();
Person p = new Person("Alice", 20);
map.put(p, "Engineer");
p.age = 21;
System.out.println(map.get(p));
```

## 练习 5：源码阅读
阅读 `HashMap.java` 源码，回答：
1. `hash(Object key)` 方法中为什么要将高 16 位与低 16 位做异或？
2. 链表长度达到多少时会转换为红黑树？转换的前提条件是什么？
3. `resize()` 扩容时，旧数组中的元素是如何迁移到新数组的？
