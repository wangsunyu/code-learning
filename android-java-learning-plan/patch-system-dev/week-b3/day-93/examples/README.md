# day-93 示例代码

## MockBusinessDemo.java

模拟在 `aiuiassistant2.0` 中新增一个"笑话"业务的完整流程 Demo。

### 编译运行

```bash
cd /Users/wsy/Desktop/code/自由项目/学习/安卓学习/android-java-learning-plan/patch-system-dev/week-b3/day-93/examples
javac MockBusinessDemo.java
java com.example.mockbusiness.MockBusinessDemo
```

### 预期输出

```
============================
用户输入: 导航到天安门
[Filter] NavigationFilter 匹配成功
[结果] [导航] 规划路线

============================
用户输入: 播放周杰伦的歌
[Filter] MusicFilter 匹配成功
[结果] [音乐] 播放歌曲

============================
用户输入: 讲个笑话
[Filter] JokeFilter 匹配成功
[JokeHandler] 初始化笑话处理
[JokeHandler] 返回笑话: 为什么程序员总是分不清圣诞节和万圣节？因为 31 OCT = 25 DEC。
[JokeHandler] 处理完成
[结果] [笑话] 为什么程序员总是分不清圣诞节和万圣节？因为 31 OCT = 25 DEC。

============================
用户输入: 来个段子
[Filter] JokeFilter 匹配成功
[JokeHandler] 初始化笑话处理
[JokeHandler] 返回笑话: 一个 SQL 语句走进酒吧...
[JokeHandler] 处理完成
[结果] [笑话] 一个 SQL 语句走进酒吧...
```

### 设计说明

- `RecognizeFilter` + `ResultHandler`：模拟项目中的 Filter/Handler 接口和基类。
- `JokeFilter` / `JokeHandler`：新增业务的完整实现，展示"只新增类 + 注册"的扩展方式。
- `FilterFactory` / `HandlerFactory`：模拟工厂层，新增业务只需在 static 块中添加一行。
- `HandleBlackboard`：模拟项目中的数据黑板，用于 Handler 间传递数据。
