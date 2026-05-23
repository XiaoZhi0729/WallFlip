# WallFlip Live Wallpaper 使用指南

## 重要提示

**Live Wallpaper 需要两步激活，缺一不可：**

1. ✅ 在 WallFlip 应用内启用 Live Wallpaper 模式
2. ✅ 在系统壁纸设置中选择 WallFlip Live Wallpaper

**如果只完成第 1 步，壁纸不会更新！**

---

## 完整激活步骤

### 第 1 步：在应用内启用模式

1. 打开 WallFlip 应用
2. 点击底部导航栏的"设置"
3. 找到"Live Wallpaper 模式"开关
4. 打开开关（应该显示"已启用，避免系统重启"）

### 第 2 步：在系统中激活 Live Wallpaper（关键步骤）

1. 在设置页面向下滚动
2. 找到"前往系统设置"按钮并点击
3. 系统会打开壁纸选择器界面
4. 在列表中找到"WallFlip Live Wallpaper"（可能需要向下滚动）
5. 点击"WallFlip Live Wallpaper"
6. 预览界面会显示深灰色背景 + "WallFlip" 白色文字（这是占位符画面）
7. 点击"设置壁纸"或"应用"按钮
8. 返回主屏幕

### 第 3 步：验证激活成功

**方法 1：查看主屏幕**
- 主屏幕应该显示 "WallFlip" 文字和 "Live Wallpaper" 提示
- 这是正常的占位符画面，说明 Live Wallpaper 已激活
- 当规则触发时，占位符会被替换为实际壁纸

**方法 2：使用 adb 命令（开发者）**
```bash
adb shell dumpsys wallpaper | findstr -i "wallflip"
```
如果有输出包含 `WallFlipLiveWallpaperService`，说明已激活。

---

## 创建和使用规则

### 创建第一个规则

1. 返回 WallFlip 应用首页
2. 点击右下角的"+"按钮
3. 设置规则名称（如"早晨壁纸"）
4. 选择触发条件：
   - **定时触发**：设置具体时间（如 08:00）
   - **系统主题**：跟随系统深色/浅色模式
5. 选择白天壁纸（点击"选择壁纸"）
6. （可选）选择夜间壁纸
7. 点击"保存"
8. 确保规则开关已打开（绿色）

### 测试规则

**方法 1：等待自动触发**
- 设置一个 1-2 分钟后的定时规则
- 等待时间到达
- 主屏幕壁纸应该自动更新

**方法 2：查看日志（开发者）**
```bash
adb logcat -s WallpaperWorker:D LiveWallpaperState:D WallFlipLiveWallpaper:D LiveWallpaperUpdateRx:D
```

预期日志输出：
```
WallpaperWorker: doWork: Started for ruleId=1
WallpaperWorker: doWork: Using LIVE_WALLPAPER mode
LiveWallpaperState: saveCurrentWallpaper: Broadcast sent
LiveWallpaperUpdateRx: onReceive: Wallpaper update broadcast received
WallFlipLiveWallpaper: updateReceiver: Broadcast received
WallFlipLiveWallpaper: loadAndDrawWallpaper: Drew bitmap successfully
```

---

## 常见问题

### Q1: 我启用了 Live Wallpaper 模式，但壁纸不更新

**A**: 你可能只完成了第 1 步，还需要完成第 2 步：

1. 打开 WallFlip 应用 → 设置
2. 点击"前往系统设置"
3. 选择"WallFlip Live Wallpaper"
4. 点击"设置壁纸"

### Q2: 主屏幕显示 "WallFlip" 文字，这正常吗？

**A**: 完全正常！这是占位符画面，说明 Live Wallpaper 已激活。

- 如果还没有创建规则，会一直显示占位符
- 创建规则并触发后，占位符会被替换为实际壁纸

### Q3: 如何确认 Live Wallpaper 是否真的激活了？

**A**: 三种方法：

1. **查看主屏幕**：如果显示 "WallFlip" 占位符，说明已激活
2. **查看设置页面**：如果"前往系统设置"按钮下方没有警告提示，说明已激活
3. **使用 adb 命令**（开发者）：
   ```bash
   adb shell dumpsys wallpaper | findstr -i "wallflip"
   ```

### Q4: 规则触发了，但壁纸没有变化

**诊断步骤**：

1. 确认 Live Wallpaper 已在系统中激活（参考 Q3）
2. 确认规则已启用（开关是绿色的）
3. 确认触发时间设置正确
4. 查看日志确认是否有错误（参考"测试规则"部分）

### Q5: 在系统壁纸选择器中找不到 WallFlip Live Wallpaper

**可能原因**：

1. 应用未正确安装 → 重新安装应用
2. 系统缓存问题 → 重启设备后再试
3. Android 版本过低 → 需要 Android 13 (API 33) 或更高版本

### Q6: Live Wallpaper 模式和直接设置模式有什么区别？

**Live Wallpaper 模式**（推荐）：
- ✅ 切换壁纸时不会导致系统重启
- ✅ 更流畅的用户体验
- ✅ 支持实时更新
- ❌ 需要在系统中激活
- ❌ 锁屏壁纸切换功能被禁用

**直接设置模式**：
- ✅ 无需额外激活步骤
- ✅ 支持锁屏壁纸切换
- ❌ 切换壁纸时可能导致系统重启（部分设备）
- ❌ 切换过程可能有短暂黑屏

### Q7: 我可以同时使用多个规则吗？

**A**: 可以！你可以创建多个规则，例如：

- 早晨 08:00 - 风景壁纸
- 中午 12:00 - 简约壁纸
- 傍晚 18:00 - 暖色壁纸
- 夜间 22:00 - 深色壁纸

每个规则会在指定时间自动触发。

### Q8: Live Wallpaper 会耗电吗？

**A**: 耗电量极低。

- Live Wallpaper 只在壁纸更新时短暂运行
- 大部分时间处于休眠状态
- 不会持续占用 CPU 或内存
- 与直接设置模式的耗电量基本相同

---

## 故障排查流程图

```
壁纸不更新
    ↓
检查主屏幕显示什么？
    ↓
┌─────────────┬─────────────┬─────────────┐
│ WallFlip    │ 旧壁纸/     │ 黑屏/       │
│ 占位符      │ 系统壁纸    │ 异常        │
└─────────────┴─────────────┴─────────────┘
    ↓              ↓              ↓
Live Wallpaper  Live Wallpaper  Canvas 绘制
已激活但无数据  未激活          失败
    ↓              ↓              ↓
创建并触发规则  前往系统设置    重启设备
查看日志        选择 WallFlip   重新激活
                Live Wallpaper
```

---

## 技术支持

如果以上步骤都无法解决问题，请提供以下信息：

1. Android 版本
2. 设备型号
3. 是否在系统中激活了 Live Wallpaper（使用 Q3 的方法确认）
4. 主屏幕显示内容（占位符/旧壁纸/黑屏）
5. logcat 日志（如果可以获取）

---

**最后提醒**：Live Wallpaper 功能需要两步激活，请确保两步都已完成！
