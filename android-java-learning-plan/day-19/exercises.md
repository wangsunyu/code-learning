# Day 19 课后练习

> 以下练习按 Day 19-A / 19-B / 19-C 分为三组，请根据当前学习进度完成对应部分。

---

## Day 19-A 练习：Service 深度掌握

### 练习 1：下载进度 Service（必做）

创建一个支持绑定的下载 Service，Activity 可以实时查看下载进度。

#### 需求

1. 创建 `DownloadService`，内部模拟文件下载（每 200ms 进度增加 5%，直到 100%）。
2. Service 必须支持 `bindService()`，Activity 通过 Binder 获取下载进度。
3. Activity 中显示一个 ProgressBar 和百分比文本，实时更新下载进度。
4. 提供"开始下载"和"取消下载"两个按钮。
5. Activity 销毁时正确解绑 Service，防止内存泄漏。

#### 提示

- 下载逻辑放在子线程中执行。
- Binder 子类中提供一个 `getService()` 方法返回 Service 实例。
- Activity 中用 `Handler` + `Runnable` 轮询进度并更新 UI。

#### 验收标准

- [ ] 点击"开始下载"后，ProgressBar 和百分比文本实时更新。
- [ ] 点击"取消下载"后，进度停止更新。
- [ ] 旋转屏幕（Activity 重建）后，如果下载仍在进行，能重新获取并显示进度。
- [ ] Logcat 中看不到 Service 相关的内存泄漏警告。

---

### 练习 2：前台音乐播放 Service（选做）

创建一个前台音乐播放 Service。

#### 需求

1. 创建 `MusicService`，用 `MediaPlayer` 播放本地音乐文件。
2. 启动 Service 时调用 `startForeground()`，显示"正在播放"通知。
3. Activity 中有播放/暂停/停止三个按钮，通过 `startService()` 发送指令。
4. 停止播放后，Service 停止前台状态并自行销毁。

#### 验收标准

- [ ] 启动播放后，通知栏显示"正在播放"通知，且无法滑动删除。
- [ ] 退出 App 后，音乐继续播放。
- [ ] 点击停止后，通知消失，Service 被销毁。

---

---

## Day 19-B 练习：BroadcastReceiver 全面理解

### 练习 1：动态网络状态监听（必做）

创建一个 BroadcastReceiver，监听网络连接状态变化。

#### 需求

1. 创建 `NetworkReceiver`，动态注册到 Activity 中。
2. 网络连接时显示 Toast "网络已连接（WiFi/蜂窝）"。
3. 网络断开时显示 Toast "网络已断开"。
4. 区分 WiFi 和蜂窝网络，在 Toast 中显示具体网络类型。

#### 提示

- 使用 `ConnectivityManager.CONNECTIVITY_ACTION` 注册。
- Android 9+ 需要在 Manifest 中申请 `ACCESS_NETWORK_STATE` 权限（普通权限，不需要运行时申请）。
- 用 `NetworkCapabilities.TRANSPORT_WIFI` 和 `TRANSPORT_CELLULAR` 区分网络类型。

#### 验收标准

- [ ] 打开/关闭 WiFi 或蜂窝数据时，Toast 正确显示网络状态。
- [ ] Toast 内容包含网络类型（WiFi / 蜂窝）。
- [ ] Activity 销毁后不再收到广播（无内存泄漏）。

---

### 练习 2：应用内自定义广播（选做）

用广播实现一个简单的"登录状态通知"机制。

#### 需求

1. 在 Activity A 中发送自定义广播 `"com.example.ACTION_LOGIN_SUCCESS"`，携带用户名。
2. Activity B 动态注册接收该广播，收到后显示"欢迎，XXX"。
3. 使用 `LocalBroadcastManager` 实现（应用内通信）。

#### 验收标准

- [ ] Activity A 发送广播后，Activity B 正确接收到并显示用户名。
- [ ] 广播只在应用内部传播。

---

---

## Day 19-C 练习：ContentProvider 与跨应用数据共享

### 练习 1：读取系统联系人（必做）

读取设备上的联系人列表并展示在 RecyclerView 中。

#### 需求

1. 申请 `READ_CONTACTS` 权限（运行时权限）。
2. 使用 `ContentResolver` 查询 `ContactsContract.CommonDataKinds.Phone.CONTENT_URI`。
3. 将联系人姓名和电话显示在 RecyclerView 中。
4. 如果用户拒绝权限，显示友好的提示文字。

#### 提示

- Android 6+ 需要运行时权限申请。
- `Cursor` 查询后必须 `close()`。
- 联系人数据可能为空，做好判空处理。

#### 验收标准

- [ ] 首次进入页面时弹出权限申请对话框。
- [ ] 授权后，RecyclerView 正确显示联系人列表。
- [ ] 拒绝权限后，页面显示"需要联系人权限才能查看"等友好提示。
- [ ] 应用不崩溃，无 Cursor 未关闭的内存泄漏。

---

### 练习 2：自定义 NoteProvider（选做）

创建一个简单的笔记 ContentProvider，提供跨应用数据访问能力。

#### 需求

1. 创建 `NoteProvider`，底层用 SQLite 存储笔记（标题 + 内容）。
2. 提供 `query()`、`insert()`、`update()`、`delete()` 方法。
3. Authority 设为 `com.example.notes.provider`。
4. 在同一个应用的另一个 Activity 中，通过 `ContentResolver` 插入和查询笔记。

#### 验收标准

- [ ] 通过 ContentResolver 能成功插入笔记数据。
- [ ] 查询返回的 Cursor 包含正确的笔记数据。
- [ ] Provider 在 AndroidManifest.xml 中正确注册。

---

## 提交方式

完成对应天的练习后，将代码截图 + 核心代码文件发送给我。
