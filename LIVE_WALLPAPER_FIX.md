# Live Wallpaper 功能修复说明

## 问题诊断

**症状**：规则触发但壁纸不更新

**根本原因**：跨进程通信失败
- WallpaperWorker（主进程）通过 SharedPreferences 写入数据
- WallFlipEngine（wallpaper 进程）使用 `OnSharedPreferenceChangeListener` 监听
- `MODE_MULTI_PROCESS` 在 Android 11+ 已弃用且不可靠
- 监听器无法跨进程触发，导致壁纸不更新

## 修复方案

使用 **BroadcastReceiver** 替代 SharedPreferences 监听器实现可靠的跨进程通知。

## 修改文件清单

### 1. 新增文件
- `app/src/main/java/com/xz/wallflip/domain/livewallpaper/LiveWallpaperUpdateReceiver.kt`
  - 定义广播 action: `com.xz.wallflip.LIVE_WALLPAPER_UPDATED`
  - 接收壁纸更新通知

### 2. 修改文件

#### LiveWallpaperState.kt
- 添加 `Intent` 导入
- `saveCurrentWallpaper()`: 写入成功后发送广播，添加读回验证
- `notifyUpdate()`: 发送广播通知
- 添加详细日志记录

#### WallFlipLiveWallpaperService.kt
- 添加 `BroadcastReceiver`, `Context`, `Intent`, `Build` 导入
- **移除** `SharedPreferences.OnSharedPreferenceChangeListener`
- **添加** `BroadcastReceiver` 成员变量
- `onCreate()`: 注册 BroadcastReceiver（Android 13+ 使用 `RECEIVER_NOT_EXPORTED`）
- `onDestroy()`: 注销 BroadcastReceiver
- `loadAndDrawWallpaper()`: 添加重试机制（最多 3 次，每次间隔 100ms）
- 增强日志记录

#### WallpaperWorker.kt
- 添加 `Log` 导入和 `TAG` 常量
- 添加详细日志记录：
  - 执行开始（ruleId, isDay）
  - 壁纸选择
  - 模式判断（LIVE_WALLPAPER / DIRECT_SET）
  - 执行结果
  - 重新调度结果

#### AndroidManifest.xml
- 注册 `LiveWallpaperUpdateReceiver`
- 设置 `android:exported="false"`（仅应用内部使用）
- 添加 intent-filter: `com.xz.wallflip.LIVE_WALLPAPER_UPDATED`

## 验证步骤

### 1. 安装应用
```bash
.\gradlew installDebug
```

### 2. 激活 Live Wallpaper
1. 打开应用 → 设置页面
2. 确认"Live Wallpaper 模式"已启用
3. 点击"前往系统设置"
4. 在系统壁纸选择器中选择"WallFlip Live Wallpaper"
5. 点击"设置壁纸"

### 3. 创建测试规则
1. 在应用首页点击"+"创建新规则
2. 设置触发时间为 1-2 分钟后
3. 选择一张测试壁纸
4. 启用规则

### 4. 监控日志
```bash
adb logcat -s WallpaperWorker:D LiveWallpaperState:D WallFlipLiveWallpaper:D LiveWallpaperUpdateRx:D
```

### 5. 预期日志输出
```
WallpaperWorker: doWork: Started for ruleId=1, isDay=true
WallpaperWorker: doWork: Selected wallpaper=LocalImage(...)
WallpaperWorker: doWork: Using LIVE_WALLPAPER mode
LiveWallpaperState: saveCurrentWallpaper: Saving wallpaper source: ...
LiveWallpaperState: saveCurrentWallpaper: Commit success: true
LiveWallpaperState: saveCurrentWallpaper: Broadcast sent
LiveWallpaperState: saveCurrentWallpaper: Read-back verification: true
WallpaperWorker: doWork: Saved wallpaper to state
LiveWallpaperState: notifyUpdate: Broadcast sent with timestamp=...
WallpaperWorker: doWork: Notified update
LiveWallpaperUpdateRx: onReceive: Wallpaper update broadcast received
WallFlipLiveWallpaper: updateReceiver: Broadcast received, action=com.xz.wallflip.LIVE_WALLPAPER_UPDATED
WallFlipLiveWallpaper: updateReceiver: Triggering wallpaper reload, timestamp=...
WallFlipLiveWallpaper: loadAndDrawWallpaper: Starting
WallFlipLiveWallpaper: loadAndDrawWallpaper: Loading source=...
WallFlipLiveWallpaper: loadAndDrawWallpaper: Drew bitmap successfully
```

### 6. 验证壁纸更新
- 检查主屏幕壁纸是否在规则触发时立即更新
- 壁纸应该平滑切换，无闪烁或重启

## 技术细节

### BroadcastReceiver 优势
- ✓ 跨进程通信可靠
- ✓ 轻量级，性能开销小
- ✓ 与现有架构兼容
- ✓ 使用 `setPackage()` 限制在应用内部，不受后台广播限制

### 重试机制
- Canvas 锁定失败时自动重试（最多 3 次）
- 每次重试间隔 100ms
- 记录详细的失败原因

### 日志级别
- `Log.d`: 正常流程（调试信息）
- `Log.w`: 警告（如 Canvas 为 null）
- `Log.e`: 错误（如加载失败、重试耗尽）

## 故障排查

### 问题：壁纸仍不更新
1. 检查 Live Wallpaper 是否在系统中激活：
   ```bash
   adb shell dumpsys wallpaper | grep -i "wallflip"
   ```
2. 检查日志是否显示广播发送和接收
3. 确认规则已启用且触发时间正确

### 问题：应用崩溃
1. 查看完整日志：
   ```bash
   adb logcat | grep -i "exception\|error"
   ```
2. 检查是否有权限问题

### 问题：广播未接收
1. 确认 AndroidManifest.xml 中 receiver 已注册
2. 检查 action 名称是否匹配
3. 验证 `setPackage()` 使用正确的包名

## 后续优化建议

1. **迁移到 DataStore**（优先级 P2）
   - 替代已弃用的 `MODE_MULTI_PROCESS`
   - 更现代化的数据存储方案

2. **LRU 缓存**（优先级 P2）
   - 当前只缓存一个壁纸
   - 支持多个壁纸缓存可提升性能

3. **用户反馈改进**（优先级 P1）
   - 设置页面添加实时状态检测
   - 未激活时显示警告提示
   - 添加"测试 Live Wallpaper"按钮

4. **交互功能**（优先级 P3）
   - 实现触摸事件处理
   - 添加视差滚动效果

## 构建状态

✅ 编译成功（BUILD SUCCESSFUL）
✅ 无编译错误
✅ 所有依赖正确解析

---

**修复完成时间**: 2026-05-15
**修复版本**: 基于 commit f440ed5
