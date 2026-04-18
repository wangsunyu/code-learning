# 第六天：Android 基础 UI — 布局与常用控件

## 学习目标
1. 掌握 Android 三种核心布局（LinearLayout、RelativeLayout、ConstraintLayout）的使用场景和性能差异。
2. 熟练使用常用控件（TextView、Button、EditText、ImageView、RecyclerView 前置的 ListView 概念）。
3. 理解 Android 的 dp/sp/px 单位体系，能够编写适配不同屏幕密度的界面。

## 核心概念

### 1. 布局系统
Android 的 UI 采用声明式 XML + 运行时 Java/Kotlin 代码的双轨制。

**LinearLayout**：
- 线性排列子 View，支持垂直（`orientation="vertical"`）和水平。
- `layout_weight` 按权重分配剩余空间，但频繁使用 weight 会导致两次 measure，影响性能。
- 适用场景：简单的表单、工具栏按钮排列。

**RelativeLayout**：
- 通过相对定位（`layout_below`、`layout_toRightOf`、`alignParentRight` 等）减少嵌套层级。
- 已逐步被 ConstraintLayout 取代，但在老项目中仍常见。

**ConstraintLayout**：
- Google 官方推荐的现代布局方式，通过约束关系定位（类似 CSS 的 flex + absolute 混合）。
- 优势：扁平化层级（通常只有一层）、可视化编辑器支持拖拽、性能优于多层嵌套的 LinearLayout。
- 核心属性：`app:layout_constraintStart_toStartOf`、`app:layout_constraintTop_toBottomOf`、`app:layout_constraintWidth_percent`。

### 2. 常用控件
- **TextView**：显示文本。支持 `SpannableString` 实现局部样式（颜色、点击、下划线）。
- **EditText**：文本输入。通过 `inputType` 控制键盘类型（`textPassword`、`number`、`textEmailAddress`）。
- **Button**：继承自 TextView，`onClick` 属性或 `setOnClickListener()` 处理点击。
- **ImageView**：显示图片。`scaleType` 控制缩放模式（`centerCrop`、`fitCenter`、`matrix` 等）。
- **ScrollView / NestedScrollView**：包裹单个直接子 View 实现滚动，`NestedScrollView` 支持嵌套滚动协调。

### 3. 尺寸单位
- **px**：物理像素，不同设备密度下显示大小差异巨大，不推荐直接使用。
- **dp/dip**：密度无关像素，1dp 在 160dpi（mdpi）设备上等于 1px。Android 开发的标准单位。
- **sp**：可缩放像素，用于文字大小，会随系统字体缩放设置变化。
- **pt/in/mm**：物理单位，极少使用。

屏幕密度换算：
- ldpi (0.75x), mdpi (1x), hdpi (1.5x), xhdpi (2x), xxhdpi (3x), xxxhdpi (4x)

### 4. 样式与主题
- **Style**：一组属性的集合，用于统一控件外观（如 `Widget.AppCompat.Button`）。
- **Theme**：应用于整个 Activity 或 Application 的样式集合。
- Material Design 3（Material You）引入了动态颜色（Dynamic Color），通过 `Theme.Material3.DynamicColors.DayNight` 实现。

## 源码分析重点
1. `ViewGroup.java` 的 `measureChild()` 和 `layout()`，理解布局参数（`LayoutParams`）如何从 XML 解析并影响测量。
2. `ConstraintLayout.java` 的 Constraint Solver 简化版逻辑：如何将约束关系转化为具体的 left/top/right/bottom 坐标。

## 最佳实践
1. 新项目的根布局优先使用 `ConstraintLayout`，老项目重构时逐步替换多层嵌套的 `LinearLayout`。
2. 避免使用绝对布局（AbsoluteLayout）和 `px` 单位。
3. 图片资源按密度提供多套（`drawable-hdpi`、`drawable-xhdpi` 等），或使用矢量图（`VectorDrawable`）。
4. 字符串、颜色、尺寸全部抽取到 `res/values` 中，方便多语言和主题适配。
5. `margin` 和 `padding` 按需使用：margin 是 View 与父容器/兄弟的间距，padding 是 View 内容与边界的间距。

## 常见坑点
1. `layout_weight` 与 `width="0dp"` 配合使用时，若同时设置了 `width="match_content"`，weight 分配会失效。
2. `ConstraintLayout` 中未设置任何约束的 View 会默认贴在左上角（0,0），这在运行时可能导致重叠。
3. `EditText` 的 `hint` 文字在获取焦点后消失，若需要浮动标签效果应使用 `TextInputLayout`（Material 组件）。
4. `ImageView` 的 `adjustViewBounds` 与 `scaleType` 组合使用时可能出现预期外的裁剪行为。
5. 在 `ScrollView` 中直接放置 `ListView`/`RecyclerView` 会导致滚动冲突和性能问题，应使用 `NestedScrollView` 或合理的布局重构。
