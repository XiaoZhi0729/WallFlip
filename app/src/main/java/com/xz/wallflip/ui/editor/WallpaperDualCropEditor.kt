package com.xz.wallflip.ui.editor

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import com.xz.wallflip.navigation.transition.NavItemAppearance
import com.xz.wallflip.navigation.ui.LocalCurrentNavTransition
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.xz.wallflip.R
import com.xz.wallflip.data.model.WallpaperMode
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.data.model.WallpaperTransform
import com.xz.wallflip.data.preferences.LuminanceStore
import com.xz.wallflip.domain.livewallpaper.LivePhotoDecoder
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.ui.theme.WallFlipTheme
import com.xz.wallflip.ui.components.WallFlipDialog
import com.xz.wallflip.ui.components.rememberDialogState
import com.xz.wallflip.ui.components.DialogItemData
import com.xz.wallflip.ui.components.showDialog
import com.xz.wallflip.ui.components.liquid.LiquidButton
import com.kyant.backdrop.backdrops.layerBackdrop as kyantLayerBackdrop
import com.xz.wallflip.util.ImageHelper
import android.widget.Toast
import com.xz.wallflip.data.model.SlowMotionMode
import com.xz.wallflip.domain.livewallpaper.SlowMotionProcessor
import com.xz.wallflip.util.VideoTrimmer
import com.xz.wallflip.util.MotionPhotoExtractor
import com.xz.wallflip.navigation.ui.rememberDeviceCornerRadiusPx
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Album
import top.yukonga.miuix.kmp.icon.extended.Photos
import top.yukonga.miuix.kmp.icon.extended.Reset
import top.yukonga.miuix.kmp.shapes.AbsoluteSmoothUnevenRoundedCornerShape
import top.yukonga.miuix.kmp.shapes.LocalSmoothRounding
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixCapsuleShape
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.layout.BottomSheetDefaults
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.shader.isRenderEffectSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.FilterQuality
import coil3.request.ImageRequest
import androidx.compose.foundation.layout.Spacer
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
private const val MinWallpaperScale = 1f
private const val MaxWallpaperScale = 5f
private const val MaxScaleOvershoot = 0.5f
private const val MaxOffsetOvershoot = 0.18f
private const val MinBrightness = -0.5f
private const val MaxBrightness = 0.5f
private const val TabletPreviewWidthFraction = 0.72f
private const val LandscapePreviewWidthFraction = 0.7f
private val TabletPreviewOffsetAdjustment = 0.dp
private val PreviewOffsetWithSheet = (-60).dp
private val PreviewOffsetNormal = 10.dp
private val PreviewRaiseOffset = (-20).dp
private val BottomButtonDiameter = 53.dp
private val BottomButtonIconSize = 26.dp
private val BlurLevels = listOf(0f, 6f, 12f, 18f, 24f)
private val FollowLockButtonSize = 53.dp
private val SelectedButtonOuterSize = 59.dp
private val SelectedBorderColor = Color(0xFF3382FF)
private val PageIndicatorWidth = 6.dp
private val PageIndicatorHeight = 72.dp
// 指示器可视竖条仅 6dp 宽，触摸目标太窄，手指容易落到旁边的 Pager 上。
// 用一个更宽的透明触摸区包住竖条，既好按又能拦截穿透。
private val PageIndicatorTouchWidth = 44.dp

/**
 * 单击预览卡片后请求全屏放大所需的数据。
 * - sourceRect：卡片在 root 坐标系下的真实矩形（px），覆盖层据此从卡片位置放大到全屏
 * - sourceCornerPx：卡片当前圆角（px），动画起点圆角
 * - imageWidth/imageHeight：图片真实尺寸，作为覆盖层 imageSize 首帧种子，避免异步加载前 baseScale 退化导致「闪一下」
 * - livePhoto* / iconTint：实况信息，覆盖层据此渲染并播放视频、显示自适应图标
 */
private data class FullscreenPreviewRequest(
    val uri: Uri?,
    val transform: WallpaperTransform,
    val sourceRect: androidx.compose.ui.geometry.Rect,
    val sourceCornerPx: Float,
    val imageWidth: Int,
    val imageHeight: Int,
    val livePhotoVideoFileName: String?,
    val livePhotoEnabled: Boolean,
    val isVideoWallpaper: Boolean,
    val iconTint: Color,
    // 顶部「双指滑动」提示文字颜色快照（顶部中心区域亮度决定，与右下角 iconTint 独立）。
    // 覆盖层顶部文字必须用本字段而非 iconTint，否则顶部亮/底部暗的图退场时会闪白。
    val textTint: Color,
    val wasPlaying: Boolean,
    // 卡片点击瞬间的播放进度（微秒）；全屏 player seek 到此位置起播，实现帧级连续
    val startPositionUs: Long = 0L,
    // 卡片点击瞬间抓取的当前帧位图，作为全屏打底图（替代尾帧截图，消除切换闪烁）
    val coverBitmap: android.graphics.Bitmap? = null
)

/**
 * 全屏放大覆盖层（自包含，不依赖 nav）。
 *
 * 设计要点（解决 shared-element 机制的不一致问题）：
 * - 真实 layout 尺寸动画：每帧把容器测量成插值后的真实像素尺寸，内部 [ElasticWallpaperImage]
 *   据此重算 baseScale，全程裁切正确，打开/返回对称一致。
 * - 同源渲染：与预览卡片用同一个 [ElasticWallpaperImage] + [VideoSurfaceLayer]，照片裁切、亮度、模糊、视频天然一致。
 * - 单一 G2 平滑形状：圆角半径从卡片 28dp 连续插值到设备屏幕圆角，曲率与数值都连续无跳变。
 * - chrome 渐隐：进度同步给父级，卡片内的提示文字/实况图标随进度渐隐渐显（而非被瞬间盖住/露出）。
 */
@Composable
private fun FullscreenPreviewOverlay(
    request: FullscreenPreviewRequest,
    screenWidthPx: Int,
    screenHeightPx: Int,
    onProgress: (Float) -> Unit,
    onDismissed: () -> Unit,
    onDismissStart: () -> Unit = {},
    dismissSignal: Int = 0,
) {
    val density = LocalDensity.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val smoothRounding = LocalSmoothRounding.current
    val deviceCornerPx = rememberDeviceCornerRadiusPx()

    // 0 = 卡片原始矩形，1 = 全屏
    val progress = remember { Animatable(0f) }
    var dismissing by remember { mutableStateOf(false) }

    // 同步进度给父级，使卡片 chrome 随进度渐隐渐显
    LaunchedEffect(progress.value) {
        onProgress(progress.value)
    }

    // 首帧种子尺寸，避免异步加载前 baseScale 退化
    val seedSize = if (request.imageWidth > 0 && request.imageHeight > 0) {
        IntSize(request.imageWidth, request.imageHeight)
    } else IntSize.Zero
    val imageSize by produceState(seedSize, request.uri) {
        val loaded = withContext(Dispatchers.IO) { loadImageSize(context, request.uri) }
        if (loaded.width > 0 && loaded.height > 0) value = loaded
    }

    // 先快后慢的强减速曲线（emphasized decelerate），慢尾巴明显
    val emphasizedDecelerate = remember {
        androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    }

    fun dismiss() {
        if (dismissing) return
        dismissing = true
        onDismissStart()
        scope.launch {
            progress.animateTo(0f, tween(durationMillis = 420, easing = emphasizedDecelerate))
            onProgress(0f)
            onDismissed()
        }
    }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 420, easing = emphasizedDecelerate))
    }

    BackHandler { dismiss() }

    // 外部触发关闭（如顶部「退出」按钮）：signal 自增即收起全屏
    LaunchedEffect(dismissSignal) {
        if (dismissSignal > 0) dismiss()
    }

    val src = request.sourceRect
    val fullW = screenWidthPx.toFloat().coerceAtLeast(1f)
    val fullH = screenHeightPx.toFloat().coerceAtLeast(1f)

    Box(modifier = Modifier.fillMaxSize()) {
        // 黑色背景随放大淡入
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value }
                .background(Color.Black)
        )

        val dragAccum = remember { mutableFloatStateOf(0f) }

        // 放大/缩小动画：容器固定全屏尺寸，纯用 graphicsLayer scale+translate 做形变。
        // 这样内部视频 TextureView 始终按全屏渲染（GL viewport 永不 resize），
        // 动画是 GPU 合成器对"已渲染帧"的平滑缩放，与视频帧率无关 → 全程播放、永不吞边掉帧。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progress.value
                    val sX = (src.width / fullW)
                    val sY = (src.height / fullH)
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                    scaleX = sX + (1f - sX) * p
                    scaleY = sY + (1f - sY) * p
                    translationX = src.left * (1f - p)
                    translationY = src.top * (1f - p)
                    // 圆角：视觉圆角在 lerp(sourceCorner, deviceCorner)，局部需除以缩放抵消
                    val visualCorner = request.sourceCornerPx + (deviceCornerPx - request.sourceCornerPx) * p
                    val localCorner = (visualCorner / (sX + (1f - sX) * p)).coerceAtLeast(0f)
                    val cornerDp = with(density) { localCorner.toDp() }
                    shape = if (smoothRounding) {
                        AbsoluteSmoothUnevenRoundedCornerShape(
                            topLeft = cornerDp, topRight = cornerDp,
                            bottomLeft = cornerDp, bottomRight = cornerDp
                        )
                    } else {
                        AbsoluteRoundedCornerShape(cornerDp)
                    }
                    clip = true
                }
                .background(Color.Black)
                // 下滑关闭
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { dragAccum.floatValue = 0f },
                        onDragCancel = { dragAccum.floatValue = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            dragAccum.floatValue += dragAmount
                            if (dragAccum.floatValue > 120f) dismiss()
                        }
                    )
                }
                // 单击关闭
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { dismiss() })
                }
        ) {
            // 静态定格帧：纯图片壁纸放大用壁纸图打底；视频壁纸的打底（卡片当前帧）移到
            // VideoSurfaceLayer 内部，与视频 TextureView 共用同一几何容器，避免切换错位闪烁。
            if (request.coverBitmap == null && request.uri != null) {
                ElasticWallpaperImage(
                    model = request.uri,
                    transform = request.transform,
                    imageSize = imageSize
                )
            }

            // 视频层：固定全屏渲染（GL viewport 不变），随上层 graphicsLayer 一起被缩放。
            // 打开瞬间首帧未到的 ~130ms 由内部 cover 打底，首帧到了切到视频；
            // 之后纯 graphicsLayer 缩放，打开/关闭动画全程播放、零吞边、零掉帧。
            val overlayVideoFile = remember(request.livePhotoVideoFileName) {
                request.livePhotoVideoFileName?.let { File(context.filesDir, "live_photos/$it") }?.takeIf { it.exists() }
            }
            if (request.wasPlaying && overlayVideoFile != null) {
                VideoSurfaceLayer(
                    videoFile = overlayVideoFile,
                    transform = request.transform,
                    onCompleted = { },
                    startPositionUs = request.startPositionUs,
                    coverBitmap = request.coverBitmap,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // chrome（双指提示文字 + 实况图标）：屏幕级 UI，不随视频内容缩放（保持原字号），
        // 但位置随动画从卡片矩形插值到全屏，并按进度渐隐渐显。
        // 用 layout{} 只插值位置/尺寸（不 graphicsLayer 缩放），chrome 很轻量无 GL 滞后。
        Box(
            modifier = Modifier
                .layout { measurable, _ ->
                    val p = progress.value
                    val w = (src.width + (fullW - src.width) * p).roundToInt().coerceAtLeast(1)
                    val h = (src.height + (fullH - src.height) * p).roundToInt().coerceAtLeast(1)
                    val x = (src.left + (0f - src.left) * p).roundToInt()
                    val y = (src.top + (0f - src.top) * p).roundToInt()
                    val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(w, h))
                    layout(placeable.width, placeable.height) { placeable.place(x, y) }
                }
        ) {
            Text(
                text = "双指滑动以缩放平移",
                style = MiuixTheme.textStyles.body2.copy(
                    fontSize = 13.sp,
                    color = request.textTint
                ),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
                    .graphicsLayer { alpha = ((0.4f - progress.value) / 0.4f).coerceIn(0f, 1f) }
            )

            if (request.livePhotoVideoFileName != null) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(
                        id = if (request.livePhotoEnabled) R.drawable.live_photo else R.drawable.live_photo_off
                    ),
                    contentDescription = if (request.livePhotoEnabled) "关闭实况" else "开启实况",
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .size(24.dp)
                        .graphicsLayer { alpha = ((0.4f - progress.value) / 0.4f).coerceIn(0f, 1f) },
                    colorFilter = ColorFilter.tint(request.iconTint)
                )
            }
        }
    }
}

@Composable
fun WallpaperDualCropEditor(
    nav: NavPath<com.xz.wallflip.navigation.Screen>,
    dayViewModel: WallpaperDualCropViewModel,
    nightViewModel: WallpaperDualCropViewModel,
    initialMode: WallpaperMode,
    initialPage: Int,
    ruleId: Long?,
    sharedKey: String?
) {
    WallFlipTheme(darkTheme = true) {
        Scaffold {
        val view = LocalView.current
        val density = LocalDensity.current
        val statusBarTopDp = remember {
            val insets = ViewCompat.getRootWindowInsets(view)
            val topPx = insets?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars())?.top ?: 0
            with(density) { topPx.toDp() }
        }
        val navTransition = LocalCurrentNavTransition.current
        DisposableEffect(Unit) {
            val activity = view.context as Activity
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            onDispose {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        LaunchedEffect(navTransition) {
            val activity = view.context as Activity
            val controller = WindowCompat.getInsetsController(activity.window, view)
            if (navTransition == null) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
                return@LaunchedEffect
            }
            snapshotFlow { navTransition.appearance }
                .collect { appearance ->
                    when (appearance) {
                        NavItemAppearance.Entered -> controller.hide(WindowInsetsCompat.Type.systemBars())
                        NavItemAppearance.Exiting -> controller.show(WindowInsetsCompat.Type.systemBars())
                        else -> {}
                    }
                }
        }
        val dayLockState by dayViewModel.lockEditState.collectAsState()
        val dayDesktopState by dayViewModel.desktopEditState.collectAsState()
        val nightLockState by nightViewModel.lockEditState.collectAsState()
        val nightDesktopState by nightViewModel.desktopEditState.collectAsState()

        val unsavedDialog = rememberDialogState()
        var triggerUnsavedDialog by remember { mutableStateOf(false) }

        val hasChanges = remember {
            derivedStateOf { dayViewModel.hasChanges() || nightViewModel.hasChanges() }
        }
        BackHandler(enabled = hasChanges.value) {
            triggerUnsavedDialog = true
        }
        var videoImportDialogMounted by remember { mutableStateOf(false) }
        var showVideoImportDialog by remember { mutableStateOf(false) }
        var videoImportProgress by remember { mutableFloatStateOf(0f) }
        var videoImportJob by remember { mutableStateOf<Job?>(null) }
        // 跨作用域共享的取消标志：取消按钮 / 新导入开始时置 true，处理循环据此及时跳出。
        // 用 AtomicBoolean 而非局部 var，使对话框取消按钮能真正联动到后台处理任务。
        val videoImportCancelled = remember { AtomicBoolean(false) }

        var currentMode by remember { mutableStateOf(initialMode) }
        var currentPage by remember { mutableIntStateOf(initialPage) }

        // 单击预览卡片后的全屏放大覆盖层请求；非 null 时在 root Box 顶层渲染覆盖层
        var expandRequest by remember { mutableStateOf<FullscreenPreviewRequest?>(null) }
        // 覆盖层放大进度（0=卡片原位，1=全屏），供卡片 chrome 随进度渐隐渐显
        var expandProgress by remember { mutableFloatStateOf(0f) }
        // 覆盖层是否正在收起：开始返回那一刻即 true，使左上按钮文字提前切回「取消」
        var expandDismissing by remember { mutableStateOf(false) }
        // 顶部「退出」按钮触发收起全屏：自增此信号通知覆盖层
        var expandDismissSignal by remember { mutableIntStateOf(0) }

        val dayPagerState = rememberPagerState(initialPage = initialPage) { 2 }
        val nightPagerState = rememberPagerState(initialPage = initialPage) { 2 }

        val verticalPagerState = rememberPagerState(
            initialPage = if (initialMode == WallpaperMode.DAY) 0 else 1,
            pageCount = { 2 }
        )
        val verticalPage = verticalPagerState.currentPage

        LaunchedEffect(verticalPage) {
            currentMode = if (verticalPage == 0) WallpaperMode.DAY else WallpaperMode.NIGHT
        }

        var visitedModes by remember { mutableStateOf(setOf(initialMode)) }
        LaunchedEffect(verticalPagerState.currentPage) {
            val mode = if (verticalPagerState.currentPage == 0) WallpaperMode.DAY else WallpaperMode.NIGHT
            visitedModes = visitedModes + mode
        }

        val scope = rememberCoroutineScope()

        // 锁屏/桌面在浅色↔深色间绑定：当前可见 mode 的 pager 停稳后，把页码同步给另一个 mode 的 pager。
        // 用 verticalPagerState.currentPage 判定"可见 mode"（而非异步更新的 currentMode），避免反向回灌成环。
        LaunchedEffect(dayPagerState.settledPage) {
            if (verticalPagerState.currentPage == 0 &&
                nightPagerState.currentPage != dayPagerState.settledPage
            ) {
                nightPagerState.scrollToPage(dayPagerState.settledPage)
            }
        }
        LaunchedEffect(nightPagerState.settledPage) {
            if (verticalPagerState.currentPage == 1 &&
                dayPagerState.currentPage != nightPagerState.settledPage
            ) {
                dayPagerState.scrollToPage(nightPagerState.settledPage)
            }
        }

        fun syncVisitedTopIsLock() {
            if (WallpaperMode.DAY in visitedModes) {
                dayViewModel.syncTopIsLockToParent(dayPagerState.currentPage == 0)
            }
            if (WallpaperMode.NIGHT in visitedModes) {
                nightViewModel.syncTopIsLockToParent(nightPagerState.currentPage == 0)
            }
            val finalVerticalPage = verticalPagerState.currentPage
            val finalMode = if (finalVerticalPage == 0) WallpaperMode.DAY else WallpaperMode.NIGHT
            val finalPager = if (finalMode == WallpaperMode.DAY) dayPagerState else nightPagerState
            val finalPage = finalPager.currentPage
            val id = ruleId?.toString() ?: "new"
            val modeStr = if (finalMode == WallpaperMode.DAY) "day" else "night"
            val pageStr = if (finalPage == 0) "lock" else "desktop"
            nav.updateTopSharedKey("wallpaper_picker_${modeStr}_${id}_${pageStr}")
        }

        val activeVm = if (currentMode == WallpaperMode.DAY) dayViewModel else nightViewModel
        val activePager = if (currentMode == WallpaperMode.DAY) dayPagerState else nightPagerState
        val lockState = if (currentMode == WallpaperMode.DAY) dayLockState else nightLockState
        val desktopState = if (currentMode == WallpaperMode.DAY) dayDesktopState else nightDesktopState

        val activePage = activePager.currentPage
        val currentState = if (activePage == 0) lockState else desktopState
        val hasWallpaper = currentState.previewUri != null

        val context = LocalContext.current
        val configuration = LocalConfiguration.current

        val isLargeScreen = configuration.smallestScreenWidthDp >= 600
        val isLandscapeWindow = configuration.screenWidthDp > configuration.screenHeightDp
        val cropTarget = remember(isLargeScreen, isLandscapeWindow) {
            if (isLargeScreen && isLandscapeWindow) {
                WallpaperCropTarget.Landscape
            } else {
                WallpaperCropTarget.Portrait
            }
        }
        val previewAspectRatio = remember(
            cropTarget, isLargeScreen,
            configuration.screenWidthDp, configuration.screenHeightDp
        ) {
            if (isLargeScreen) {
                val width = configuration.screenWidthDp.toFloat()
                val height = configuration.screenHeightDp.toFloat()
                if (width > 0f && height > 0f) width / height else 9f / 16f
            } else {
                9f / 19.5f
            }
        }
        val currentTransform = currentState.transformFor(cropTarget)
        val previewFrameWidthFraction = 1f
        val previewOffsetAdjustment = if (isLargeScreen) {
            TabletPreviewOffsetAdjustment
        } else {
            0.dp
        }

        var showEffectSheet by remember { mutableStateOf(false) }
        var showEffectSheetDelayed by remember { mutableStateOf(false) }
        val blurEnabled = remember { isRenderEffectSupported() }
        val sheetBackground = MiuixTheme.colorScheme.background
        val effectSheetBackdrop = rememberLayerBackdrop {
            drawRect(sheetBackground)
            drawContent()
        }
        // 顶部「取消/应用」毛玻璃按钮专用 backdrop：源节点只包壁纸 Pager。
        // 按钮是 Pager 的兄弟节点而非后代，读这个 backdrop 不会形成渲染树自引用
        // （否则在 HyperOS 原生 MiBackgroundBlurBlend 路径上递归到栈溢出 SIGSEGV）。
        // 顶部「取消/应用」+ 全屏「退出」液态玻璃按钮专用 backdrop：源节点只包壁纸 Pager。
        // 按钮是 Pager 的兄弟节点而非后代，读这个 backdrop 不会形成渲染树自引用。
        val liquidWallpaperBackdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
        // 全屏预览时按钮采样源：覆盖层本身的内容（而非被遮挡的 Pager）
        val liquidOverlayBackdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()

        LaunchedEffect(showEffectSheet) {
            if (showEffectSheet) {
                delay(180)
                showEffectSheetDelayed = true
            } else {
                showEffectSheetDelayed = false
            }
        }

        val elementAlpha by animateFloatAsState(
            targetValue = if (showEffectSheet) 0f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "elementAlpha"
        )
        val elementScale by animateFloatAsState(
            targetValue = if (showEffectSheet) 0.95f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessVeryLow
            ),
            label = "elementScale"
        )
        val panelAlpha by animateFloatAsState(
            targetValue = if (showEffectSheet) 0f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "editorControlAlpha"
        )
        val previewOffsetY by animateFloatAsState(
            targetValue = if (showEffectSheet) PreviewOffsetWithSheet.value else PreviewOffsetNormal.value,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "wallpaperPreviewOffsetY"
        )

        var screenWidthPx by remember { mutableIntStateOf(0) }
        var screenHeightPx by remember { mutableIntStateOf(0) }

        if (triggerUnsavedDialog) {
            triggerUnsavedDialog = false
            unsavedDialog.showDialog(
                title = "是否保存修改？",
                message = "当前壁纸编辑已发生更改，是否保存此操作？",
                items = listOf(
                    DialogItemData("不保存", isPrimary = false) {
                        syncVisitedTopIsLock()
                        scope.launch { delay(50); nav.pop() }
                    },
                    DialogItemData("保存") {
                        scope.launch {
                            dayViewModel.saveChanges(context, screenWidthPx, screenHeightPx)
                            nightViewModel.saveChanges(context, screenWidthPx, screenHeightPx)
                            syncVisitedTopIsLock()
                            delay(50)
                            nav.pop()
                        }
                    }
                )
            )
        }
        LaunchedEffect(activePager.currentPage) {
            currentPage = activePager.currentPage
        }

        fun importPickedMedia(
            uri: Uri,
            currentState: WallpaperDualCropViewModel.PageEditState,
            onImage: (Uri, String?, Int, Int) -> Unit,
            onVideo: (Uri, String, Int, Int) -> Unit
        ) {
            val mimeType = context.contentResolver.getType(uri)
            if (mimeType?.startsWith("video/") == true) {
                // 先停掉可能在跑的旧导入任务并复位取消标志，避免新旧任务并发写同一进度/抢占编解码资源
                videoImportJob?.cancel()
                videoImportCancelled.set(true)
                videoImportProgress = 0f
                videoImportDialogMounted = true
                showVideoImportDialog = true
                val job = scope.launch(Dispatchers.IO) {
                    videoImportCancelled.set(false)
                    val cancelled = { videoImportCancelled.get() }
                    val livePhotosDir = File(context.filesDir, "live_photos")
                    if (!livePhotosDir.exists()) livePhotosDir.mkdirs()

                    val durationMs = VideoTrimmer.getDurationMs(context, uri)
                    if (durationMs < 3000L) {
                        withContext(Dispatchers.Main) {
                            showVideoImportDialog = false
                            Toast.makeText(context, "视频时长不足 3 秒", Toast.LENGTH_SHORT).show()
                        }
                        return@launch
                    }

                    val videoFileName = "video_${System.currentTimeMillis()}.mp4"
                    val trimmedFile = File(livePhotosDir, videoFileName)
                    val tempFile = File(livePhotosDir, "tmp_${videoFileName}")

                    val trimOk = VideoTrimmer.trim(
                        context = context,
                        uri = uri,
                        outputFile = tempFile,
                        trimDurationMs = 3000L,
                        onProgress = { p ->
                            videoImportProgress = p * 0.1f
                        },
                        cancellationCheck = cancelled
                    )

                    if (!trimOk || cancelled()) {
                        tempFile.delete()
                        trimmedFile.delete()
                        withContext(Dispatchers.Main) { showVideoImportDialog = false }
                        return@launch
                    }

                    // 保留干净的 3s 裁剪源，供未来切换慢动作算法时重新处理
                    val srcFile = File(livePhotosDir, videoFileName.removeSuffix(".mp4") + "_src.mp4")
                    tempFile.renameTo(srcFile)
                    videoImportProgress = 0.1f

                    // 慢动作离线转码：源视频尾段 RIFE 光流插帧减速到定格，输出最终文件
                    val processOk = SlowMotionProcessor.process(
                        context = context,
                        srcFile = srcFile,
                        outFile = trimmedFile,
                        mode = SlowMotionMode.OPTICAL_FLOW,
                        onProgress = { p -> videoImportProgress = 0.1f + p * 0.85f },
                        cancellationCheck = cancelled
                    )

                    if (!processOk || cancelled()) {
                        srcFile.delete()
                        trimmedFile.delete()
                        withContext(Dispatchers.Main) { showVideoImportDialog = false }
                        return@launch
                    }
                    videoImportProgress = 0.95f

                    // 提取最后一帧
                    val lastFrameFileName = videoFileName.removeSuffix(".mp4") + ".jpg"
                    val lastFrameFile = File(livePhotosDir, lastFrameFileName)
                    val (imgW, imgH) = try {
                        android.media.MediaMetadataRetriever().use { retriever ->
                            retriever.setDataSource(trimmedFile.absolutePath)
                            val durStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                            val durMs = durStr?.toLongOrNull() ?: 3000L
                            val frameUs = (durMs - 100L).coerceAtLeast(0L) * 1000L
                            // getFrameAtTime 已按 rotation metadata 返回正立帧，不要再手动 postRotate（会二次旋转躺倒）
                            val bitmap = retriever.getFrameAtTime(frameUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST)
                            if (bitmap != null) {
                                java.io.FileOutputStream(lastFrameFile).use { out ->
                                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, out)
                                }
                                Pair(bitmap.width, bitmap.height)
                            } else {
                                Pair(0, 0)
                            }
                        }
                    } catch (_: Exception) {
                        Pair(0, 0)
                    }

                    videoImportProgress = 1f

                    withContext(Dispatchers.Main) {
                        showVideoImportDialog = false
                        if (!cancelled()) {
                            val frameUri = android.net.Uri.fromFile(lastFrameFile)
                            onVideo(frameUri, videoFileName, imgW, imgH)
                        }
                    }
                }
                videoImportJob = job
                return
            }
            // 实况（动态照片）：抽出内嵌视频 → 跑慢动作（方案 A：减速到定格）→ 提取定格帧 → 当作视频壁纸
            videoImportJob?.cancel()
            videoImportCancelled.set(true)
            videoImportProgress = 0f
            videoImportDialogMounted = true
            showVideoImportDialog = true
            val job = scope.launch(Dispatchers.IO) {
                videoImportCancelled.set(false)
                val cancelled = { videoImportCancelled.get() }
                val livePhotosDir = File(context.filesDir, "live_photos")
                if (!livePhotosDir.exists()) livePhotosDir.mkdirs()

                val savedUri = ImageHelper.copyImageToInternalStorage(context, uri) ?: uri
                val extractedName = MotionPhotoExtractor.extractVideo(context, savedUri)?.videoFileName
                currentState.livePhotoVideoFileName?.let { old ->
                    File(livePhotosDir, old).delete()
                }
                videoImportProgress = 0.1f

                if (cancelled()) {
                    extractedName?.let { File(livePhotosDir, it).delete() }
                    withContext(Dispatchers.Main) { showVideoImportDialog = false }
                    return@launch
                }

                // 静态图尺寸（用于普通图片回退）
                val (imgW, imgH) = try {
                    val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(savedUri)?.use {
                        android.graphics.BitmapFactory.decodeStream(it, null, opts)
                    }
                    Pair(opts.outWidth.coerceAtLeast(0), opts.outHeight.coerceAtLeast(0))
                } catch (_: Exception) {
                    Pair(0, 0)
                }

                // 没有内嵌视频 → 退化为普通静态图导入
                if (extractedName == null) {
                    withContext(Dispatchers.Main) {
                        showVideoImportDialog = false
                        if (!cancelled()) onImage(savedUri, null, imgW, imgH)
                    }
                    return@launch
                }

                // 抽出的内嵌视频作为慢动作源；慢动作输出写到新文件后替换
                val srcFile = File(livePhotosDir, extractedName)
                val slowFileName = "video_${System.currentTimeMillis()}.mp4"
                val slowFile = File(livePhotosDir, slowFileName)

                val processOk = SlowMotionProcessor.process(
                    context = context,
                    srcFile = srcFile,
                    outFile = slowFile,
                    mode = SlowMotionMode.OPTICAL_FLOW,
                    onProgress = { p -> videoImportProgress = 0.1f + p * 0.85f },
                    cancellationCheck = cancelled
                )

                if (cancelled()) {
                    srcFile.delete()
                    slowFile.delete()
                    withContext(Dispatchers.Main) { showVideoImportDialog = false }
                    return@launch
                }

                if (!processOk) {
                    // 慢动作失败 → 退回原始实况（内嵌视频原样循环播放）
                    slowFile.delete()
                    withContext(Dispatchers.Main) {
                        showVideoImportDialog = false
                        if (!cancelled()) onImage(savedUri, extractedName, imgW, imgH)
                    }
                    return@launch
                }

                // 慢动作成功：抽取源不再需要，保留慢动作产物
                srcFile.delete()
                videoImportProgress = 0.95f

                // 提取定格帧（慢动作产物的最后一帧）
                val lastFrameFile = File(livePhotosDir, slowFileName.removeSuffix(".mp4") + ".jpg")
                val (vW, vH) = try {
                    android.media.MediaMetadataRetriever().use { retriever ->
                        retriever.setDataSource(slowFile.absolutePath)
                        val durStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                        val durMs = durStr?.toLongOrNull() ?: 3000L
                        val frameUs = (durMs - 100L).coerceAtLeast(0L) * 1000L
                        val bitmap = retriever.getFrameAtTime(frameUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST)
                        if (bitmap != null) {
                            java.io.FileOutputStream(lastFrameFile).use { out ->
                                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, out)
                            }
                            Pair(bitmap.width, bitmap.height)
                        } else {
                            Pair(0, 0)
                        }
                    }
                } catch (_: Exception) {
                    Pair(0, 0)
                }

                videoImportProgress = 1f

                withContext(Dispatchers.Main) {
                    showVideoImportDialog = false
                    if (!cancelled()) {
                        val frameUri = android.net.Uri.fromFile(lastFrameFile)
                        onVideo(frameUri, slowFileName, vW, vH)
                    }
                }
            }
            videoImportJob = job
        }

        val dayLockPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            uri?.let {
                importPickedMedia(
                    uri = it,
                    currentState = dayViewModel.lockEditState.value,
                    onImage = { savedUri, videoFileName, imgW, imgH -> dayViewModel.replaceLockImage(savedUri, livePhotoVideoFileName = videoFileName, imageWidth = imgW, imageHeight = imgH) },
                    onVideo = { frameUri, videoFileName, imgW, imgH -> dayViewModel.replaceLockImage(frameUri, livePhotoVideoFileName = videoFileName, imageWidth = imgW, imageHeight = imgH, isVideoWallpaper = true) }
                )
            }
        }
        val dayDesktopPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            uri?.let {
                importPickedMedia(
                    uri = it,
                    currentState = dayViewModel.desktopEditState.value,
                    onImage = { savedUri, videoFileName, imgW, imgH -> dayViewModel.selectIndependentDesktop(savedUri, livePhotoVideoFileName = videoFileName, imageWidth = imgW, imageHeight = imgH) },
                    onVideo = { frameUri, videoFileName, imgW, imgH -> dayViewModel.selectIndependentDesktop(frameUri, livePhotoVideoFileName = videoFileName, imageWidth = imgW, imageHeight = imgH, isVideoWallpaper = true) }
                )
            }
        }
        val nightLockPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            uri?.let {
                importPickedMedia(
                    uri = it,
                    currentState = nightViewModel.lockEditState.value,
                    onImage = { savedUri, videoFileName, imgW, imgH -> nightViewModel.replaceLockImage(savedUri, livePhotoVideoFileName = videoFileName, imageWidth = imgW, imageHeight = imgH) },
                    onVideo = { frameUri, videoFileName, imgW, imgH -> nightViewModel.replaceLockImage(frameUri, livePhotoVideoFileName = videoFileName, imageWidth = imgW, imageHeight = imgH, isVideoWallpaper = true) }
                )
            }
        }
        val nightDesktopPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            uri?.let {
                importPickedMedia(
                    uri = it,
                    currentState = nightViewModel.desktopEditState.value,
                    onImage = { savedUri, videoFileName, imgW, imgH -> nightViewModel.selectIndependentDesktop(savedUri, livePhotoVideoFileName = videoFileName, imageWidth = imgW, imageHeight = imgH) },
                    onVideo = { frameUri, videoFileName, imgW, imgH -> nightViewModel.selectIndependentDesktop(frameUri, livePhotoVideoFileName = videoFileName, imageWidth = imgW, imageHeight = imgH, isVideoWallpaper = true) }
                )
            }
        }

        val dayIsInitialized by dayViewModel.isInitialized.collectAsState()
        val nightIsInitialized by nightViewModel.isInitialized.collectAsState()
        val isInitialized = dayIsInitialized && nightIsInitialized

        LaunchedEffect(verticalPage, activePage, isInitialized) {
            if (isInitialized && currentState.previewUri == null) {
                val picker = if (currentMode == WallpaperMode.DAY) {
                    if (activePage == 0) dayLockPicker else dayDesktopPicker
                } else {
                    if (activePage == 0) nightLockPicker else nightDesktopPicker
                }
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .layerBackdrop(effectSheetBackdrop)
                .onSizeChanged {
                    screenWidthPx = it.width
                    screenHeightPx = it.height
                }
        ) {
            androidx.compose.foundation.pager.VerticalPager(
                state = verticalPagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .kyantLayerBackdrop(liquidWallpaperBackdrop),
                userScrollEnabled = !showEffectSheet,
                key = { it }
            ) { pageIndex ->
                val vm = if (pageIndex == 0) dayViewModel else nightViewModel
                val mode = if (pageIndex == 0) WallpaperMode.DAY else WallpaperMode.NIGHT
                val ps = if (pageIndex == 0) dayPagerState else nightPagerState

                ModeEditorBlock(
                    viewModel = vm,
                    mode = mode,
                    pagerState = ps,
                    screenWidthPx = screenWidthPx,
                    screenHeightPx = screenHeightPx,
                    cropTarget = cropTarget,
                    previewAspectRatio = previewAspectRatio,
                    previewFrameWidthFraction = previewFrameWidthFraction,
                    previewOffsetAdjustment = previewOffsetAdjustment,
                    isLargeScreen = isLargeScreen,
                    elementAlpha = elementAlpha,
                    elementScale = elementScale,
                    panelAlpha = panelAlpha,
                    previewOffsetY = previewOffsetY,
                    imagePickerLauncher = if (pageIndex == 0) dayLockPicker else nightLockPicker,
                    independentDesktopLauncher = if (pageIndex == 0) dayDesktopPicker else nightDesktopPicker,
                    onShowEffectSheet = { if (expandRequest == null) showEffectSheet = true },
                    expandProgress = if (expandRequest != null && mode == currentMode) expandProgress else 0f,
                    onExpand = { if (!showEffectSheet) expandRequest = it },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 竖向翻页指示器：放在 VerticalPager 之外的根层，竖条固定不随壁纸竖向滚动，
            // 只有内部白色滑块跟随 Day↔Night 移动。锁屏页在左、桌面页在右。
            run {
                val indicatorWidthFraction = when {
                    cropTarget == WallpaperCropTarget.Landscape -> LandscapePreviewWidthFraction
                    isLargeScreen -> TabletPreviewWidthFraction
                    else -> null
                }
                val indicatorPadding = if (indicatorWidthFraction != null) {
                    (configuration.screenWidthDp * (1f - indicatorWidthFraction) / 2f).dp
                } else {
                    60.dp
                }
                val indicatorStep = with(LocalDensity.current) {
                    screenWidthPx.toFloat() - 2f * indicatorPadding.toPx() + 16.dp.toPx()
                }
                val verticalOffset = verticalPagerState.currentPage + verticalPagerState.currentPageOffsetFraction
                for (page in 0..1) {
                    val align = if (page == 0) Alignment.CenterStart else Alignment.CenterEnd
                    // 触摸区比可视竖条宽，按 touchWidth 居中放到原竖条所在位置
                    val centeredOffset = (indicatorPadding - PageIndicatorTouchWidth) / 2
                    val horizontalOffset = if (page == 0) centeredOffset else -centeredOffset
                    VerticalPageIndicator(
                        verticalPageOffset = verticalOffset,
                        alpha = elementAlpha,
                        modifier = Modifier
                            .align(align)
                            .offset(
                                x = horizontalOffset,
                                y = previewOffsetY.dp + previewOffsetAdjustment + PreviewRaiseOffset
                            )
                            .graphicsLayer {
                                val offset = (activePager.currentPage - page) + activePager.currentPageOffsetFraction
                                // 壁纸放大时指示器向各自外侧（左条向左/右条向右）滑出 + 渐隐
                                val p = expandProgress.coerceIn(0f, 1f)
                                val eased = FastOutSlowInEasing.transform(p)
                                val exitDir = if (page == 0) -1f else 1f
                                translationX = -offset * indicatorStep + exitDir * eased * 40.dp.toPx()
                                val pagerAlpha = (1f - abs(offset) * 2.5f).coerceIn(0f, 1f)
                                alpha = pagerAlpha * (1f - eased)
                            }
                    )
                }
            }

            // 左按钮移到覆盖层之后声明，确保 z-order 最高、不被 FullscreenPreviewOverlay 遮挡。
            // 右按钮：「应用」，随展开渐隐
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = statusBarTopDp, start = 20.dp, end = 20.dp)
                    .align(Alignment.TopEnd)
                    .graphicsLayer {
                        alpha = panelAlpha * (1f - expandProgress.coerceIn(0f, 1f))
                    },
                contentAlignment = Alignment.TopEnd
            ) {
                LiquidButton(
                    onClick = {
                        scope.launch {
                            dayViewModel.saveChanges(context, screenWidthPx, screenHeightPx)
                            nightViewModel.saveChanges(context, screenWidthPx, screenHeightPx)
                            syncVisitedTopIsLock()
                            delay(50)
                            nav.pop()
                        }
                    },
                    backdrop = liquidWallpaperBackdrop,
                    tint = if (hasWallpaper) Color(0xFF3382FF).copy(alpha = 0.9f)
                    else Color(0xFF3382FF).copy(alpha = 0.4f),
                    minWidth = 58.dp,
                    minHeight = 40.dp,
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "应用",
                        color = Color.White,
                        style = MiuixTheme.textStyles.body1
                    )
                }
            }

            if (videoImportDialogMounted) {
                val progressSnapshot = videoImportProgress
                // 进度 < 0.1 为解码/抽取阶段，≥0.1 进入 RIFE 光流（最耗时主体）
                val stageText = if (progressSnapshot < 0.1f) "正在导入" else "正在处理动效"
                OverlayDialog(
                    show = showVideoImportDialog,
                    titleColor = Color.White,
                    backgroundColor = Color(0xFF242424),
                    exitDurationMillis = 360,
                    onDismissRequest = {},
                    onDismissFinished = { videoImportDialogMounted = false },
                    content = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stageText,
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "${(progressSnapshot * 100).toInt()}%",
                                    color = Color(0xFF3382FF),
                                    fontSize = 16.sp
                                )
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(miuixCapsuleShape())
                            ) {
                                drawRect(Color(0xFF444444))
                                drawRect(
                                    color = Color(0xFF3382FF),
                                    size = size.copy(width = size.width * progressSnapshot)
                                )
                            }
                            TextButton(
                                text = "取消",
                                onClick = {
                                    // 先置取消标志，让后台处理循环（cancellationCheck）及时跳出，
                                    // 再 cancel 协程；仅 cancel 协程无法停掉 Default 线程上的紧密解码循环。
                                    videoImportCancelled.set(true)
                                    videoImportJob?.cancel()
                                    showVideoImportDialog = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.textButtonColors(
                                    color = Color(0xFF434343),
                                    textColor = Color.White
                                )
                            )
                        }
                    }
                )
            }

            // 全屏放大覆盖层：从预览卡片矩形真实尺寸动画放大到全屏，
            // 复用与卡片相同的 ElasticWallpaperImage 渲染，保证裁切/亮度/模糊一致。
            // 视频/实况壁纸：覆盖层内自带独立 VideoSurfaceLayer，seek 到卡片当前进度起播（帧级连续）。
            expandRequest?.let { req ->
                Box(modifier = Modifier.fillMaxSize().kyantLayerBackdrop(liquidOverlayBackdrop)) {
                    FullscreenPreviewOverlay(
                        request = req,
                        screenWidthPx = screenWidthPx,
                        screenHeightPx = screenHeightPx,
                        onProgress = { expandProgress = it },
                        onDismissStart = { expandDismissing = true },
                        onDismissed = {
                            expandRequest = null
                            expandProgress = 0f
                            expandDismissSignal = 0
                            expandDismissing = false
                        },
                        dismissSignal = expandDismissSignal
                    )
                }
            }

            // 左按钮：取消 / 退出 共用，仅切换文字。声明在覆盖层之后，z-order 最高。
            // 全屏时用 liquidOverlayBackdrop（折射覆盖层里的全屏壁纸），
            // 否则用 liquidWallpaperBackdrop（折射 Pager 壁纸）。
            val isFullscreen = expandRequest != null
            // 文字时机：开始返回的那一刻就切回「取消」（而非动画结束）。
            // backdrop/onClick 仍按 expandRequest 判断——返回动画期间覆盖层还在渲染，
            // 玻璃需继续折射全屏壁纸，点击也应走收起逻辑。
            val showExitText = isFullscreen && !expandDismissing
            LiquidButton(
                onClick = {
                    if (isFullscreen) {
                        expandDismissSignal++
                    } else if (hasChanges.value) {
                        unsavedDialog.showDialog(
                            title = "是否保存修改？",
                            message = "当前壁纸编辑已发生更改，是否保存此操作？",
                            items = listOf(
                                DialogItemData("不保存", isPrimary = false) {
                                    syncVisitedTopIsLock()
                                    scope.launch { delay(50); nav.pop() }
                                },
                                DialogItemData("保存") {
                                    scope.launch {
                                        dayViewModel.saveChanges(context, screenWidthPx, screenHeightPx)
                                        nightViewModel.saveChanges(context, screenWidthPx, screenHeightPx)
                                        syncVisitedTopIsLock()
                                        delay(50)
                                        nav.pop()
                                    }
                                }
                            )
                        )
                    } else {
                        syncVisitedTopIsLock()
                        scope.launch {
                            delay(50)
                            nav.pop()
                        }
                    }
                },
                backdrop = if (isFullscreen) liquidOverlayBackdrop else liquidWallpaperBackdrop,
                surfaceColor = Color(0xFF3E3E3E).copy(alpha = 0.55f),
                minWidth = 58.dp,
                minHeight = 40.dp,
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 9.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = statusBarTopDp, start = 20.dp)
            ) {
                Text(
                    text = if (showExitText) "退出" else "取消",
                    color = Color.White,
                    style = MiuixTheme.textStyles.body1
                )
            }

        }

        val effectTransform = if (currentMode == WallpaperMode.DAY) {
            (if (activePage == 0) dayLockState else dayDesktopState).transformFor(cropTarget)
        } else {
            (if (activePage == 0) nightLockState else nightDesktopState).transformFor(cropTarget)
        }
        EffectSheet(
            show = showEffectSheetDelayed,
            transform = effectTransform,
            backdrop = effectSheetBackdrop,
            blurEnabled = blurEnabled,
            onDismiss = { showEffectSheet = false },
            onBrightnessChange = { activeVm.updateBrightness(activePage, cropTarget, it) },
            onBlurChange = { activeVm.updateBlurLevel(activePage, cropTarget, it) }
        )
        WallFlipDialog(dialogState = unsavedDialog, backdrop = liquidWallpaperBackdrop)
        }
    }
}

@Composable
private fun ModeEditorBlock(
    viewModel: WallpaperDualCropViewModel,
    mode: WallpaperMode,
    pagerState: androidx.compose.foundation.pager.PagerState,
    screenWidthPx: Int,
    screenHeightPx: Int,
    cropTarget: WallpaperCropTarget,
    previewAspectRatio: Float,
    previewFrameWidthFraction: Float,
    previewOffsetAdjustment: androidx.compose.ui.unit.Dp,
    isLargeScreen: Boolean,
    elementAlpha: Float,
    elementScale: Float,
    panelAlpha: Float,
    previewOffsetY: Float,
    imagePickerLauncher: ActivityResultLauncher<PickVisualMediaRequest>,
    independentDesktopLauncher: ActivityResultLauncher<PickVisualMediaRequest>,
    onShowEffectSheet: () -> Unit,
    expandProgress: Float,
    onExpand: (FullscreenPreviewRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val lockState by viewModel.lockEditState.collectAsState()
    val desktopState by viewModel.desktopEditState.collectAsState()
    val desktopSourceMode by viewModel.desktopSourceMode.collectAsState()
    val followLockDirty by viewModel.followLockDirty.collectAsState()

    // 视频预览：每页（锁屏/桌面）独立维护「正在播放」的视频文件。
    // 设为非 null → 上报根层视频容器播放该文件；播放结束/退出时设回 null。
    val videoPlayingFiles = remember { Array(2) { mutableStateOf<File?>(null) } }

    fun playPreviewVideo(page: Int, videoFile: File) {
        if (!videoFile.exists()) return
        videoPlayingFiles[page].value = videoFile
    }

    // 仅响应 ViewModel 的一次性"播放预览"事件（用户上传视频/实况时触发）。
    // 进入编辑器加载已有壁纸不会播放；只让上传所属页（锁屏/桌面）的容器播放一遍。
    LaunchedEffect(viewModel) {
        viewModel.playPreviewRequests.collect { page ->
            val state = if (page == 0) viewModel.lockEditState.value else viewModel.desktopEditState.value
            val fileName = state.livePhotoVideoFileName
            if (state.isVideoWallpaper && fileName != null) {
                playPreviewVideo(page, File(context.filesDir, "live_photos/$fileName"))
            }
        }
    }

    val currentPage = pagerState.currentPage
    val currentState = if (currentPage == 0) lockState else desktopState

    // 卡片视频 player 引用（每页一个），点击放大时读取当前播放进度传给全屏 player 做 seek 同步
    val cardPlayers = remember { Array<com.xz.wallflip.domain.livewallpaper.VideoGlPlayer?>(2) { null } }
    // 卡片视频 TextureView 引用（每页一个），点击放大时抓当前帧位图作为全屏打底图
    val cardTextureViews = remember { Array<android.view.TextureView?>(2) { null } }

    val livePhotoIconTints = remember {
        Array(2) { mutableStateOf(androidx.compose.ui.graphics.Color.White) }
    }
    val livePhotoTextTints = remember {
        Array(2) { mutableStateOf(androidx.compose.ui.graphics.Color.White) }
    }

    val cornerRadiusDp = 28.dp
    val smoothRounding = LocalSmoothRounding.current
    val screenShape = remember(cornerRadiusDp, smoothRounding) {
        if (smoothRounding) {
            AbsoluteSmoothUnevenRoundedCornerShape(
                topLeft = cornerRadiusDp, topRight = cornerRadiusDp,
                bottomLeft = cornerRadiusDp, bottomRight = cornerRadiusDp
            )
        } else {
            AbsoluteRoundedCornerShape(cornerRadiusDp)
        }
    }

    var boxRootY by remember { mutableIntStateOf(0) }
    var previewBottomPx by remember { mutableIntStateOf(0) }
    var previewTopPx by remember { mutableIntStateOf(0) }
    var titleHeightPx by remember { mutableIntStateOf(0) }
    val fallbackTitleTopPx = with(density) { 92.dp.roundToPx() }
    val titlePreviewGapPx = with(density) { 16.dp.roundToPx() }

    // 当前页预览卡片在 root 坐标系下的真实矩形（px），单击放大时作为覆盖层动画起点
    var previewCardRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    val cornerRadiusPx = with(density) { cornerRadiusDp.toPx() }

    val configuration = LocalConfiguration.current
    // 平板（竖屏/横屏）：pager 仍 fillMaxWidth，靠加大 contentPadding 把 page 压窄到屏宽的 f 倍，
    // 相邻壁纸贴物理屏幕边缘自然溢出（无黑边、无硬切口），与手机同一套机制。
    // contentPadding = 屏宽 × (1 - f) / 2；手机保持 60dp 不变。
    // f 按方向取值：竖屏 TabletPreviewWidthFraction，横屏 LandscapePreviewWidthFraction。
    val previewWidthFraction = when {
        cropTarget == WallpaperCropTarget.Landscape -> LandscapePreviewWidthFraction
        isLargeScreen -> TabletPreviewWidthFraction
        else -> null
    }
    val pagerContentPadding = if (previewWidthFraction != null) {
        (configuration.screenWidthDp * (1f - previewWidthFraction) / 2f).dp
    } else {
        60.dp
    }
    // 标题/按钮横滑位移 = 每页步进（page 宽 + pageSpacing）。page 宽 = 屏宽 - 2×contentPadding，
    // 手机平板共用单一公式。
    val pageStepPx = with(density) {
        screenWidthPx.toFloat() - 2f * pagerContentPadding.toPx() + 16.dp.toPx()
    }

    Box(modifier = modifier.onGloballyPositioned {
        boxRootY = it.positionInRoot().y.roundToInt()
    }) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .offset(y = previewOffsetY.dp + previewOffsetAdjustment + PreviewRaiseOffset),
            contentPadding = PaddingValues(horizontal = pagerContentPadding),
            pageSpacing = 16.dp,
            userScrollEnabled = true,
            key = { it }
        ) { page ->
            val pageState = if (page == 0) lockState else desktopState

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                // 全屏放大期间：当前页卡片随进度淡出（与覆盖层无缝衔接，避免被瞬间盖住/露出）
                val cardExpandAlpha = if (page == currentPage) (1f - expandProgress) else 1f

                Box(
                        modifier = Modifier
                            .alpha((if (page == currentPage) 1f else elementAlpha) * cardExpandAlpha)
                            .fillMaxWidth(previewFrameWidthFraction)
                            .aspectRatio(previewAspectRatio)
                            .clip(screenShape)
                            .background(MiuixTheme.colorScheme.surfaceContainer)
                            .onGloballyPositioned {
                                if (page == currentPage) {
                                    val pos = it.positionInRoot()
                                    val rootY = pos.y.roundToInt()
                                    previewTopPx = rootY - boxRootY
                                    previewBottomPx = (rootY + it.size.height) - boxRootY
                                    previewCardRect = androidx.compose.ui.geometry.Rect(
                                        left = pos.x,
                                        top = pos.y,
                                        right = pos.x + it.size.width,
                                        bottom = pos.y + it.size.height
                                    )
                                }
                            }
                    ) {
                    TransformableWallpaperPreview(
                        uri = pageState.previewUri,
                        target = cropTarget,
                        transform = pageState.transformFor(cropTarget),
                        onTransformChange = {
                            if (page == 0) {
                                viewModel.updateLockTransform(cropTarget, it)
                            } else {
                                viewModel.updateDesktopTransform(cropTarget, it)
                            }
                        },
                        onTap = if (page == currentPage) {
                            {
                                val ps = if (currentPage == 0) lockState else desktopState
                                val rect = previewCardRect
                                if (ps.previewUri != null && rect != androidx.compose.ui.geometry.Rect.Zero) {
                                    // 视频/实况：读卡片当前播放进度，全屏 seek 到此处起播（帧级连续）
                                    val isPlaying = videoPlayingFiles[currentPage].value != null
                                    val startUs = if (isPlaying)
                                        cardPlayers[currentPage]?.getCurrentPositionUs() ?: 0L else 0L
                                    // 抓卡片当前帧位图作为全屏打底图（替代尾帧截图，消除切换闪烁）
                                    val cover: android.graphics.Bitmap? = if (isPlaying) {
                                        try { cardTextureViews[currentPage]?.bitmap } catch (_: Exception) { null }
                                    } else null
                                    onExpand(
                                        FullscreenPreviewRequest(
                                            uri = ps.previewUri,
                                            transform = ps.transformFor(cropTarget),
                                            sourceRect = rect,
                                            sourceCornerPx = cornerRadiusPx,
                                            imageWidth = ps.imageWidth,
                                            imageHeight = ps.imageHeight,
                                            livePhotoVideoFileName = ps.livePhotoVideoFileName,
                                            livePhotoEnabled = ps.livePhotoEnabled,
                                            isVideoWallpaper = ps.isVideoWallpaper,
                                            iconTint = livePhotoIconTints[currentPage].value,
                                            textTint = livePhotoTextTints[currentPage].value,
                                            wasPlaying = isPlaying,
                                            startPositionUs = startUs,
                                            coverBitmap = cover
                                        )
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier.fillMaxSize(),
                        hintAlpha = if (page == currentPage) elementAlpha else 1f,
                        onIconTintChange = { livePhotoIconTints[page].value = it },
                        onTextTintChange = { livePhotoTextTints[page].value = it },
                        overlayContent = {
                            // 卡片自渲染视频（每页独立 player，锁屏/桌面互不串台）。
                            // 全屏放大时，覆盖层有自己独立的 player（seek 同步进度），两者互不耦合。
                            val playingFile = videoPlayingFiles[page].value
                            if (pageState.livePhotoEnabled && playingFile != null) {
                                VideoSurfaceLayer(
                                    videoFile = playingFile,
                                    transform = pageState.transformFor(cropTarget),
                                    onCompleted = { videoPlayingFiles[page].value = null },
                                    onPlayerReady = { p -> cardPlayers[page] = p },
                                    onTextureViewReady = { tv -> cardTextureViews[page] = tv },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    )

                    if (pageState.livePhotoVideoFileName != null) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(
                                id = if (pageState.livePhotoEnabled) R.drawable.live_photo else R.drawable.live_photo_off
                            ),
                            contentDescription = if (pageState.livePhotoEnabled) "关闭实况" else "开启实况",
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .size(24.dp)
                                .clickable {
                                    val wasEnabled = pageState.livePhotoEnabled
                                    if (page == 0) {
                                        viewModel.toggleLockLivePhoto()
                                    } else {
                                        viewModel.toggleDesktopLivePhoto()
                                    }
                                    // 视频壁纸：点击图标无条件重播一次；
                                    // 普通 LivePhoto：仅在从关→开时播放
                                    val shouldPlay = pageState.livePhotoVideoFileName != null &&
                                        (pageState.isVideoWallpaper || !wasEnabled)
                                    if (shouldPlay) {
                                        val fileName = pageState.livePhotoVideoFileName!!
                                        playPreviewVideo(page, File(context.filesDir, "live_photos/$fileName"))
                                    }
                                },
                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(livePhotoIconTints[page].value)
                        )
                    }
                }
            }
        }
        for (page in 0..1) {
            val modeLabel = if (mode == WallpaperMode.DAY) "浅色" else "深色"
            val pageLabel = if (page == 0) "锁屏" else "桌面"

            val titleTopPx = if (previewTopPx > 0 && titleHeightPx > 0) {
                (previewTopPx - titleHeightPx - titlePreviewGapPx).coerceAtLeast(0)
            } else {
                fallbackTitleTopPx
            }

            Text(
                text = "$modeLabel · $pageLabel",
                color = Color.White,
                style = MiuixTheme.textStyles.title4,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, titleTopPx) }
                    .onGloballyPositioned { titleHeightPx = it.size.height }
                    .graphicsLayer {
                        val currentOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        val distancePx = pageStepPx
                        val absOffset = kotlin.math.abs(currentOffset)
                        // 壁纸放大时标题加速淡出（前40%即消失）并轻微上移，避免飘在放大壁纸上
                        val p = if (page == currentPage) expandProgress.coerceIn(0f, 1f) else 0f
                        val fast = (p / 0.4f).coerceIn(0f, 1f)
                        val expandFade = 1f - fast

                        translationX = -currentOffset * distancePx
                        translationY = -fast * 20.dp.toPx()
                        alpha = (1f - absOffset * 2.5f).coerceIn(0f, 1f) * elementAlpha * expandFade

                        val dynamicScale = (1f - absOffset * 0.3f).coerceIn(0.85f, 1f)
                        scaleX = elementScale * dynamicScale
                        scaleY = elementScale * dynamicScale
                    }
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .offset { IntOffset(0, previewBottomPx) }
                    .padding(top = 20.dp)
                    .graphicsLayer {
                        val currentOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        val distancePx = pageStepPx
                        val absOffset = kotlin.math.abs(currentOffset)
                        // 壁纸放大时下方操作按钮加速淡出（前40%即消失）并向下退场
                        val p = if (page == currentPage) expandProgress.coerceIn(0f, 1f) else 0f
                        val fast = (p / 0.4f).coerceIn(0f, 1f)
                        val expandFade = 1f - fast

                        translationX = -currentOffset * distancePx
                        translationY = fast * 24.dp.toPx()
                        alpha = (1f - absOffset * 2.5f).coerceIn(0f, 1f) * elementAlpha * expandFade

                        val dynamicScale = (1f - absOffset * 0.3f).coerceIn(0.85f, 1f)
                        scaleX = elementScale * dynamicScale
                        scaleY = elementScale * dynamicScale
                    },
                horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (page == 0) {
                    CompactActionButton(
                        icon = MiuixIcons.Photos,
                        label = "壁纸",
                        onClick = { imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }
                    )
                } else {
                    FollowLockButton(
                        lockThumbnail = lockState.previewUri,
                        isSelected = desktopSourceMode == DesktopSourceMode.FollowLock,
                        isDirty = followLockDirty,
                        onClick = {
                            if (followLockDirty) {
                                viewModel.resetDesktopToLock()
                            } else if (desktopSourceMode != DesktopSourceMode.FollowLock) {
                                viewModel.switchToFollowLock()
                            }
                        }
                    )
                    IndependentDesktopButton(
                        desktopThumbnail = when {
                            desktopSourceMode == DesktopSourceMode.Independent -> desktopState.previewUri
                            else -> viewModel.getStashedIndependentPreviewUri()
                        },
                        isSelected = desktopSourceMode == DesktopSourceMode.Independent,
                        onClick = {
                            if (desktopSourceMode == DesktopSourceMode.Independent) {
                                independentDesktopLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            } else if (viewModel.hasStashedIndependent()) {
                                viewModel.restoreIndependent()
                            } else {
                                independentDesktopLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            }
                        }
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier.height(FollowLockButtonSize),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(40.dp)
                                    .clip(miuixCapsuleShape())
                                    .background(Color(0xFF5F5F5F))
                            )
                        }
                        Spacer(
                            modifier = Modifier.size(
                                width = 0.dp,
                                height = with(LocalDensity.current) { 12.sp.toDp() }
                            )
                        )
                    }
                }
                CompactActionButton(
                    icon = MiuixIcons.Album,
                    label = "效果",
                    onClick = onShowEffectSheet
                )
            }
        }
    }
}

/**
 * 竖向翻页指示器（Canvas 绘制）。
 * - 竖条半透底 + 白色圆点，显示 Day/Night 滚动位置。
 * - [verticalPageOffset] 0=Day(顶), 1=Night(底)。
 * - 首次进入 600ms 淡入。
 */
@Composable
private fun VerticalPageIndicator(
    verticalPageOffset: Float,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    val entranceProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entranceProgress.animateTo(1f, tween(durationMillis = 600, easing = LinearEasing))
    }

    val barWidth = PageIndicatorWidth
    val barHeight = PageIndicatorHeight

    Box(
        modifier = modifier
            .alpha(alpha * entranceProgress.value)
            .width(PageIndicatorTouchWidth)
            .height(barHeight)
            .pointerInput(Unit) {
                // 消费触摸区内所有指针事件，防止穿透到下层 VerticalPager 触发翻页
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(pass = PointerEventPass.Initial)
                            .changes.forEach { it.consume() }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .width(barWidth)
                .height(barHeight)
        ) {
            val cornerPx = (barWidth / 2).toPx()
            // 半透竖条背景
            drawRoundRect(
                color = Color(0x40FFFFFF),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx)
            )
            // 白色滑动指示器（高度为整体一半，与竖条同宽）
            val fraction = verticalPageOffset.coerceIn(0f, 1f)
            val thumbHeight = size.height / 2f
            val thumbTop = fraction * (size.height - thumbHeight)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(0f, thumbTop),
                size = androidx.compose.ui.geometry.Size(size.width, thumbHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx)
            )
        }
    }
}

@Composable
private fun EffectSheet(
    show: Boolean,
    transform: WallpaperTransform,
    backdrop: LayerBackdrop,
    blurEnabled: Boolean,
    onDismiss: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onBlurChange: (Float) -> Unit
) {
    val contentScale = remember { Animatable(1f) }

    LaunchedEffect(show) {
        if (show) {
            contentScale.snapTo(0.97f)
            contentScale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessVeryLow
                )
            )
        }
    }

    val sheetCornerRadius = 40.dp
    val sheetShape = remember(sheetCornerRadius) {
        AbsoluteSmoothUnevenRoundedCornerShape(
            topLeft = sheetCornerRadius,
            topRight = sheetCornerRadius,
            bottomLeft = 0.dp,
            bottomRight = 0.dp
        )
    }
    val sheetBackground = MiuixTheme.colorScheme.background
    val sheetBlurColors = remember(sheetBackground) {
        BlurColors(
            blendColors = listOf(
                BlendColorEntry(
                    color = sheetBackground.copy(alpha = 0.8f),
                    mode = BlurBlendMode.SrcOver,
                )
            ),
        )
    }
    val glowGradientHeight = with(LocalDensity.current) { 50.dp.toPx() }

    OverlayBottomSheet(
        show = show,
        title = null,
        enableWindowDim = false,
        backgroundColor = if (blurEnabled) Color.Transparent else MiuixTheme.colorScheme.background,
        cornerRadius = sheetCornerRadius,
        modifier = (if (blurEnabled) {
            Modifier.textureBlur(
                backdrop = backdrop,
                shape = sheetShape,
                blurRadius = 30f,
                colors = sheetBlurColors,
            )
        } else {
            Modifier
        }).border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.12f),
                    Color.White.copy(alpha = 0.00f),
                ),
                start = Offset(0f, 0f),
                end = Offset(0f, glowGradientHeight),
            ),
            shape = sheetShape,
        ),
        insideMargin = DpSize(0.dp, 0.dp),
        allowDismiss = true,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 260.dp)
                .graphicsLayer {
                    scaleX = contentScale.value
                    scaleY = contentScale.value
                }
                .padding(horizontal = 20.dp).padding(top = 6.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "效果",
                color = MiuixTheme.colorScheme.onSurface,
                style = MiuixTheme.textStyles.title4,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "亮度",
                        color = MiuixTheme.colorScheme.onSurface,
                        style = MiuixTheme.textStyles.body1
                    )
                    Text(
                        text = "${(transform.brightness * 100).toInt()}%",
                        color = MiuixTheme.colorScheme.primary,
                        style = MiuixTheme.textStyles.body2
                    )
                }
                Slider(
                    value = transform.brightness.coerceIn(MinBrightness, MaxBrightness),
                    onValueChange = onBrightnessChange,
                    valueRange = MinBrightness..MaxBrightness,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "模糊",
                        color = MiuixTheme.colorScheme.onSurface,
                        style = MiuixTheme.textStyles.body1
                    )
                    Text(
                        text = blurLabel(transform.blurRadius),
                        color = MiuixTheme.colorScheme.primary,
                        style = MiuixTheme.textStyles.body2
                    )
                }
                Slider(
                    value = blurIndexForRadius(transform.blurRadius).toFloat(),
                    onValueChange = { value ->
                        val index = value.roundToInt().coerceIn(BlurLevels.indices)
                        onBlurChange(BlurLevels[index])
                    },
                    valueRange = 0f..(BlurLevels.lastIndex).toFloat(),
                    steps = (BlurLevels.size - 2).coerceAtLeast(0),
                    hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                    showKeyPoints = true,
                    keyPoints = BlurLevels.indices.map { it.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CompactActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(BottomButtonDiameter)
                .clip(CircleShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF5C6065), Color(0xFF4C4D4D))
                    )
                )
                .clickable(
                    onClick = onClick,
                    role = androidx.compose.ui.semantics.Role.Button
                )
                .padding(0.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color(0xFFFFFFFF),
                modifier = Modifier.size(BottomButtonIconSize)
            )
        }
        Text(
            text = label,
            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
            style = MiuixTheme.textStyles.body2.copy(fontSize = 12.sp)
        )
    }
}

private const val ButtonClickScaleMin = 0.9f

@Composable
private fun FollowLockButton(
    lockThumbnail: Uri?,
    isSelected: Boolean,
    isDirty: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) ButtonClickScaleMin else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
    )
    val borderAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(SelectedButtonOuterSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .border(
                    width = 2.dp,
                    color = SelectedBorderColor.copy(alpha = borderAlpha),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(FollowLockButtonSize)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF5C6065), Color(0xFF4C4D4D))
                        )
                    )
                    .clickable(
                        onClick = onClick,
                        interactionSource = interactionSource,
                        indication = null
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (lockThumbnail != null) {
                    AsyncImage(
                        model = lockThumbnail,
                        contentDescription = "锁屏缩略图",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    if (isSelected && isDirty) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.4f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Reset,
                                contentDescription = "重置",
                                tint = Color.White,
                                modifier = Modifier.size(BottomButtonIconSize + 4.dp)
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = "跟随锁屏",
            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
            style = MiuixTheme.textStyles.body2.copy(fontSize = 12.sp)
        )
    }
}

@Composable
private fun IndependentDesktopButton(
    desktopThumbnail: Uri?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) ButtonClickScaleMin else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
    )
    val borderAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(SelectedButtonOuterSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .border(
                    width = 2.dp,
                    color = SelectedBorderColor.copy(alpha = borderAlpha),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(FollowLockButtonSize)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF5C6065), Color(0xFF4C4D4D))
                        )
                    )
                    .clickable(
                        onClick = onClick,
                        interactionSource = interactionSource,
                        indication = null
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (desktopThumbnail != null) {
                    AsyncImage(
                        model = desktopThumbnail,
                        contentDescription = "桌面缩略图",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.4f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(BottomButtonIconSize + 4.dp)
                            )
                        }
                    }
                } else {
                    Icon(
                        imageVector = MiuixIcons.Photos,
                        contentDescription = "另选壁纸",
                        tint = Color(0xFFFFFFFF),
                        modifier = Modifier.size(BottomButtonIconSize)
                    )
                }
            }
        }
        Text(
            text = "另选壁纸",
            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
            style = MiuixTheme.textStyles.body2.copy(fontSize = 12.sp)
        )
    }
}

private fun blurLabel(radius: Float): String {
    return when (radius) {
        0f -> "无"
        6f -> "1档"
        12f -> "2档"
        18f -> "3档"
        else -> "4档"
    }
}

private fun blurIndexForRadius(radius: Float): Int {
    return BlurLevels.indices.minBy { index ->
        kotlin.math.abs(BlurLevels[index] - radius)
    }
}

@Composable
private fun TransformableWallpaperPreview(
    uri: Uri?,
    target: WallpaperCropTarget,
    transform: WallpaperTransform,
    onTransformChange: (WallpaperTransform) -> Unit,
    modifier: Modifier = Modifier,
    hintAlpha: Float = 1f,
    onIconTintChange: (androidx.compose.ui.graphics.Color) -> Unit = {},
    onTextTintChange: (androidx.compose.ui.graphics.Color) -> Unit = {},
    onTap: (() -> Unit)? = null,
    overlayContent: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {}
) {
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var isGestureActive by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val latestTransform by rememberUpdatedState(transform)
    val latestOnTransformChange by rememberUpdatedState(onTransformChange)
    val context = LocalContext.current
    val imageSize by produceState(IntSize.Zero, uri) {
        value = withContext(Dispatchers.IO) { loadImageSize(context, uri) }
    }

    // 自适应明暗状态：un-keyed，绝不因重组/容器尺寸/transform 抖动回退白色，
    // 只被「算出的有效值」替换 → 全屏放大/收回（transform 未变）期间颜色锁定不闪白。
    // null = 尚未算出；非 null = 已知明暗。
    var bgLight by remember { mutableStateOf<Boolean?>(null) }
    var iconLight by remember { mutableStateOf<Boolean?>(null) }
    // 首次落色用 snap（不补间）避免 cold-start 白→黑闪；之后真实明暗变化才用 tween 平滑过渡。
    var animateColorTransitions by remember { mutableStateOf(false) }
    var sampledBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    // 切换图片：清空已知态并恢复 snap，避免沿用上一张的颜色 / 跨图补间
    LaunchedEffect(uri) {
        bgLight = null
        iconLight = null
        animateColorTransitions = false
    }

    LaunchedEffect(uri) {
        if (uri != null) {
            withContext(Dispatchers.IO) {
                try {
                    val options = android.graphics.BitmapFactory.Options()
                    options.inJustDecodeBounds = true
                    context.contentResolver.openInputStream(uri)?.use {
                        android.graphics.BitmapFactory.decodeStream(it, null, options)
                    }
                    var sampleSize = 1
                    while (options.outWidth / sampleSize > 200 || options.outHeight / sampleSize > 200) {
                        sampleSize *= 2
                    }
                    options.inJustDecodeBounds = false
                    options.inSampleSize = sampleSize
                    context.contentResolver.openInputStream(uri)?.use {
                        sampledBitmap = android.graphics.BitmapFactory.decodeStream(it, null, options)
                    }
                } catch (e: Exception) {
                    sampledBitmap = null
                }
            }
        }
    }

    LaunchedEffect(sampledBitmap, transform, containerSize, imageSize, isGestureActive) {
        val bitmap = sampledBitmap ?: return@LaunchedEffect
        if (isGestureActive) return@LaunchedEffect  // 手势进行中锁色，不重算
        val b = transform.brightness * 255f
        val kBg = cropLuminanceKey(uri, transform, containerSize, imageSize, icon = false)
        val kIc = cropLuminanceKey(uri, transform, containerSize, imageSize, icon = true)
        // 先试同步缓存命中（再入页 / cold-start 持久化命中）→ 零延迟落色，无闪
        val cachedBg = LuminanceStore.get(kBg)
        val cachedIc = LuminanceStore.get(kIc)
        if (cachedBg != null) bgLight = cachedBg + b > 140f
        if (cachedIc != null) iconLight = cachedIc + b > 140f
        if (cachedBg != null && cachedIc != null) return@LaunchedEffect
        // 未命中：去抖后异步计算（settle 动画中间帧会被后续帧取消，故不会写入瞬时值）
        kotlinx.coroutines.delay(32)
        val density = context.resources.displayMetrics.density
        if (cachedBg == null) {
            val luminance = withContext(Dispatchers.Default) {
                computeRegionLuminance(bitmap, containerSize, imageSize, transform, density)
            }
            if (luminance != null) {
                LuminanceStore.put(kBg, luminance)
                bgLight = luminance + b > 140f
            }
        }
        if (cachedIc == null) {
            val iconLuminance = withContext(Dispatchers.Default) {
                computeIconRegionLuminance(bitmap, containerSize, imageSize, transform, density)
            }
            if (iconLuminance != null) {
                LuminanceStore.put(kIc, iconLuminance)
                iconLight = iconLuminance + b > 140f
            }
        }
    }

    // 首次落色后下一帧再启用补间：保证第一帧 snap 不闪，之后明暗变化平滑
    LaunchedEffect(bgLight != null || iconLight != null) {
        if (bgLight != null || iconLight != null) animateColorTransitions = true
    }

    val isBackgroundLight = bgLight == true
    val isIconBackgroundLight = iconLight == true

    val iconTint by androidx.compose.animation.animateColorAsState(
        targetValue = if (isIconBackgroundLight) androidx.compose.ui.graphics.Color(0xFF222222).copy(alpha = 0.8f)
        else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
        animationSpec = if (animateColorTransitions) androidx.compose.animation.core.tween(durationMillis = 300)
        else androidx.compose.animation.core.snap(),
        label = "livePhotoIconTint"
    )

    // 顶部提示文字颜色（顶部中心区域亮度）。hoist 到此处以便经 SideEffect 派发给全屏覆盖层，
    // 使覆盖层顶部文字与卡片同源同色，消除退场闪白。
    val textColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (isBackgroundLight) Color(0xFF222222).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.85f),
        animationSpec = if (animateColorTransitions) androidx.compose.animation.core.tween(durationMillis = 300)
        else androidx.compose.animation.core.snap(),
        label = "textColor"
    )

    SideEffect { onIconTintChange(iconTint) }
    SideEffect { onTextTintChange(textColor) }

    fun settleTransform(start: WallpaperTransform) {
        settleJob?.cancel()
        val target = start.clampToPreviewBounds(containerSize, imageSize)
        if (target == start) {
            latestOnTransformChange(target)
            return
        }

        settleJob = scope.launch {
            val progress = Animatable(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) {
                latestOnTransformChange(start.lerpTo(target, value.coerceIn(0f, 1f)))
            }
            latestOnTransformChange(target)
        }
    }

    LaunchedEffect(uri, target, containerSize, imageSize) {
        if (!isGestureActive && containerSize.width > 0 && containerSize.height > 0) {
            val clampedTransform = latestTransform.clampToPreviewBounds(containerSize, imageSize)
            if (clampedTransform != latestTransform) {
                latestOnTransformChange(clampedTransform)
            }
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { containerSize = it }
    ) {
        if (uri != null) {
            ElasticWallpaperImage(
                model = uri,
                transform = transform,
                imageSize = imageSize
            )
        } else {
            Icon(
                imageVector = MiuixIcons.Photos,
                contentDescription = "添加壁纸",
                tint = Color.White.copy(alpha = 0.3f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
            )
        }

        // 视频帧层（在静态图之上、手势层之下）
        overlayContent()

        // 透明手势捕获层：置于视频层之上，保证双指手势不被 TextureView 拦截。
        // detectTwoFingerPanZoomGestures 仅消费双指事件，单指/点击穿透到下方与上层图标。
        if (uri != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(uri, onTap) {
                        if (onTap != null) {
                            detectTapGestures(
                                onTap = { onTap.invoke() }
                            )
                        }
                    }
                    .pointerInput(uri, target) {
                        var gestureTransform = latestTransform
                        detectTwoFingerPanZoomGestures(
                            onStart = {
                                if (uri != null) {
                                    settleJob?.cancel()
                                    isGestureActive = true
                                    gestureTransform = latestTransform
                                }
                            },
                            onGesture = { pan, zoom ->
                                if (uri != null && containerSize.width > 0 && containerSize.height > 0) {
                                    val current = gestureTransform
                                    val next = current.copy(
                                        scale = current.scale * zoom,
                                        offsetX = current.offsetX + pan.x / containerSize.width,
                                        offsetY = current.offsetY + pan.y / containerSize.height
                                    ).applyElasticPreviewBounds(containerSize, imageSize)
                                    gestureTransform = next
                                    latestOnTransformChange(next)
                                }
                            },
                            onEnd = {
                                if (uri != null) {
                                    isGestureActive = false
                                    settleTransform(gestureTransform)
                                }
                            }
                        )
                    }
            )
        }

        if (uri != null) {
            Text(
                text = "双指滑动以缩放平移",
                style = MiuixTheme.textStyles.body2.copy(
                    fontSize = 13.sp,
                    color = textColor
                ),
                modifier = Modifier
                    .alpha(hintAlpha)
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
            )
        }
    }
}

@Composable
private fun ElasticWallpaperImage(
    model: Any,
    transform: WallpaperTransform,
    imageSize: IntSize,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerWidth = constraints.maxWidth
        val containerHeight = constraints.maxHeight
        val imageWidth = imageSize.width
        val imageHeight = imageSize.height

        val baseScale = if (containerWidth > 0 && containerHeight > 0 && imageWidth > 0 && imageHeight > 0) {
            maxOf(containerWidth.toFloat() / imageWidth.toFloat(), containerHeight.toFloat() / imageHeight.toFloat())
        } else { 1f }

        val drawnWidthPx = if (imageWidth > 0) imageWidth * baseScale else containerWidth.toFloat()
        val drawnHeightPx = if (imageHeight > 0) imageHeight * baseScale else containerHeight.toFloat()

        val density = LocalDensity.current
        val drawnWidth = with(density) { drawnWidthPx.toDp() }
        val drawnHeight = with(density) { drawnHeightPx.toDp() }

        // 🌟 修正点 1：滑块数值转整型区间匹配
        val blurRadiusInt = transform.blurRadius.roundToInt()
        val (targetRes, blurDp) = when {
            blurRadiusInt <= 0  -> -1 to 0f
            blurRadiusInt <= 6  -> 300 to 6f
            blurRadiusInt <= 12 -> 150 to 16f
            blurRadiusInt <= 18 -> 80 to 28f
            else                -> 40 to 48f
        }

        // 📝 真实数据验证日志 3：壁纸编辑器预览全屏层
        LaunchedEffect(containerWidth, containerHeight, blurRadiusInt, targetRes, blurDp) {
            android.util.Log.d(
                "WallFlipBlur", 
                "[Editor 壁纸编辑区] 预览全屏画布宽: ${containerWidth}px, 高: ${containerHeight}px | " +
                "降维目标宽: ${targetRes}px | " +
                "固定模糊半径: ${blurDp}dp"
            )
        }

        val animatedBlurDp by animateFloatAsState(
            targetValue = blurDp,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "blurRadiusAnimation"
        )
        val blurLayerAlpha by animateFloatAsState(
            targetValue = if (transform.blurRadius > 0f) 1f else 0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "blurLayerAlphaAnimation"
        )

        AsyncImage(
            model = model,
            contentDescription = "壁纸原图底衬",
            modifier = Modifier
                .align(Alignment.Center)
                .requiredWidth(drawnWidth)
                .requiredHeight(drawnHeight)
                .graphicsLayer {
                    scaleX = transform.scale
                    scaleY = transform.scale
                    translationX = transform.offsetX * containerWidth.toFloat()
                    translationY = transform.offsetY * containerHeight.toFloat()
                    rotationZ = transform.rotationDegrees
                },
            contentScale = ContentScale.Crop,
            colorFilter = if (transform.brightness != 0f) ColorFilter.colorMatrix(brightnessColorMatrix(transform.brightness)) else null
        )

        if (blurLayerAlpha > 0f) {
            val context = LocalContext.current
            val finalModel = remember(model, targetRes, drawnWidthPx, drawnHeightPx) {
                if (targetRes > 0 && drawnWidthPx > 0f && drawnHeightPx > 0f) {
                    val ratio = drawnHeightPx / drawnWidthPx
                    coil3.request.ImageRequest.Builder(context)
                        .data(model)
                        .size(
                            width = targetRes,
                            height = (targetRes * ratio).roundToInt().coerceAtLeast(1)
                        )
                        .scale(coil3.size.Scale.FILL)
                        .build()
                } else { model }
            }

            AsyncImage(
                model = finalModel,
                contentDescription = "壁纸动态模糊层",
                modifier = Modifier
                    .align(Alignment.Center)
                    .requiredWidth(drawnWidth)
                    .requiredHeight(drawnHeight)
                    .graphicsLayer {
                        scaleX = transform.scale
                        scaleY = transform.scale
                        translationX = transform.offsetX * containerWidth.toFloat()
                        translationY = transform.offsetY * containerHeight.toFloat()
                        rotationZ = transform.rotationDegrees
                        alpha = blurLayerAlpha
                        
                        renderEffect = if (animatedBlurDp > 0f) {
                            val blurPx = with(density) { animatedBlurDp.dp.toPx() }
                            BlurEffect(radiusX = blurPx, radiusY = blurPx, edgeTreatment = TileMode.Clamp)
                        } else null
                    },
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Low,
                colorFilter = if (transform.brightness != 0f) ColorFilter.colorMatrix(brightnessColorMatrix(transform.brightness)) else null
            )
        }
    }
}
private fun brightnessColorMatrix(brightness: Float): ColorMatrix {
    val offset = brightness.coerceIn(-0.5f, 0.5f) * 255f
    return ColorMatrix(
        floatArrayOf(
            1f, 0f, 0f, 0f, offset,
            0f, 1f, 0f, 0f, offset,
            0f, 0f, 1f, 0f, offset,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

private fun WallpaperTransform.clampToPreviewBounds(
    containerSize: IntSize,
    imageSize: IntSize
): WallpaperTransform {
    val boundedScale = scale.coerceIn(MinWallpaperScale, MaxWallpaperScale)
    val maxOffsetX = maxOffsetForScaledImage(
        containerSize = containerSize,
        imageSize = imageSize,
        scale = boundedScale,
        horizontal = true
    )
    val maxOffsetY = maxOffsetForScaledImage(
        containerSize = containerSize,
        imageSize = imageSize,
        scale = boundedScale,
        horizontal = false
    )
    return copy(
        scale = boundedScale,
        offsetX = offsetX.coerceIn(-maxOffsetX, maxOffsetX),
        offsetY = offsetY.coerceIn(-maxOffsetY, maxOffsetY),
        blurRadius = blurRadius.coerceIn(BlurLevels.first(), BlurLevels.last()),
        brightness = brightness.coerceIn(MinBrightness, MaxBrightness)
    )
}

private fun WallpaperTransform.applyElasticPreviewBounds(
    containerSize: IntSize,
    imageSize: IntSize
): WallpaperTransform {
    val elasticScale = scale.withRubberBand(
        min = MinWallpaperScale,
        max = MaxWallpaperScale,
        maxOvershoot = MaxScaleOvershoot
    )
    val boundedScale = elasticScale.coerceIn(MinWallpaperScale, MaxWallpaperScale)
    val maxOffsetX = maxOffsetForScaledImage(
        containerSize = containerSize,
        imageSize = imageSize,
        scale = boundedScale,
        horizontal = true
    )
    val maxOffsetY = maxOffsetForScaledImage(
        containerSize = containerSize,
        imageSize = imageSize,
        scale = boundedScale,
        horizontal = false
    )
    return copy(
        scale = elasticScale,
        offsetX = offsetX.withRubberBand(
            min = -maxOffsetX,
            max = maxOffsetX,
            maxOvershoot = MaxOffsetOvershoot
        ),
        offsetY = offsetY.withRubberBand(
            min = -maxOffsetY,
            max = maxOffsetY,
            maxOvershoot = MaxOffsetOvershoot
        )
    )
}

private fun WallpaperTransform.lerpTo(target: WallpaperTransform, fraction: Float): WallpaperTransform {
    fun lerp(start: Float, end: Float): Float = start + (end - start) * fraction
    return copy(
        scale = lerp(scale, target.scale),
        offsetX = lerp(offsetX, target.offsetX),
        offsetY = lerp(offsetY, target.offsetY)
    )
}

private fun maxOffsetForScaledImage(
    containerSize: IntSize,
    imageSize: IntSize,
    scale: Float,
    horizontal: Boolean
): Float {
    if (containerSize.width <= 0 || containerSize.height <= 0 || imageSize.width <= 0 || imageSize.height <= 0) {
        return maxOffsetForScale(scale).coerceAtLeast(0.5f)
    }

    val baseScale = maxOf(
        containerSize.width.toFloat() / imageSize.width.toFloat(),
        containerSize.height.toFloat() / imageSize.height.toFloat()
    )
    val drawnSize = if (horizontal) {
        imageSize.width * baseScale * scale
    } else {
        imageSize.height * baseScale * scale
    }
    val targetSize = if (horizontal) containerSize.width else containerSize.height
    return ((drawnSize - targetSize) / (2f * targetSize)).coerceAtLeast(0f)
}

private fun maxOffsetForScale(scale: Float): Float {
    return ((scale - MinWallpaperScale) / 2f).coerceAtLeast(0f)
}

private fun loadImageSize(context: Context, uri: Uri?): IntSize {
    if (uri == null) return IntSize.Zero
    return try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(input, null, options)
            IntSize(options.outWidth.coerceAtLeast(0), options.outHeight.coerceAtLeast(0))
        } ?: IntSize.Zero
    } catch (_: Exception) {
        IntSize.Zero
    }
}

private fun Float.withRubberBand(min: Float, max: Float, maxOvershoot: Float): Float {
    return when {
        this < min -> min - rubberBandDistance(min - this, maxOvershoot)
        this > max -> max + rubberBandDistance(this - max, maxOvershoot)
        else -> this
    }
}

private fun rubberBandDistance(distance: Float, maxOvershoot: Float): Float {
    return maxOvershoot * distance / (distance + maxOvershoot)
}

private suspend fun PointerInputScope.detectTwoFingerPanZoomGestures(
    onStart: () -> Unit,
    onGesture: (pan: Offset, zoom: Float) -> Unit,
    onEnd: () -> Unit
) {
    awaitEachGesture {
        var previousCentroid: Offset? = null
        var previousSpan = 0f
        var isActive = false

        while (true) {
            val event = awaitPointerEvent()
            val pressedChanges = event.changes.filter { it.pressed }

            if (pressedChanges.size < 2) {
                if (isActive) {
                    onEnd()
                    isActive = false
                }
                previousCentroid = null
                previousSpan = 0f
                if (pressedChanges.isEmpty()) break
                continue
            }

            if (!isActive) {
                onStart()
                isActive = true
            }

            val centroid = pressedChanges.centroid()
            val span = pressedChanges.averageDistanceTo(centroid)
            val lastCentroid = previousCentroid
            val lastSpan = previousSpan

            if (lastCentroid != null && lastSpan > 0f && span > 0f) {
                val zoom = (span / lastSpan).takeIf { it.isFinite() } ?: 1f
                val pan = centroid - lastCentroid
                if (pan != Offset.Zero || zoom != 1f) {
                    onGesture(pan, zoom)
                    pressedChanges.forEach { it.consume() }
                }
            }

            previousCentroid = centroid
            previousSpan = span
        }
    }
}

private fun List<PointerInputChange>.centroid(): Offset {
    var x = 0f
    var y = 0f
    forEach {
        x += it.position.x
        y += it.position.y
    }
    return Offset(x / size, y / size)
}

private fun List<PointerInputChange>.averageDistanceTo(centroid: Offset): Float {
    var totalDistance = 0f
    forEach {
        val dx = it.position.x - centroid.x
        val dy = it.position.y - centroid.y
        totalDistance += sqrt(dx * dx + dy * dy)
    }
    return totalDistance / size
}

// 裁切区域亮度 key：uri + crop 参数(scale/offset/rotation) + 容器/图片尺寸 + 区域(text/icon)。
// 亮度值存「原始区域亮度」（不含 brightness 后置叠加）于 LuminanceStore（磁盘+内存镜像），
// cold-start 同步命中 → 首帧色彩正确无闪。
private fun cropLuminanceKey(
    uri: Uri?,
    transform: WallpaperTransform,
    containerSize: IntSize,
    imageSize: IntSize,
    icon: Boolean
): String? {
    if (uri == null || containerSize.width <= 0 || imageSize.width <= 0) return null
    return "$uri:${transform.scale}:${transform.offsetX}:${transform.offsetY}:${transform.rotationDegrees}:" +
        "${containerSize.width}x${containerSize.height}:${imageSize.width}x${imageSize.height}:${if (icon) "I" else "T"}"
}

private fun computeRegionLuminance(
    bitmap: Bitmap,
    containerSize: IntSize,
    imageSize: IntSize,
    transform: WallpaperTransform,
    density: Float
): Float? {
    if (containerSize.width <= 0 || containerSize.height <= 0 || imageSize.width <= 0 || imageSize.height <= 0) return null
    return try {
        val baseScale = maxOf(
            containerSize.width.toFloat() / imageSize.width.toFloat(),
            containerSize.height.toFloat() / imageSize.height.toFloat()
        )
        val currentScale = baseScale * transform.scale

        val textTopPx = 16f * density
        val textBottomPx = 40f * density
        val textLeftPx = (containerSize.width - 200f * density) / 2f
        val textRightPx = (containerSize.width + 200f * density) / 2f

        val transX = transform.offsetX * containerSize.width
        val transY = transform.offsetY * containerSize.height
        val imageScreenStartX = containerSize.width / 2f + transX - (imageSize.width * currentScale) / 2f
        val imageScreenStartY = containerSize.height / 2f + transY - (imageSize.height * currentScale) / 2f

        val startU = ((textLeftPx - imageScreenStartX) / (imageSize.width * currentScale)).coerceIn(0f, 1f)
        val startV = ((textTopPx - imageScreenStartY) / (imageSize.height * currentScale)).coerceIn(0f, 1f)
        val endU = ((textRightPx - imageScreenStartX) / (imageSize.width * currentScale)).coerceIn(0f, 1f)
        val endV = ((textBottomPx - imageScreenStartY) / (imageSize.height * currentScale)).coerceIn(0f, 1f)

        val bStartX = (startU * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val bStartY = (startV * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
        val bEndX = (endU * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val bEndY = (endV * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)

        val w = (bEndX - bStartX + 1).coerceAtLeast(1)
        val h = (bEndY - bStartY + 1).coerceAtLeast(1)
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, bStartX, bStartY, w, h)

        val stepX = maxOf(1, w / 10)
        val stepY = maxOf(1, h / 5)
        var r = 0L; var g = 0L; var b = 0L
        var count = 0
        for (col in 0 until w step stepX) {
            for (row in 0 until h step stepY) {
                val pixel = pixels[row * w + col]
                r += android.graphics.Color.red(pixel)
                g += android.graphics.Color.green(pixel)
                b += android.graphics.Color.blue(pixel)
                count++
            }
        }

        if (count > 0) 0.299f * (r / count) + 0.587f * (g / count) + 0.114f * (b / count) else null
    } catch (e: Exception) {
        null
    }
}

private fun computeIconRegionLuminance(
    bitmap: Bitmap,
    containerSize: IntSize,
    imageSize: IntSize,
    transform: WallpaperTransform,
    density: Float
): Float? {
    if (containerSize.width <= 0 || containerSize.height <= 0 || imageSize.width <= 0 || imageSize.height <= 0) return null
    return try {
        val baseScale = maxOf(
            containerSize.width.toFloat() / imageSize.width.toFloat(),
            containerSize.height.toFloat() / imageSize.height.toFloat()
        )
        val currentScale = baseScale * transform.scale

        // 右下角图标区域：padding 12dp + 图标 24dp，取 48dp 正方形感知区域
        val regionSize = 48f * density
        val iconRightPx = containerSize.width.toFloat()
        val iconBottomPx = containerSize.height.toFloat()
        val iconLeftPx = iconRightPx - regionSize
        val iconTopPx = iconBottomPx - regionSize

        val transX = transform.offsetX * containerSize.width
        val transY = transform.offsetY * containerSize.height
        val imageScreenStartX = containerSize.width / 2f + transX - (imageSize.width * currentScale) / 2f
        val imageScreenStartY = containerSize.height / 2f + transY - (imageSize.height * currentScale) / 2f

        val startU = ((iconLeftPx - imageScreenStartX) / (imageSize.width * currentScale)).coerceIn(0f, 1f)
        val startV = ((iconTopPx - imageScreenStartY) / (imageSize.height * currentScale)).coerceIn(0f, 1f)
        val endU = ((iconRightPx - imageScreenStartX) / (imageSize.width * currentScale)).coerceIn(0f, 1f)
        val endV = ((iconBottomPx - imageScreenStartY) / (imageSize.height * currentScale)).coerceIn(0f, 1f)

        val bStartX = (startU * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val bStartY = (startV * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
        val bEndX = (endU * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val bEndY = (endV * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)

        val w = (bEndX - bStartX + 1).coerceAtLeast(1)
        val h = (bEndY - bStartY + 1).coerceAtLeast(1)
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, bStartX, bStartY, w, h)

        val stepX = maxOf(1, w / 6)
        val stepY = maxOf(1, h / 6)
        var r = 0L; var g = 0L; var b = 0L
        var count = 0
        for (col in 0 until w step stepX) {
            for (row in 0 until h step stepY) {
                val pixel = pixels[row * w + col]
                r += android.graphics.Color.red(pixel)
                g += android.graphics.Color.green(pixel)
                b += android.graphics.Color.blue(pixel)
                count++
            }
        }

        if (count > 0) 0.299f * (r / count) + 0.587f * (g / count) + 0.114f * (b / count) else null
    } catch (e: Exception) {
        null
    }
}

/**
 * 视频帧 GPU 渲染层：MediaCodec → SurfaceTexture(OES) → GL 着色器 → TextureView Surface。
 * GL 内不做裁切（传 IDENTITY transform），所有 scale/offset/rotation 在 graphicsLayer 上完成，
 * 与 ElasticWallpaperImage 数学一致。触摸穿透到底层手势组件。
 */
@Composable
private fun VideoSurfaceLayer(
    videoFile: File,
    transform: WallpaperTransform,
    onCompleted: () -> Unit,
    startPositionUs: Long = 0L,
    onPlayerReady: ((com.xz.wallflip.domain.livewallpaper.VideoGlPlayer) -> Unit)? = null,
    onFirstFrame: (() -> Unit)? = null,
    onTextureViewReady: ((android.view.TextureView) -> Unit)? = null,
    coverBitmap: android.graphics.Bitmap? = null,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val cw = constraints.maxWidth
        val ch = constraints.maxHeight
        if (cw <= 0 || ch <= 0) return@BoxWithConstraints

        val videoInfo = remember(videoFile) { readVideoDisplayInfo(videoFile) }
        if (videoInfo.displayW <= 0 || videoInfo.displayH <= 0) return@BoxWithConstraints

        val density = LocalDensity.current
        val baseScale = maxOf(cw.toFloat() / videoInfo.displayW, ch.toFloat() / videoInfo.displayH)
        val drawnW = with(density) { (videoInfo.displayW * baseScale).toDp() }
        val drawnH = with(density) { (videoInfo.displayH * baseScale).toDp() }

        val player = remember { com.xz.wallflip.domain.livewallpaper.VideoGlPlayer() }
        val glThread = remember { com.xz.wallflip.domain.livewallpaper.WallpaperGlThread() }
        val latestOnCompleted by rememberUpdatedState(onCompleted)
        val latestBrightness by rememberUpdatedState(transform.brightness)
        // 容器固定全屏尺寸（动画由外层 graphicsLayer 缩放），TextureView 始终全屏渲染。
        // 打开瞬间首帧未到的 ~130ms 用 cover 打底，首帧一到即切到视频，全程不再依赖动画进度。
        var firstFrameReady by remember { mutableStateOf(false) }
        val videoVisible = coverBitmap == null || firstFrameReady

        DisposableEffect(videoFile) {
            onDispose {
                player.release()
                glThread.release()
            }
        }

        // 打底位图：与下方 TextureView 完全相同的 requiredWidth/Height + graphicsLayer，逐像素对齐
        if (coverBitmap != null && !videoVisible) {
            androidx.compose.foundation.Image(
                bitmap = coverBitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.Center)
                    .requiredWidth(drawnW)
                    .requiredHeight(drawnH)
                    .graphicsLayer {
                        scaleX = transform.scale
                        scaleY = transform.scale
                        translationX = transform.offsetX * cw.toFloat()
                        translationY = transform.offsetY * ch.toFloat()
                        rotationZ = transform.rotationDegrees
                    },
                contentScale = ContentScale.Crop
            )
        }

        AndroidView(
            modifier = Modifier
                .align(Alignment.Center)
                .requiredWidth(drawnW)
                .requiredHeight(drawnH)
                .graphicsLayer {
                    scaleX = transform.scale
                    scaleY = transform.scale
                    translationX = transform.offsetX * cw.toFloat()
                    translationY = transform.offsetY * ch.toFloat()
                    rotationZ = transform.rotationDegrees
                    // 视频可见前（动画中/首帧未到）隐藏 TextureView，露出打底图
                    alpha = if (coverBitmap != null && !videoVisible) 0f else 1f
                },
            factory = { ctx ->
                android.view.TextureView(ctx).apply {
                    isOpaque = false
                    setOnTouchListener { _, _ -> false }
                    onTextureViewReady?.invoke(this)
                    surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                        private var surface: android.view.Surface? = null
                        override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, w: Int, h: Int) {
                            val s = android.view.Surface(st)
                            surface = s
                            android.util.Log.i("SEEKDBG", "VideoSurfaceLayer available ${w}x${h} startUs=$startPositionUs")
                            val identityTransform = WallpaperTransform(brightness = latestBrightness)
                            glThread.start(s, w, h)
                            player.start(
                                glThread = glThread,
                                videoFile = videoFile,
                                targetW = w,
                                targetH = h,
                                transform = identityTransform,
                                onCompleted = { latestOnCompleted() },
                                startPositionUs = startPositionUs,
                                onFirstRendered = {
                                    firstFrameReady = true
                                    onFirstFrame?.invoke()
                                }
                            )
                            onPlayerReady?.invoke(player)
                        }
                        override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, w: Int, h: Int) {
                            android.util.Log.i("SEEKDBG", "VideoSurfaceLayer sizeChanged ${w}x${h}")
                            glThread.updateViewport(w, h)
                        }
                        override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean {
                            player.release()
                            glThread.release()
                            surface?.release()
                            surface = null
                            return true
                        }
                        override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) {}
                    }
                }
            }
        )
    }
}

private data class VideoDisplayInfo(val displayW: Int, val displayH: Int, val rotation: Int)

private fun readVideoDisplayInfo(file: File): VideoDisplayInfo = try {
    android.media.MediaMetadataRetriever().use { r ->
        r.setDataSource(file.absolutePath)
        val w = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val h = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val rot = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (rot == 90 || rot == 270) VideoDisplayInfo(h, w, rot) else VideoDisplayInfo(w, h, rot)
    }
} catch (_: Exception) { VideoDisplayInfo(0, 0, 0) }