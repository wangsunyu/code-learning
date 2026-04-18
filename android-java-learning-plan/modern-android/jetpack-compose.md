# Jetpack Compose 入门

> 声明式 UI 框架，Google 官方推荐的现代 Android UI 开发方式。

---

## 前置知识

- 完成 Week 8 全部内容（或至少完成 Week 7 的 MVVM + LiveData + ViewModel）。
- 理解 Activity 生命周期、ViewModel 的作用。
- 建议有 Kotlin 基础（Compose 完全基于 Kotlin）。

---

## 1. 什么是 Jetpack Compose

Jetpack Compose 是 Android 的**声明式 UI 工具包**。你描述 UI 应该长什么样，框架负责在数据变化时自动更新界面。

### 1.1 与 XML 的对比

| | XML + ViewBinding | Jetpack Compose |
|---|---|---|
| 开发方式 | 命令式（手动 findViewById / ViewBinding） | 声明式（描述 UI 结构） |
| 代码位置 | XML 布局 + Java/Kotlin 代码 | 纯 Kotlin 代码 |
| 状态更新 | 手动设置 `textView.setText(...)` | 状态变化自动重组 UI |
| 代码量 | 需要维护两份文件（XML + 代码） | 一份 Kotlin 文件 |
| 学习曲线 | 平缓，但样板代码多 | 初期陡峭，熟练后效率高 |

### 1.2 声明式 vs 命令式

**命令式（传统 Android）：**
```kotlin
// 先拿到视图引用
textView.text = "Hello"
// 数据变化后手动更新
textView.text = newName
// 列表变化后手动 notifyDataSetChanged()
adapter.notifyDataSetChanged()
```

**声明式（Compose）：**
```kotlin
// 描述 UI 应该长什么样
@Composable
fun Greeting(name: String) {
    Text(text = "Hello, $name")
}
// name 变化时，Compose 自动更新 Text
```

---

## 2. 第一个 Composable 函数

Compose 用 `@Composable` 注解标记 UI 构建函数：

```kotlin
package com.example.composeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Greeting("Android")
            }
        }
    }
}

@Composable
fun Greeting(name: String) {
    Text(text = "Hello, $name!")
}
```

### 关键变化

- **没有 XML 布局文件**：UI 完全用 Kotlin 代码描述。
- **`setContent` 替代 `setContentView`**：传入 Composable 函数。
- **`MaterialTheme` 包裹**：提供颜色、字体、形状等主题配置。

---

## 3. 状态管理（State）

Compose 的核心是**状态驱动 UI**。当状态变化时，Compose 会自动重新绘制受影响的 UI 部分（称为"重组"）。

### 3.1 记住状态（remember）

```kotlin
@Composable
fun Counter() {
    // remember 保证状态在重组时不会丢失
    var count by remember { mutableIntStateOf(0) }

    Column {
        Text(text = "点击次数: $count")
        Button(onClick = { count++ }) {
            Text("增加")
        }
    }
}
```

### 3.2 状态提升（State Hoisting）

把状态从子组件提到父组件，实现单向数据流：

```kotlin
// 子组件：只接收状态和回调，不管理状态
@Composable
fun CounterButton(count: Int, onIncrement: () -> Unit) {
    Button(onClick = onIncrement) {
        Text("点击了 $count 次")
    }
}

// 父组件：管理状态
@Composable
fun CounterScreen() {
    var count by remember { mutableIntStateOf(0) }

    Column {
        CounterButton(
            count = count,
            onIncrement = { count++ }
        )
    }
}
```

### 3.3 ViewModel + Compose

在实际项目中，状态通常放在 ViewModel 中：

```kotlin
class CounterViewModel : ViewModel() {
    private val _count = mutableIntStateOf(0)
    val count: Int = _count.value

    fun increment() {
        _count.value++
    }
}

@Composable
fun CounterScreen(viewModel: CounterViewModel = viewModel()) {
    val count by remember { mutableIntStateOf(viewModel.count) }

    Column {
        Text(text = "点击次数: $count")
        Button(onClick = { viewModel.increment() }) {
            Text("增加")
        }
    }
}
```

---

## 4. 常用布局组件

| Compose 组件 | XML 对应 | 说明 |
|-------------|----------|------|
| `Column` | `LinearLayout(vertical)` | 垂直排列 |
| `Row` | `LinearLayout(horizontal)` | 水平排列 |
| `Box` | `FrameLayout` | 层叠布局 |
| `LazyColumn` | `RecyclerView` | 垂直列表（自动复用） |
| `LazyRow` | 横向 RecyclerView | 水平列表 |

```kotlin
@Composable
fun UserList(users: List<User>) {
    LazyColumn {
        items(users) { user ->
            UserItem(user)
        }
    }
}

@Composable
fun UserItem(user: User) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 头像
        Image(
            painter = painterResource(id = R.drawable.avatar),
            contentDescription = "头像",
            modifier = Modifier.size(48.dp)
        )
        // 用户名
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(text = user.name, fontSize = 16.sp)
            Text(text = user.email, fontSize = 14.sp, color = Color.Gray)
        }
    }
}
```

---

## 5. Modifier（修饰符）

Modifier 是 Compose 中配置组件外观和行为的核心工具，类似 CSS：

```kotlin
Text(
    text = "Hello",
    modifier = Modifier
        .fillMaxWidth()          // 宽度填满父容器
        .padding(16.dp)          // 内边距
        .background(Color.Blue)  // 背景色
        .clickable { /* 点击事件 */ }
)
```

---

## 6. 与既有代码集成

Compose 可以和传统 XML 布局共存：

```kotlin
// 在 XML 中使用 ComposeView
<androidx.compose.ui.platform.ComposeView
    android:id="@+id/composeView"
    android:layout_width="match_parent"
    android:layout_height="wrap_content" />

// 在 Activity/Fragment 中设置内容
val composeView = findViewById<ComposeView>(R.id.composeView)
composeView.setContent {
    Greeting("Android")
}
```

---

## 7. 常见坑点

1. **在 Composable 中直接做耗时操作**：Compose 函数应该快速返回，耗时操作放在 ViewModel 或协程中。
2. **滥用 remember**：不需要持久化的状态（如临时计算结果）不要用 remember。
3. **不理解重组**：Compose 是智能重组，只会重绘状态变化影响的部分，但副作用（如日志、网络请求）不应该直接写在 Composable 中。
4. **忘记导入正确的包**：Compose 的 Text、Button 在 `androidx.compose.material3` 包下，不要用 Android 传统的 `TextView`。

---

## 推荐学习资源

- [Compose 官方教程](https://developer.android.com/jetpack/compose/tutorial)
- [Compose 示例项目](https://github.com/android/compose-samples)

---

## 练习建议

将 Day 21 的天气预报 App 或 Day 35 的笔记 App 用 Compose 重写一遍。
