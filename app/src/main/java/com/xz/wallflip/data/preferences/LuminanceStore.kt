package com.xz.wallflip.data.preferences

import android.content.Context
import java.util.concurrent.ConcurrentHashMap

/**
 * 卡片/裁切区域自适应亮度的持久化缓存。
 *
 * 解决「进页瞬间文字/图标先白后黑」闪烁：亮度需异步解码 bitmap 计算，
 * 纯内存缓存杀后台即失效，cold-start 必然重算 → 闪。
 * 本 store 把亮度值落到 SharedPreferences，并在 App 启动时同步载入内存镜像，
 * 进页首帧即可同步命中 → 色彩直接正确，无论是否杀过后台。
 *
 * 存「原始区域亮度」（不含 brightness 后置叠加），读取方自行叠加 brightness 再比阈值。
 */
object LuminanceStore {
    private const val PREFS_NAME = "wallflip_luminance"

    private val memory = ConcurrentHashMap<String, Float>()
    @Volatile private var prefs: android.content.SharedPreferences? = null

    /** 在 Application.onCreate 调用：同步载入磁盘缓存到内存镜像。 */
    fun init(context: Context) {
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = p
        for ((k, v) in p.all) {
            if (v is Float) memory[k] = v
        }
    }

    /** 同步读取缓存亮度；未命中返回 null。 */
    fun get(key: String?): Float? = key?.let { memory[it] }

    /** 写入亮度并异步落盘。 */
    fun put(key: String?, value: Float) {
        if (key == null) return
        memory[key] = value
        prefs?.edit()?.putFloat(key, value)?.apply()
    }
}
