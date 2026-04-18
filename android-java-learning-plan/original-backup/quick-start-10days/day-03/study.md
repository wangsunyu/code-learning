# 第三天：Java 集合框架与泛型基础

## 学习目标
1. 掌握 Java 集合框架的核心接口与实现类，理解其底层数据结构和时间复杂度。
2. 理解泛型的类型擦除机制，能够正确使用泛型类和泛型方法。
3. 能够在 Android 开发中选择合适的集合类，避免常见的性能和类型安全问题。

## 核心概念

### 1. 集合框架概览
Java 集合分为 `Collection`（单列）和 `Map`（双列）两大分支：

**List（有序、可重复）**
- `ArrayList`：底层 `Object[]`，随机访问 O(1)，插入/删除 O(n)。扩容机制：默认容量 10，扩容 1.5 倍（`oldCapacity + (oldCapacity >> 1)`）。
- `LinkedList`：双向链表，随机访问 O(n)，头尾插入 O(1)。实现了 `Deque`，可作栈/队列使用。

**Set（无序/有序、不可重复）**
- `HashSet`：底层 `HashMap`，去重依赖 `hashCode()` + `equals()`，插入/查找 O(1)。
- `LinkedHashSet`：维护插入顺序，底层 `LinkedHashMap`。
- `TreeSet`：底层红黑树，元素需实现 `Comparable` 或传入 `Comparator`，插入/查找 O(log n)。

**Map（键值对）**
- `HashMap`：数组+链表/红黑树，负载因子 0.75，冲突过多（长度≥8）时链表转红黑树。
- `LinkedHashMap`：维护插入顺序或访问顺序（LRU 缓存基础）。
- `TreeMap`：红黑树实现，按键排序。

### 2. 泛型与类型擦除
Java 泛型在编译期进行类型检查，编译后擦除为原始类型（`Object` 或边界类型）。这意味着：
- 运行时无法获取 `List<String>` 的泛型参数类型（`new ArrayList<String>().getClass() == new ArrayList<Integer>().getClass()` 为 `true`）。
- 泛型数组不能创建：`new T[10]` 编译失败。
- 通配符：`? extends T`（上界，只读）、`? super T`（下界，只写），这是 PECS 原则（Producer-Extends, Consumer-Super）。

### 3. 工具类
- `Collections`：`sort()`、`binarySearch()`、`unmodifiableList()`、`synchronizedList()`。
- `Arrays`：`asList()`（固定大小）、`sort()`（双轴快速排序）、`copyOf()`。
- `Objects`：`requireNonNull()`、`equals()`、`hashCode()`。

## 源码分析重点
1. `HashMap.java`：`put()` 方法中的哈希计算（`(h = key.hashCode()) ^ (h >>> 16)`）、扩容迁移（`resize()`）、链表转红黑树逻辑。
2. `ArrayList.java`：`grow()` 的扩容策略，以及 `System.arraycopy()` 的应用。

## 最佳实践
1. 默认优先使用 `ArrayList`；仅在频繁头插/删除时使用 `LinkedList`。
2. 预估集合大小时指定初始容量，减少扩容开销（如 `new ArrayList<>(1000)`）。
3. 作为方法返回的集合，优先返回不可变视图（`Collections.unmodifiableList()`）或复制副本，防止外部篡改。
4. 不要在多线程环境下直接使用 `HashMap`/`ArrayList`，使用 `ConcurrentHashMap` 或 `CopyOnWriteArrayList`。
5. 自定义类放入 `HashSet`/`HashMap` 前，务必重写 `equals()` 和 `hashCode()`。

## 常见坑点
1. `Arrays.asList()` 返回的列表不支持增删操作，调用 `add()` 会抛 `UnsupportedOperationException`。
2. `for-each` 循环中直接修改集合结构（`add`/`remove`）会触发 `ConcurrentModificationException`。
3. `HashMap` 的 `key` 使用可变对象，修改 key 后导致 `hashCode` 变化，再也找不到该 entry。
4. 泛型擦除导致 `instanceof List<String>` 无法编译，只能用 `instanceof List<?>`。
5. `Collections.emptyList()` 返回不可变空列表，试图修改会抛异常。
