# Day 55（项目实战 Day 6）习题讲解与评分标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能自测 | 40% | 所有功能在真机上测试通过 |
| 代码清理 | 20% | 无调试日志，无未使用资源 |
| APK 生成 | 25% | 能成功生成 release/debug APK |
| 真机安装 | 15% | adb install 成功，运行正常 |

---

## 自测 Checklist 参考答案

### 功能测试

- [ ] 添加多个习惯（至少 3 个），验证列表显示正确
- [ ] 点击习惯标记打卡，验证状态变化（UI 反馈）
- [ ] 再次点击习惯，验证取消打卡
- [ ] 长按习惯，弹出确认对话框，确认后删除成功
- [ ] 旋转屏幕，验证列表数据不丢失
- [ ] 切换到统计页，验证柱状图显示正确
- [ ] 切换到设置页，验证夜间模式切换正常
- [ ] 重启应用，验证主题设置保持
- [ ] 点击清除数据，验证数据库清空
- [ ] 无网络环境下打开应用，验证不崩溃

### 代码清理 Checklist

- [ ] 全局搜索 `Log.d`、`Log.e`、`System.out.println`，确认无调试日志残留
- [ ] 全局搜索 `TODO`、`FIXME`，确认无待办事项残留
- [ ] 检查未使用的 import，已删除
- [ ] 检查未使用的资源文件（图片、布局），已删除

---

## 生成 APK 命令

```bash
# Debug APK
./gradlew assembleDebug
# 输出路径：app/build/outputs/apk/debug/app-debug.apk

# Release APK（需要签名配置）
./gradlew assembleRelease
# 输出路径：app/build/outputs/apk/release/app-release.apk
```

## 真机安装命令

```bash
# 连接真机，确认设备已识别
adb devices

# 安装 APK
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 如果安装失败，查看日志
adb logcat | grep AndroidRuntime
```

---

## 常见错误提醒

1. **Release 构建失败**：可能是 ProGuard 混淆了 Room 实体类，需要添加 keep 规则。
2. **真机安装失败 "INSTALL_FAILED_UPDATE_INCOMPATIBLE"**：签名不一致，先卸载旧版本再安装。
3. **APK 体积过大**：检查是否包含了不必要的资源文件或第三方库。
4. **代码中有硬编码的服务器地址**：release 包中应使用生产环境地址。
5. **没有清理调试日志**：release 包中的日志可能泄露敏感信息。
