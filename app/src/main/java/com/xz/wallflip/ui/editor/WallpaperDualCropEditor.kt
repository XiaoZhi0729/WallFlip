package com.xz.wallflip.ui.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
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
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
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
import com.xz.wallflip.domain.livewallpaper.LivePhotoDecoder
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.util.ImageHelper
import android.widget.Toast
import com.xz.wallflip.data.model.SlowMotionMode
import com.xz.wallflip.util.VideoTrimmer
import com.xz.wallflip.util.MotionPhotoExtractor
import java.io.File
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
import top.yukonga.miuix.kmp.blur.isRenderEffectSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import com.xz.wallflip.ui.theme.WallFlipTheme
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.FilterQuality
import coil3.request.ImageRequest
import androidx.compose.foundation.layout.Spacer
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
        val dayLockState by dayViewModel.lockEditState.collectAsState()
        val dayDesktopState by dayViewModel.desktopEditState.collectAsState()
        val nightLockState by nightViewModel.lockEditState.collectAsState()
        val nightDesktopState by nightViewModel.desktopEditState.collectAsState()

        var showUnsavedDialog by remember { mutableStateOf(false) }
        var unsavedDialogMounted by remember { mutableStateOf(false) }

        var showVideoImportDialog by remember { mutableStateOf(false) }
        var videoImportDialogMounted by remember { mutableStateOf(false) }
        var videoImportProgress by remember { mutableFloatStateOf(0f) }
        var videoImportJob by remember { mutableStateOf<Job?>(null) }

        val hasChanges = remember {
            derivedStateOf { dayViewModel.hasChanges() || nightViewModel.hasChanges() }
        }
        BackHandler(enabled = hasChanges.value) {
            unsavedDialogMounted = true
            showUnsavedDialog = true
        }

        var currentMode by remember { mutableStateOf(initialMode) }
        var currentPage by remember { mutableIntStateOf(initialPage) }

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
                videoImportProgress = 0f
                videoImportDialogMounted = true
                showVideoImportDialog = true
                var cancelled = false
                val job = scope.launch(Dispatchers.IO) {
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
                            videoImportProgress = p * 0.33f
                        },
                        cancellationCheck = { cancelled }
                    )

                    if (!trimOk || cancelled) {
                        tempFile.delete()
                        trimmedFile.delete()
                        withContext(Dispatchers.Main) { showVideoImportDialog = false }
                        return@launch
                    }

                    // 慢动作处理占位（Step 7 接入），直接复制裁剪结果
                    videoImportProgress = 0.33f
                    tempFile.renameTo(trimmedFile)
                    videoImportProgress = 0.9f

                    if (cancelled) {
                        trimmedFile.delete()
                        withContext(Dispatchers.Main) { showVideoImportDialog = false }
                        return@launch
                    }

                    // 提取最后一帧
                    val lastFrameFileName = videoFileName.removeSuffix(".mp4") + ".jpg"
                    val lastFrameFile = File(livePhotosDir, lastFrameFileName)
                    val (imgW, imgH) = try {
                        android.media.MediaMetadataRetriever().use { retriever ->
                            retriever.setDataSource(trimmedFile.absolutePath)
                            val durStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                            val durMs = durStr?.toLongOrNull() ?: 3000L
                            val frameUs = (durMs - 100L).coerceAtLeast(0L) * 1000L
                            val rotationStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                            val rotation = rotationStr?.toIntOrNull() ?: 0
                            var bitmap = retriever.getFrameAtTime(frameUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST)
                            if (bitmap != null && rotation != 0) {
                                val matrix = android.graphics.Matrix().apply { postRotate(rotation.toFloat()) }
                                val rotated = android.graphics.Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                                bitmap.recycle()
                                bitmap = rotated
                            }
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
                        if (!cancelled) {
                            val frameUri = android.net.Uri.fromFile(lastFrameFile)
                            onVideo(frameUri, videoFileName, imgW, imgH)
                        }
                    }
                }
                videoImportJob = job
                job.invokeOnCompletion {
                    if (it != null) {
                        // 协程被取消或异常，清理
                    }
                }
                return
            }
            scope.launch(Dispatchers.IO) {
                val savedUri = ImageHelper.copyImageToInternalStorage(context, uri) ?: uri
                val videoFileName = MotionPhotoExtractor.extractVideo(context, savedUri)?.videoFileName
                currentState.livePhotoVideoFileName?.let { old ->
                    File(File(context.filesDir, "live_photos"), old).delete()
                }
                val (imgW, imgH) = try {
                    val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(savedUri)?.use {
                        android.graphics.BitmapFactory.decodeStream(it, null, opts)
                    }
                    Pair(opts.outWidth.coerceAtLeast(0), opts.outHeight.coerceAtLeast(0))
                } catch (_: Exception) {
                    Pair(0, 0)
                }
                withContext(Dispatchers.Main) { onImage(savedUri, videoFileName, imgW, imgH) }
            }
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
                .background(Color(0xFF1A1A1A))
                .layerBackdrop(effectSheetBackdrop)
                .onSizeChanged {
                    screenWidthPx = it.width
                    screenHeightPx = it.height
                }
        ) {
            androidx.compose.foundation.pager.VerticalPager(
                state = verticalPagerState,
                modifier = Modifier.fillMaxSize(),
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
                    onShowEffectSheet = { showEffectSheet = true },
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 0.dp)
                    .align(Alignment.TopCenter)
                    .alpha(panelAlpha),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditorChip(
                    text = "取消",
                    backgroundColor = Color(0xFF3E3E3E),
                    onClick = {
                        if (hasChanges.value) {
                            unsavedDialogMounted = true
                            showUnsavedDialog = true
                        } else {
                            syncVisitedTopIsLock()
                            nav.pop()
                        }
                    }
                )
                EditorChip(
                    text = "应用",
                    backgroundColor = if (hasWallpaper) Color(0xFF3382FF) else Color(0xFF3382FF).copy(alpha = 0.5f),
                    onClick = {
                        scope.launch {
                            dayViewModel.saveChanges(context, screenWidthPx, screenHeightPx)
                            nightViewModel.saveChanges(context, screenWidthPx, screenHeightPx)
                            syncVisitedTopIsLock()
                            nav.pop()
                        }
                    }
                )
            }

            if (unsavedDialogMounted) {
                OverlayDialog(
                    show = showUnsavedDialog,
                    title = "是否保存修改？",
                    titleColor = Color.White,
                    summary = "当前壁纸编辑已发生更改，是否保存此操作？",
                    summaryColor = Color.White,
                    backgroundColor = Color(0xFF242424),
                    exitDurationMillis = 500,
                    onDismissRequest = { showUnsavedDialog = false },
                    onDismissFinished = { unsavedDialogMounted = false },
                    content = {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                text = "不保存",
                                onClick = {
                                    showUnsavedDialog = false
                                    unsavedDialogMounted = false
                                    syncVisitedTopIsLock()
                                    nav.pop()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColors(
                                    color = Color(0xFF434343),
                                    textColor = Color.White
                                )
                            )
                            Spacer(Modifier.width(20.dp))
                            TextButton(
                                text = "保存",
                                onClick = {
                                    showUnsavedDialog = false
                                    scope.launch {
                                        dayViewModel.saveChanges(context, screenWidthPx, screenHeightPx)
                                        nightViewModel.saveChanges(context, screenWidthPx, screenHeightPx)
                                        syncVisitedTopIsLock()
                                        unsavedDialogMounted = false
                                        nav.pop()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColors(
                                    color = Color(0xFF3382FF),
                                    textColor = Color.White
                                )
                            )
                        }
                    }
                )
            }

            if (videoImportDialogMounted) {
                val progressSnapshot = videoImportProgress
                OverlayDialog(
                    show = showVideoImportDialog,
                    title = "正在导入视频",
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
    // 设为非 null → 触发 VideoSurfaceLayer 重组并启动 GPU 播放；播放结束/退出时设回 null。
    val videoPlayingFiles = remember { Array(2) { mutableStateOf<File?>(null) } }

    fun playPreviewVideo(page: Int, videoFile: File) {
        if (!videoFile.exists()) return
        videoPlayingFiles[page].value = videoFile
    }

    val currentPage = pagerState.currentPage
    val currentState = if (currentPage == 0) lockState else desktopState

    val livePhotoIconTints = remember {
        Array(2) { mutableStateOf(androidx.compose.ui.graphics.Color.White) }
    }

    val cornerRadiusDp = 28.dp
    val smoothRounding = MiuixTheme.smoothRounding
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
                Box(
                    modifier = Modifier
                        .alpha(if (page == currentPage) 1f else elementAlpha)
                        .fillMaxWidth(previewFrameWidthFraction)
                        .aspectRatio(previewAspectRatio)
                        .clip(screenShape)
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        .onGloballyPositioned {
                            if (page == currentPage) {
                                val rootY = it.positionInRoot().y.roundToInt()
                                previewTopPx = rootY - boxRootY
                                previewBottomPx = (rootY + it.size.height) - boxRootY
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
                        modifier = Modifier.fillMaxSize(),
                        hintAlpha = if (page == currentPage) elementAlpha else 1f,
                        onIconTintChange = { livePhotoIconTints[page].value = it },
                        overlayContent = {
                            val playingFile = videoPlayingFiles[page].value
                            if (pageState.livePhotoEnabled && playingFile != null) {
                                VideoSurfaceLayer(
                                    videoFile = playingFile,
                                    transform = pageState.transformFor(cropTarget),
                                    onCompleted = {
                                        videoPlayingFiles[page].value = null
                                    },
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
                                    if (!wasEnabled && pageState.livePhotoVideoFileName != null) {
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

                        translationX = -currentOffset * distancePx
                        alpha = (1f - absOffset * 2.5f).coerceIn(0f, 1f) * elementAlpha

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

                        translationX = -currentOffset * distancePx
                        alpha = (1f - absOffset * 2.5f).coerceIn(0f, 1f) * elementAlpha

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
private fun EditorChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MiuixTheme.colorScheme.surfaceVariant,
    onTextBottomPositioned: (Int) -> Unit = {}
) {
    Box(
        modifier = modifier
            .clip(miuixCapsuleShape())
            .background(backgroundColor)
            .clickable(
                onClick = onClick,
                role = androidx.compose.ui.semantics.Role.Button
            )
            .padding(horizontal = 28.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MiuixTheme.textStyles.body1,
            modifier = Modifier.onGloballyPositioned {
                val position = it.positionInRoot()
                onTextBottomPositioned((position.y + it.size.height).roundToInt())
            }
        )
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

    var isBackgroundLight by remember { mutableStateOf(false) }
    var isIconBackgroundLight by remember { mutableStateOf(false) }
    var sampledBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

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
        if (isGestureActive) return@LaunchedEffect
        kotlinx.coroutines.delay(32)
        val density = context.resources.displayMetrics.density
        val luminance = withContext(Dispatchers.Default) {
            computeRegionLuminance(bitmap, containerSize, imageSize, transform, density)
        }
        if (luminance != null) {
            isBackgroundLight = luminance + (transform.brightness * 255f) > 140f
        }
        val iconLuminance = withContext(Dispatchers.Default) {
            computeIconRegionLuminance(bitmap, containerSize, imageSize, transform, density)
        }
        if (iconLuminance != null) {
            isIconBackgroundLight = iconLuminance + (transform.brightness * 255f) > 140f
        }
    }

    val iconTint by androidx.compose.animation.animateColorAsState(
        targetValue = if (isIconBackgroundLight) androidx.compose.ui.graphics.Color(0xFF222222).copy(alpha = 0.8f)
        else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 300),
        label = "livePhotoIconTint"
    )

    SideEffect { onIconTintChange(iconTint) }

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
            val textColor by androidx.compose.animation.animateColorAsState(
                targetValue = if (isBackgroundLight) Color(0xFF222222).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.85f),
                animationSpec = androidx.compose.animation.core.tween(durationMillis = 300),
                label = "textColor"
            )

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
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val cw = constraints.maxWidth
        val ch = constraints.maxHeight
        if (cw <= 0 || ch <= 0) return@BoxWithConstraints

        val videoSize = remember(videoFile) { readVideoDisplaySize(videoFile) }
        val (vw, vh) = videoSize
        if (vw <= 0 || vh <= 0) return@BoxWithConstraints

        val density = LocalDensity.current
        val baseScale = maxOf(cw.toFloat() / vw, ch.toFloat() / vh)
        val drawnW = with(density) { (vw * baseScale).toDp() }
        val drawnH = with(density) { (vh * baseScale).toDp() }

        val player = remember { com.xz.wallflip.domain.livewallpaper.VideoGlPlayer() }
        val glThread = remember { com.xz.wallflip.domain.livewallpaper.WallpaperGlThread() }
        val latestOnCompleted by rememberUpdatedState(onCompleted)
        val latestBrightness by rememberUpdatedState(transform.brightness)

        DisposableEffect(videoFile) {
            onDispose {
                player.release()
                glThread.release()
            }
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
                },
            factory = { ctx ->
                android.view.TextureView(ctx).apply {
                    isOpaque = false
                    setOnTouchListener { _, _ -> false }
                    surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                        private var surface: android.view.Surface? = null
                        override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, w: Int, h: Int) {
                            val s = android.view.Surface(st)
                            surface = s
                            val identityTransform = WallpaperTransform(brightness = latestBrightness)
                            glThread.start(s, w, h)
                            player.start(
                                glThread = glThread,
                                videoFile = videoFile,
                                targetW = w,
                                targetH = h,
                                transform = identityTransform,
                                onCompleted = { latestOnCompleted() }
                            )
                        }
                        override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, w: Int, h: Int) {}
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

private fun readVideoDisplaySize(file: File): Pair<Int, Int> = try {
    android.media.MediaMetadataRetriever().use { r ->
        r.setDataSource(file.absolutePath)
        val w = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val h = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val rot = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (rot == 90 || rot == 270) h to w else w to h
    }
} catch (_: Exception) { 0 to 0 }