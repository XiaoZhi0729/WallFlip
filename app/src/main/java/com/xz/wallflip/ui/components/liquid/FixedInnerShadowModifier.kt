package com.xz.wallflip.ui.components.liquid

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.isRenderEffectSupported
import com.kyant.backdrop.shadow.InnerShadow
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/** 液态按钮按压形变参数。InnerShadow 与按钮本体共用同一套变换，保证两者形变一致。 */
internal data class LiquidDeform(
    val scaleX: Float,
    val scaleY: Float,
    val translationX: Float,
    val translationY: Float,
)

/**
 * 计算液态按钮的按压形变（缩放 + 位移）。
 * 与 LiquidButton 的 graphicsLayer layerBlock 完全一致，供内阴影复用以同步形变。
 */
internal fun Density.liquidButtonDeform(
    size: Size,
    pressProgress: Float,
    offset: Offset,
): LiquidDeform {
    val width = size.width
    val height = size.height
    val scale = lerp(1f, 1f + 6f.dp.toPx() / height, pressProgress)

    val maxOffset = size.minDimension
    val initialDerivative = 0.05f
    val translationX = maxOffset * tanh(initialDerivative * offset.x / maxOffset)
    val translationY = maxOffset * tanh(initialDerivative * offset.y / maxOffset)

    val maxDragScale = 4f.dp.toPx() / height
    val offsetAngle = atan2(offset.y, offset.x)
    val scaleX = scale +
            maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension) *
            (width / height).fastCoerceAtMost(1f)
    val scaleY = scale +
            maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension) *
            (height / width).fastCoerceAtMost(1f)

    return LiquidDeform(scaleX, scaleY, translationX, translationY)
}

/**
 * 修复 kyant backdrop 库 InnerShadowNode 的 bug：
 * onAttach() 创建新 GraphicsLayer 后未重置 prevRadius，
 * 导致 movableContentOf 迁移（导航 push/pop）后 BlurEffect 不再被设置，
 * 内阴影变成硬边未模糊的黑色弧形。
 *
 * 本 Modifier 在 onAttach 时重置 prevRadius = Float.NaN，确保新 layer 始终正确设置 blur；
 * 并对内阴影应用与按钮本体相同的按压形变，使两者作为同一图层一起缩放/位移。
 */
internal class FixedInnerShadowElement(
    val shape: () -> Shape,
    val shadow: () -> InnerShadow?,
    val pressProgress: () -> Float,
    val offset: () -> Offset,
) : ModifierNodeElement<FixedInnerShadowNode>() {

    override fun create(): FixedInnerShadowNode {
        return FixedInnerShadowNode(shape, shadow, pressProgress, offset)
    }

    override fun update(node: FixedInnerShadowNode) {
        node.shape = shape
        node.shadow = shadow
        node.pressProgress = pressProgress
        node.offset = offset
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "fixedInnerShadow"
        properties["shape"] = shape
        properties["shadow"] = shadow
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FixedInnerShadowElement) return false
        if (shape != other.shape) return false
        if (shadow != other.shadow) return false
        if (pressProgress != other.pressProgress) return false
        if (offset != other.offset) return false
        return true
    }

    override fun hashCode(): Int {
        var result = shape.hashCode()
        result = 31 * result + shadow.hashCode()
        result = 31 * result + pressProgress.hashCode()
        result = 31 * result + offset.hashCode()
        return result
    }
}

internal class FixedInnerShadowNode(
    var shape: () -> Shape,
    var shadow: () -> InnerShadow?,
    var pressProgress: () -> Float,
    var offset: () -> Offset,
) : DrawModifierNode, Modifier.Node() {

    override val shouldAutoInvalidate: Boolean = false

    private var shadowLayer: GraphicsLayer? = null
    private val paint = Paint()
    private val maskPaint = Paint().apply { blendMode = BlendMode.Clear }
    private var clipPath: Path? = null

    // 关键修复：此值在 onAttach 中重置为 NaN，确保新 layer 始终设置 renderEffect
    private var prevRadius = Float.NaN

    override fun ContentDrawScope.draw() {
        drawContent()

        if (!isRenderEffectSupported()) return
        val shadow = shadow() ?: return
        val shadowLayer = shadowLayer ?: return

        val size = size
        val density: Density = this
        val layoutDirection = layoutDirection

        val radius = shadow.radius.toPx()
        val offsetX = shadow.offset.x.toPx()
        val offsetY = shadow.offset.y.toPx()

        val outline = shape().createOutline(size, layoutDirection, density)
        val clipPath = if (outline is Outline.Rounded) {
            clipPath ?: Path().also { clipPath = it }
        } else {
            null
        }

        paint.color = shadow.color

        shadowLayer.alpha = shadow.alpha
        shadowLayer.blendMode = shadow.blendMode
        if (prevRadius != radius) {
            shadowLayer.renderEffect = if (radius > 0f) {
                BlurEffect(radius, radius, TileMode.Decal)
            } else {
                null
            }
            prevRadius = radius
        }
        // 在本地坐标系记录内阴影（未形变）
        shadowLayer.record {
            val canvas = drawContext.canvas
            canvas.save()
            clipOutline(canvas, outline, clipPath)
            canvas.drawOutline(outline, paint)
            canvas.translate(offsetX, offsetY)
            canvas.drawOutline(outline, maskPaint)
            canvas.translate(-offsetX, -offsetY)
            canvas.restore()
        }

        // 应用与按钮本体一致的按压形变（缩放绕中心 + 位移），保证两者一起形变
        val deform = density.liquidButtonDeform(size, pressProgress(), offset())
        withTransform({
            translate(deform.translationX, deform.translationY)
            scale(deform.scaleX, deform.scaleY)
        }) {
            val canvas = drawContext.canvas
            canvas.save()
            clipOutline(canvas, outline, clipPath)
            drawLayer(shadowLayer)
            canvas.restore()
        }
    }

    override fun onAttach() {
        val graphicsContext = requireGraphicsContext()
        shadowLayer = graphicsContext.createGraphicsLayer().apply {
            compositingStrategy = CompositingStrategy.Offscreen
        }
        // 🔧 关键修复：重置 prevRadius 迫使下一次 draw 重新设置 BlurEffect
        prevRadius = Float.NaN
    }

    override fun onDetach() {
        val graphicsContext = requireGraphicsContext()
        shadowLayer?.let { layer ->
            graphicsContext.releaseGraphicsLayer(layer)
            shadowLayer = null
        }
    }

    private fun clipOutline(canvas: androidx.compose.ui.graphics.Canvas, outline: Outline, path: Path?) {
        when (outline) {
            is Outline.Rectangle -> canvas.clipRect(outline.rect)
            is Outline.Rounded -> {
                path!!.rewind()
                path.addRoundRect(outline.roundRect)
                canvas.clipPath(path)
            }
            is Outline.Generic -> canvas.clipPath(outline.path)
        }
    }
}

/**
 * 应用修复后的内阴影效果，替代 drawBackdrop 的 innerShadow 参数。
 * @param pressProgress / offset 来自 InteractiveHighlight，用于让内阴影与按钮本体同步形变。
 */
internal fun Modifier.fixedInnerShadow(
    shape: () -> Shape,
    shadow: () -> InnerShadow?,
    pressProgress: () -> Float,
    offset: () -> Offset,
): Modifier = this.then(FixedInnerShadowElement(shape, shadow, pressProgress, offset))
