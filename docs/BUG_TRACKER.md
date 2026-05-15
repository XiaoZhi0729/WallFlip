WallFlip Bug 修复计划（按 t0123 优先级排序）

修复进度: 13/33 已修复 (2026-05-15)
- ✅ t0 级别: 4/4 已修复
- ✅ t1 级别: 9/9 已修复
- ⏳ t2 级别: 0/12 待修复
- ⏳ t3 级别: 0/8 待修复

背景

通过系统性代码审查，发现 WallFlip 项目存在 30+ 个潜在 bug，涵盖内存管理、并发控制、数学计算、UI 状态管理等多个方面。这些 bug 可能导致应用崩溃、内存泄漏、功能异常或用户体验下降。

本计划按照严重程度分为 t0（严重）、t1（高优先级）、t2（中优先级）、t3（低优先级）四个等级，优先修复会导致崩溃或数据丢失的问题。

 ---
t0 级别（严重 - 会导致崩溃或数据丢失）

Bug #1: Bitmap 内存泄漏 ✅ 已修复 (2026-05-15)

文件: app/src/main/java/com/xz/wallflip/domain/wallpaper/WallpaperSetter.kt
位置: 第 25-41 行（setWallpaper）、第 43-68 行（setWallpaperToBoth）
关联文件: app/src/main/java/com/xz/wallflip/domain/wallpaper/WallpaperRenderer.kt

问题:
- loadBitmap() 返回的 Bitmap 从不调用 recycle()
- WallpaperRenderer.renderBitmap() 创建的中间 Bitmap（output、blurred、adjusted）也不回收
- 每次换壁纸都会累积内存泄漏，最终导致 OOM

修复方案:
1. 在 setWallpaper() 和 setWallpaperToBoth() 中添加 try-finally 块，确保 bitmap 被回收
2. 修改 WallpaperRenderer.renderBitmap() 返回新 Bitmap 前回收中间 Bitmap
3. 修改 applyBlur() 和 applyBrightness() 明确返回新 Bitmap 或原 Bitmap，调用者负责回收

代码示例:
// WallpaperSetter.kt
suspend fun setWallpaper(source: WallpaperSource): Result<Unit> = withContext(Dispatchers.IO) {
var bitmap: Bitmap? = null
try {
if (source == getLastSetSource(KEY_LAST_SYSTEM_SOURCE)) {
return@withContext Result.success(Unit)
}
bitmap = loadBitmap(source)
wallpaperManager.setBitmap(bitmap)
saveLastSource(KEY_LAST_SYSTEM_SOURCE, source)
Result.success(Unit)
} catch (e: Exception) {
Result.failure(e)
} finally {
bitmap?.recycle()  // 关键：确保回收
}
}

 ---
Bug #2: SunriseCalculator 域验证缺失 ✅ 已修复 (2026-05-15)

文件: app/src/main/java/com/xz/wallflip/data/sunrise/SunriseCalculator.kt
位置: 第 48-53 行

问题:
- acos() 函数要求输入在 [-1, 1] 范围内
- 在极地地区（纬度 > 66.5°）的极昼/极夜期间，计算结果会超出范围
- 导致 NaN 或抛出异常，应用崩溃

修复方案:
1. 在调用 acos() 前计算参数值
2. 使用 coerceIn(-1.0, 1.0) 限制范围
3. 对于超出范围的情况，返回特殊的 SunTimes（极昼返回 00:00-23:59，极夜返回 12:00-12:00）
4. 修改返回类型为 SunTimes?，无效输入返回 null

代码示例:
fun calculate(date: LocalDate, latitude: Double, longitude: Double): SunTimes? {
if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
return null
}

     // ... 现有计算逻辑 ...

     val cosHourAngle = (cos(Math.toRadians(zenith)) -
                         sin(Math.toRadians(latitude)) * sin(Math.toRadians(sunDeclination))) /
                        (cos(Math.toRadians(latitude)) * cos(Math.toRadians(sunDeclination)))

     // 域验证
     if (cosHourAngle < -1.0 || cosHourAngle > 1.0) {
         return if (cosHourAngle < -1.0) {
             SunTimes(LocalTime.of(0, 0), LocalTime.of(23, 59))  // 极昼
         } else {
             SunTimes(LocalTime.of(12, 0), LocalTime.of(12, 0))  // 极夜
         }
     }

     val hourAngle = Math.toDegrees(acos(cosHourAngle))
     // ... 其余逻辑 ...
}

调用方修改: WallpaperScheduler.scheduleDayNightMode() 需要处理 null 返回值

 ---
Bug #3: WallpaperScheduler 重复闹钟注册 ✅ 已修复 (2026-05-15)

文件: app/src/main/java/com/xz/wallflip/domain/scheduler/WallpaperScheduler.kt
位置: 第 33-51 行

问题:
- scheduleRule() 被调用时不先取消旧闹钟
- 只有在 rule.enabled == false 时才调用 cancelRule()
- 多次调度同一规则会累积多个 PendingIntent，导致壁纸被重复设置

修复方案:
在 scheduleRule() 开头无条件调用 cancelRule(rule)，确保旧闹钟被清理

代码示例:
suspend fun scheduleRule(rule: WallpaperRule, applyImmediately: Boolean = true): Boolean {
// 关键：先取消旧闹钟
cancelRule(rule)

     if (!rule.enabled) {
         return true
     }

     // ... 其余调度逻辑 ...
}

 ---
Bug #4: WallpaperSetter 字符串解析边界检查缺失 ✅ 已修复 (2026-05-15)

文件: app/src/main/java/com/xz/wallflip/domain/wallpaper/WallpaperSetter.kt
位置: 第 74-87 行（getLastSetSource）

问题:
- parts[1] 访问前未检查 parts.size >= 2
- 虽然第 77 行有检查，但在 when 分支中仍然直接访问 parts[1]
- 如果 SharedPreferences 数据损坏，会抛出 IndexOutOfBoundsException

修复方案:
使用 parts.getOrNull(1) 替代 parts[1]，并添加空值检查

代码示例:
private fun getLastSetSource(key: String): WallpaperSource? {
val raw = prefs.getString(key, null) ?: return null
val parts = raw.split("|", limit = 6)

     if (parts.size < 2) {
         Log.w(TAG, "getLastSetSource: invalid format")
         return null
     }

     return when (parts[0]) {
         "local" -> parts.getOrNull(1)?.let { WallpaperSource.LocalImage(Uri.parse(it)) }
         "url" -> parts.getOrNull(1)?.let { WallpaperSource.NetworkImage(it) }
         "color" -> parts.getOrNull(1)?.toIntOrNull()?.let { WallpaperSource.SolidColor(it) }
         else -> null
     }
}

 ---
t1 级别（高优先级 - 影响核心功能）

Bug #5: HomeViewModel 竞态条件 ✅ 已修复 (2026-05-15)

文件: app/src/main/java/com/xz/wallflip/ui/home/HomeViewModel.kt
位置: 第 47-66 行（toggleRuleEnabled）

问题:
- toggleRuleEnabled() 读取 _rules.value（快照），但在 enableRuleExclusively() 和 forEach 之间，数据库可能已更新
- 导致取消错误的闹钟或遗漏某些闹钟

修复方案:
从数据库重新查询最新规则列表，而不是使用 _rules.value

代码示例:
fun toggleRuleEnabled(rule: WallpaperRule) {
viewModelScope.launch {
if (!rule.enabled) {
val currentRules = repository.getAllRulesOnce()  // 从数据库读取
repository.enableRuleExclusively(rule.id)

             currentRules.forEach { existingRule ->
                 if (existingRule.id != rule.id && existingRule.enabled) {
                     scheduler.cancelRule(existingRule)
                 }
             }

             scheduler.scheduleRule(rule.copy(enabled = true), applyImmediately = true)
         } else {
             repository.updateRule(rule.copy(enabled = false))
             scheduler.cancelRule(rule)
         }
     }
}

 ---
Bug #6 & #7: RuleEditorViewModel 状态不一致 ✅ 已修复 (2026-05-15)

文件: app/src/main/java/com/xz/wallflip/ui/editor/RuleEditorViewModel.kt
位置: 第 157-167 行（新建规则）、第 197-216 行（编辑规则）

问题:
- previouslyEnabledRules 在 insertRule() 和 enableRuleExclusively() 之间可能过期
- 多线程场景下可能取消错误的闹钟

修复方案:
在 RuleDao 中添加事务方法 insertRuleAndEnableExclusively() 和 updateRuleAndEnableExclusively()，原子性地完成操作并返回被禁用的规则列表

新增方法:
// RuleDao.kt
@Transaction
open suspend fun insertRuleAndEnableExclusively(rule: RuleEntity): List<RuleEntity> {
val previouslyEnabled = getEnabledRules()
val newId = insertRule(rule)
enableRuleExclusively(newId)
return previouslyEnabled
}

@Transaction
open suspend fun updateRuleAndEnableExclusively(rule: RuleEntity): List<RuleEntity> {
val previouslyEnabled = getEnabledRules().filter { it.id != rule.id }
updateRule(rule)
enableRuleExclusively(rule.id)
return previouslyEnabled
}

 ---
Bug #8 & #9: ScreenOffReceiver 和 ConfigurationChangeReceiver 双重检查锁定缺陷 ✅ 已修复 (2026-05-15)

文件:
- app/src/main/java/com/xz/wallflip/domain/scheduler/ScreenOffReceiver.kt (第 94-116 行)
- app/src/main/java/com/xz/wallflip/domain/scheduler/ConfigurationChangeReceiver.kt (第 35-46 行)

问题:
- 双重检查锁定（DCL）模式有缺陷
- @Volatile 不能保证 registerReceiver() 的可见性
- 可能注册多个 receiver 实例，导致内存泄漏

修复方案:
移除双重检查锁定，将所有检查和注册逻辑放在 synchronized 块内，unregister 也使用 synchronized 保护
使用 AtomicReference 替代 @Volatile Boolean，并将所有检查和注册逻辑放在 synchronized 块内

代码示例:
companion object {
private val instance = AtomicReference<ScreenOffReceiver?>(null)

     fun register(context: Context): ScreenOffReceiver? {
         val existing = instance.get()
         if (existing != null) return null

         return synchronized(ScreenOffReceiver::class.java) {
             val current = instance.get()
             if (current != null) return@synchronized null

             val receiver = ScreenOffReceiver()
             context.applicationContext.registerReceiver(receiver, IntentFilter(...))
             instance.set(receiver)
             receiver
         }
     }
}

 ---
Bug #10: RuleEditorScreen 时间选择器状态管理错误 ✅ 已修复 (2026-05-15)

文件: app/src/main/java/com/xz/wallflip/ui/editor/RuleEditorScreen.kt
位置: 第 322-323 行

问题:
- hourState 和 minuteState 使用 remember，不随 fixedTime 更新
- 用户编辑规则时看到过期的时间值

修复方案:
添加 LaunchedEffect(fixedTime) 同步状态

代码示例:
val hourState = remember { mutableIntStateOf(fixedTime.hour) }
val minuteState = remember { mutableIntStateOf(fixedTime.minute) }

LaunchedEffect(fixedTime) {
hourState.intValue = fixedTime.hour
minuteState.intValue = fixedTime.minute
}

 ---
Bug #11: PendingIntent 请求码冲突 ✅ 已修复 (2026-05-15)

文件: app/src/main/java/com/xz/wallflip/domain/scheduler/WallpaperScheduler.kt
位置: 第 104-120 行、第 193-238 行

问题:
- 使用 rule.id.toInt() 和 rule.id.toInt() + 100000 作为请求码
- 如果规则 ID 相差 100000（如 ID=1 和 ID=100001），会冲突

修复方案:
使用不同的基数避免冲突，REQUEST_CODE_DAY_BASE = 0，REQUEST_CODE_NIGHT_BASE = 1_000_000_000

代码示例:
companion object {
private const val REQUEST_CODE_DAY_BASE = 0
private const val REQUEST_CODE_NIGHT_BASE = 1_000_000_000

     private fun getDayRequestCode(ruleId: Long): Int {
         return (REQUEST_CODE_DAY_BASE + (ruleId % 1_000_000_000)).toInt()
     }

     private fun getNightRequestCode(ruleId: Long): Int {
         return (REQUEST_CODE_NIGHT_BASE + (ruleId % 1_000_000_000)).toInt()
     }
}

 ---
Bug #12: ScreenOffReceiver goAsync() 超时风险 ✅ 已修复 (2026-05-15)

文件: app/src/main/java/com/xz/wallflip/domain/scheduler/ScreenOffReceiver.kt
位置: 第 32-73 行

问题:
- BroadcastReceiver 有 10 秒超时限制
- 数据库查询 + WorkManager 调度可能超时，导致 ANR

修复方案:
使用 withTimeout(8000L) 限制操作时间，留 2 秒缓冲

代码示例:
private fun handleScreenOff(context: Context) {
val pendingResult = goAsync()
CoroutineScope(Dispatchers.IO).launch {
try {
withTimeout(8000L) {
// ... 数据库操作 ...
}
} catch (e: TimeoutCancellationException) {
Log.e(TAG, "handleScreenOff: timeout", e)
} finally {
pendingResult.finish()
}
}
}

 ---
Bug #13: 位置权限后台使用风险 ✅ 已修复 (2026-05-15)

文件: app/src/main/java/com/xz/wallflip/domain/scheduler/WallpaperScheduler.kt
位置: 第 164-170 行（scheduleDayNightMode）

问题:
- 后台 Worker 中调用 LocationHelper.getCurrentLocation()
- 如果用户只授予"使用时允许"权限，后台获取位置会失败

修复方案:
在 LocationHelper 中添加后台位置权限检查，如果没有后台权限则只使用缓存位置，不尝试获取新位置

 ---
t2 级别（中优先级 - 影响用户体验）

Bug #14: MainActivity Context 持有问题

文件: app/src/main/java/com/xz/wallflip/MainActivity.kt
位置: 第 38-49 行

问题: 在 onCreate() 中创建 RuleRepository 和 WallpaperScheduler，配置变更时可能导致内存泄漏

修复方案: 使用 ViewModel 或 Application 级别的单例管理这些依赖

 ---
Bug #15: WallpaperScheduler 多次创建实例

文件: app/src/main/java/com/xz/wallflip/domain/scheduler/WallpaperScheduler.kt
位置: 多处（Worker、Receiver 中）

问题: 每次调用都创建新的 AppDatabase 和 RuleRepository 实例

修复方案: 使用依赖注入或单例模式

 ---
Bug #16: RuleDao 事务性能问题

文件: app/src/main/java/com/xz/wallflip/data/local/RuleDao.kt
位置: 第 32-35 行（updateRules）

问题: 逐个更新规则，事务持续时间长，可能阻塞其他操作

修复方案: 使用批量更新 SQL 语句

 ---
Bug #17-25: 其他中优先级问题

- WallpaperDualCropViewModel 状态同步问题
- SunriseCalculator 时间边界处理
- 网络图片加载无超时配置
- SunriseCalculator 时区处理
- WallpaperScheduler 空值检查
- RuleEditorScreen/SettingsScreen 缺少 rememberSaveable
- ImageHelper URI 路径解析不安全
- LocationHelper 权限检查降级处理
- SCHEDULE_EXACT_ALARM 权限处理不完整

 ---
t3 级别（低优先级 - 边缘情况或优化）

Bug #26-33: 低优先级问题

- HomeViewModel Flow 收集优化
- ScreenOffReceiver Receiver 注册泄漏
- WallpaperSetter 重复源检查逻辑
- HomeScreen LaunchedEffect 副作用泄漏
- RuleEditorViewModel 规则名称长度验证
- WallpaperSetter 网络图片 URL 验证
- SettingsScreen 权限入口不一致
- WallpaperDualCropEditor URI 有效性检查

 ---
修复优先级顺序

第一阶段（立即修复）

1. Bug #2: SunriseCalculator 域验证（防止崩溃）
2. Bug #1: Bitmap 内存泄漏（防止 OOM）
3. Bug #3: 重复闹钟注册（核心功能）
4. Bug #4: 字符串解析边界检查（防止崩溃）

第二阶段（本周内）

5. Bug #5-7: ViewModel 竞态条件（数据一致性）
6. Bug #8-9: Receiver 双重检查锁定（内存泄漏）
7. Bug #10: 时间选择器状态管理（用户体验）
8. Bug #11-13: 调度相关问题（核心功能）

第三阶段（下周）

9. Bug #14-25: 中优先级问题（性能和体验优化）

第四阶段（后续迭代）

10. Bug #26-33: 低优先级问题（边缘情况处理）

 ---
关键文件清单

需要修改的核心文件:
- app/src/main/java/com/xz/wallflip/domain/wallpaper/WallpaperSetter.kt
- app/src/main/java/com/xz/wallflip/domain/wallpaper/WallpaperRenderer.kt
- app/src/main/java/com/xz/wallflip/data/sunrise/SunriseCalculator.kt
- app/src/main/java/com/xz/wallflip/domain/scheduler/WallpaperScheduler.kt
- app/src/main/java/com/xz/wallflip/ui/home/HomeViewModel.kt
- app/src/main/java/com/xz/wallflip/ui/editor/RuleEditorViewModel.kt
- app/src/main/java/com/xz/wallflip/ui/editor/RuleEditorScreen.kt
- app/src/main/java/com/xz/wallflip/data/local/RuleDao.kt
- app/src/main/java/com/xz/wallflip/domain/scheduler/ScreenOffReceiver.kt
- app/src/main/java/com/xz/wallflip/domain/scheduler/ConfigurationChangeReceiver.kt

 ---
测试验证方法

t0 级别测试

1. Bitmap 泄漏: 使用 Android Profiler 监控内存，连续切换壁纸 20 次，观察内存是否持续增长
2. SunriseCalculator: 单元测试极地坐标（90°N, -90°N）和边界情况（66.5°N）
3. 重复闹钟: 使用 adb shell dumpsys alarm 查看注册的闹钟数量
4. 字符串解析: 单元测试空字符串、单字段、损坏数据

t1 级别测试

5. 竞态条件: 快速连续点击多个规则的开关，验证闹钟状态
6. 双重检查锁定: 多次调用 register()，使用 LeakCanary 检测泄漏
7. 时间选择器: 创建规则后重新编辑，验证时间显示正确
8. PendingIntent 冲突: 创建 ID 相差 100000 的规则，验证闹钟独立
9. goAsync 超时: 模拟慢速数据库操作，验证不会 ANR

集成测试

- 完整的换壁纸流程：创建规则 → 启用 → 等待触发 → 验证壁纸已更换
- 日出日落模式：在不同纬度测试（赤道、温带、极地）
- 锁屏换壁纸：熄屏 → 等待延迟 → 点亮屏幕 → 验证锁屏壁纸

 ---
风险评估

高风险修改:
- Bitmap 回收逻辑：需要确保不会过早回收仍在使用的 Bitmap
- SunriseCalculator 返回类型改为可空：需要修改所有调用方
- RuleDao 事务方法：需要确保原子性和数据一致性

低风险修改:
- 字符串解析边界检查：纯防御性代码
- LaunchedEffect 同步状态：不改变业务逻辑
- PendingIntent 请求码：只是数值计算方式变化

建议:
1. 优先修复低风险的 t0 级别 bug（#2、#4）
2. 为高风险修改编写完整的单元测试和集成测试
3. 在测试设备上验证后再发布到生产环境
4. 考虑分批发布，先修复 t0 和部分 t1，观察稳定性后再继续