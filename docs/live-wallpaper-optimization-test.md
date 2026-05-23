# Live Wallpaper 性能优化测试指南

## 优化内容

已实现 `onVisibilityChanged` 快速路径优化，在壁纸源未变化时跳过重新加载，直接重绘缓存的 Bitmap。

## 测试前准备

1. 安装优化后的 APK
2. 在应用中创建至少一个壁纸规则并启用
3. 设置 WallFlip 为动态壁纸
4. 连接 adb 查看日志

## 测试场景

### 1. 锁屏/解锁测试（快速路径验证）

**操作步骤**：
1. 确保壁纸已显示
2. 连续锁屏/解锁 10 次

**预期结果**：
- 第 1 次：慢速路径（完整加载）
- 后 9 次：快速路径（直接重绘）

**验证命令**：
```powershell
# PowerShell
adb logcat -s WallFlipLiveWallpaper:D | Select-String "onVisibilityChanged"

# 或使用 findstr
adb logcat -s WallFlipLiveWallpaper:D | findstr "onVisibilityChanged"
```

**预期日志**：
```
# 第 1 次
onVisibilityChanged: visible=true
onVisibilityChanged: First draw or preview mode, full load
loadAndDrawWallpaper: Starting, isPreview=false
loadAndDrawWallpaper: Updated last drawn state

# 第 2-10 次
onVisibilityChanged: visible=true
onVisibilityChanged: Source unchanged, fast redraw
drawCachedBitmap: Fast redraw completed
```

### 2. 切换桌面/应用测试

**操作步骤**：
1. 在桌面上
2. 打开任意应用
3. 返回桌面
4. 重复 5 次

**预期结果**：
- 每次返回桌面都走快速路径
- 日志无 "Loading source"

**验证命令**：
```powershell
# PowerShell
adb logcat -s WallFlipLiveWallpaper:D | Select-String "(fast redraw|Loading source)"

# 或使用 findstr
adb logcat -s WallFlipLiveWallpaper:D | findstr /C:"fast redraw" /C:"Loading source"
```

### 3. 壁纸更新测试（慢速路径验证）

**操作步骤**：
1. 在应用中手动切换壁纸
2. 锁屏/解锁

**预期结果**：
- 更新后第一次显示走慢速路径
- 后续锁屏/解锁走快速路径

**验证命令**：
```bash
adb logcat -s WallFlipLiveWallpaper:D
```

**预期日志**：
```
updateReceiver: Triggering wallpaper reload, timestamp=...
loadAndDrawWallpaper: Starting, isPreview=false
loadAndDrawWallpaper: Updated last drawn state

# 后续锁屏
onVisibilityChanged: Source unchanged, fast redraw
drawCachedBitmap: Fast redraw completed
```

### 4. 内存压力测试

**操作步骤**：
1. 触发内存压力
2. 锁屏/解锁

**触发命令**：
```bash
adb shell am send-trim-memory com.xz.wallflip RUNNING_LOW
```

**预期结果**：
- Bitmap 被回收后，自动降级到慢速路径
- 日志显示 "Bitmap recycled, fallback to full load"

### 5. 预览模式测试

**操作步骤**：
1. 进入系统壁纸选择器
2. 预览 WallFlip 动态壁纸

**预期结果**：
- 始终走慢速路径
- 显示 placeholder

**验证日志**：
```
onVisibilityChanged: First draw or preview mode, full load
```

## 性能指标

### 快速路径 vs 慢速路径对比

| 指标 | 快速路径 | 慢速路径 | 改善 |
|------|---------|---------|------|
| 耗时 | < 10ms | 50-200ms | 80-95% |
| IO 操作 | 0 次 | 1-2 次 | 100% |
| 线程切换 | 1 次 | 2 次 | 50% |
| SharedPreferences 读取 | 0 次 | 1 次 | 100% |

### 日常使用场景预期

- **快速路径命中率**：90%（锁屏/解锁、切换桌面）
- **电量消耗降低**：30-50%
- **用户体验**：壁纸显示延迟从 50-200ms 降至 5-10ms

## 完整日志监控

**启动完整日志监控**：
```bash
adb logcat -s WallFlipLiveWallpaper:D -v time
```

**关键日志标识**：
- `fast redraw` - 快速路径
- `full load` - 慢速路径
- `Updated last drawn state` - 状态更新
- `Bitmap recycled` - 缓存失效

## 边界情况验证

| 场景 | 验证方法 | 预期行为 |
|------|---------|---------|
| 首次启动 | 安装后首次设置壁纸 | 走慢速路径 |
| Surface 重建 | 旋转屏幕 | 走慢速路径 |
| 并发切换 | 快速锁屏/解锁 | 协程串行执行，不冲突 |
| 规则触发更新 | 定时规则触发 | 走慢速路径 |

## 性能分析工具

### 使用 systrace 分析

```bash
# 录制 10 秒 trace
python systrace.py -t 10 -o trace.html sched freq idle am wm gfx view binder_driver hal dalvik camera input res

# 操作：录制期间进行锁屏/解锁
```

### 使用 Battery Historian 分析电量

```bash
# 重置电池统计
adb shell dumpsys batterystats --reset

# 使用一段时间后导出
adb bugreport bugreport.zip

# 上传到 https://bathist.ef.lc/ 分析
```

## 问题排查

### 快速路径未生效

**可能原因**：
1. 壁纸源频繁变化（检查规则配置）
2. Bitmap 被系统回收（内存不足）
3. 代码逻辑错误（检查日志）

**排查步骤**：
```powershell
# 查看完整日志
adb logcat -s WallFlipLiveWallpaper:D -v time > log.txt

# 搜索关键字（PowerShell）
Select-String "fast redraw" log.txt
Select-String "full load" log.txt
Select-String "Source changed" log.txt

# 或使用 findstr
findstr "fast redraw" log.txt
findstr "full load" log.txt
findstr "Source changed" log.txt
```

### 壁纸显示异常

**可能原因**：
1. Canvas 锁定失败
2. Bitmap 已回收
3. 权限问题

**排查步骤**：
```bash
# 查看错误日志
adb logcat -s WallFlipLiveWallpaper:E

# 查看系统壁纸服务日志
adb logcat -s WallpaperService:D
```

## 回归测试清单

- [ ] 锁屏/解锁 10 次，9 次快速路径
- [ ] 切换桌面/应用 5 次，全部快速路径
- [ ] 手动更新壁纸后，第一次慢速路径
- [ ] 定时规则触发后，第一次慢速路径
- [ ] 内存压力后，自动降级到慢速路径
- [ ] 预览模式显示 placeholder
- [ ] 旋转屏幕后壁纸正常显示
- [ ] 重启设备后壁纸正常显示

## 性能基准

### 优化前（基线）

- 每次 onVisibilityChanged 耗时：50-200ms
- 每次都执行 IO 操作
- 每次都读取 SharedPreferences

### 优化后（目标）

- 快速路径耗时：< 10ms
- 快速路径命中率：> 90%
- IO 操作减少：90%
- 电量消耗降低：30-50%

## 注意事项

1. 测试时确保设备电量充足（> 50%）
2. 关闭其他可能影响性能的应用
3. 测试前清空 logcat 缓冲区：`adb logcat -c`
4. 每个测试场景至少重复 3 次
5. 记录异常情况和日志

## 反馈

如发现问题，请提供：
1. 完整的 logcat 日志
2. 复现步骤
3. 设备型号和 Android 版本
4. 预期行为 vs 实际行为
