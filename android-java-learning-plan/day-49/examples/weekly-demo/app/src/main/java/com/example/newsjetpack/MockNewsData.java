package com.example.newsjetpack;

import java.util.ArrayList;
import java.util.List;

public class MockNewsData {

    public static List<News> getMockNews() {
        List<News> list = new ArrayList<>();
        list.add(new News(
                1,
                "Android Jetpack 最新组件发布",
                "Google 发布了 Jetpack 的新组件，帮助开发者更轻松地构建高质量应用。",
                "Google 在最新的 I/O 大会上宣布了一系列 Jetpack 组件的更新。新的组件包括更强大的 ViewModel、改进的 Navigation 组件以及全新的 Room 功能。这些更新旨在简化 Android 开发流程，提高应用性能，并减少样板代码。开发者现在可以更轻松地管理 UI 状态、处理导航以及进行本地数据持久化。",
                "https://picsum.photos/seed/android1/400/300",
                "技术",
                "张科技",
                "2024-04-15",
                false
        ));
        list.add(new News(
                2,
                "Room 数据库最佳实践指南",
                "学习如何在 Android 应用中高效使用 Room 进行数据持久化。",
                "Room 是 Android 官方推荐的 ORM 库，它提供了抽象层来访问 SQLite 数据库。本文将介绍 Room 的核心概念，包括 Entity、Dao 和 Database 的定义方式。我们还将探讨如何使用 LiveData 和 Flow 来观察数据库变化，以及如何进行数据库迁移和测试。",
                "https://picsum.photos/seed/room2/400/300",
                "教程",
                "李代码",
                "2024-04-14",
                false
        ));
        list.add(new News(
                3,
                "MVVM 架构模式深入解析",
                "理解 MVVM 架构的核心概念，以及如何在 Android 中实现它。",
                "MVVM（Model-View-ViewModel）是一种软件架构模式，它将应用分为三个核心组件。Model 负责数据逻辑，View 负责 UI 展示，ViewModel 作为中间层处理 UI 逻辑。在 Android 中，结合 Jetpack 组件如 ViewModel 和 LiveData，可以实现响应式的 UI 更新和更好的生命周期管理。",
                "https://picsum.photos/seed/mvvm3/400/300",
                "架构",
                "王架构",
                "2024-04-13",
                false
        ));
        list.add(new News(
                4,
                "Navigation 组件完全指南",
                "使用 Navigation 组件简化 Android 应用中的页面导航。",
                "Navigation 组件是 Jetpack 的一部分，用于管理应用中的导航。它提供了一种可视化的方式来设计导航流程，通过导航图（Navigation Graph）来定义应用中的所有页面和跳转关系。本文将介绍如何设置 NavHostFragment、定义导航动作、传递参数以及处理深层链接。",
                "https://picsum.photos/seed/navigation4/400/300",
                "教程",
                "赵导航",
                "2024-04-12",
                false
        ));
        list.add(new News(
                5,
                "LiveData 与生命周期感知",
                "了解 LiveData 如何帮助您构建生命周期感知的应用。",
                "LiveData 是一个可观察的数据持有者类，它具备生命周期感知能力。这意味着它只会在活跃的生命周期状态下通知观察者，从而避免内存泄漏和崩溃。本文将介绍 LiveData 的基本用法、与 ViewModel 的结合使用，以及 Transformations 工具类的高级用法。",
                "https://picsum.photos/seed/livedata5/400/300",
                "技术",
                "刘数据",
                "2024-04-11",
                false
        ));
        list.add(new News(
                6,
                "RecyclerView 性能优化技巧",
                "提升 RecyclerView 性能的实用技巧和最佳实践。",
                "RecyclerView 是 Android 中展示列表数据的核心组件。当数据量较大时，性能优化变得尤为重要。本文将介绍 ViewHolder 模式、DiffUtil 的使用、分页加载、以及如何避免过度绘制等技巧，帮助您打造流畅的列表体验。",
                "https://picsum.photos/seed/recycler6/400/300",
                "性能",
                "陈优化",
                "2024-04-10",
                false
        ));
        list.add(new News(
                7,
                "Material Design 3 新特性",
                "探索 Material You 设计语言的最新更新和实现方式。",
                "Material Design 3 引入了动态颜色系统，允许应用根据用户壁纸自动调整主题色。本文将介绍如何在 Android 应用中使用 Material3 组件库，包括动态主题设置、新组件的使用以及从 Material2 迁移的注意事项。",
                "https://picsum.photos/seed/material7/400/300",
                "设计",
                "孙设计",
                "2024-04-09",
                false
        ));
        list.add(new News(
                8,
                "Kotlin 协程与 Android",
                "虽然我们用 Java，但了解协程趋势也很重要。",
                "Kotlin 协程已经成为 Android 异步编程的标准方式。尽管本项目使用 Java 编写，但了解协程的概念对于阅读现代 Android 代码和团队协作非常重要。本文将简要介绍协程的基本概念、与 RxJava 的对比，以及 Java 开发者如何理解这一技术趋势。",
                "https://picsum.photos/seed/kotlin8/400/300",
                "趋势",
                "周趋势",
                "2024-04-08",
                false
        ));
        return list;
    }
}
