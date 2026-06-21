package com.xz.wallflip.ui.demo

/** Demo 页内部的本地导航目标（不污染全局 Screen 路由）。第二批的 LockScreen/ControlCenter 暂未列入。 */
enum class LiquidDemoDestination(val title: String) {
    Buttons("Buttons · 液态按钮"),
    Toggle("Toggle · 阻尼开关"),
    Slider("Slider · 玻璃滑块"),
    BottomTabs("Bottom Tabs · 拖拽切换"),
    Dialog("Dialog · 玻璃对话框"),
    ProgressiveBlur("Progressive Blur · 渐进模糊"),
    Magnifier("Magnifier · 玻璃放大镜"),
    GlassPlayground("Glass Playground · 参数调试"),
    AdaptiveLuminance("Adaptive Luminance · 自适应明暗"),
    ScrollContainer("Scroll Container · 滚动折射"),
    LazyScrollContainer("Lazy Scroll · 懒加载折射"),
}
