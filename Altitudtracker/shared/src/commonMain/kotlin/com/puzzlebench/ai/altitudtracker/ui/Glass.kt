package com.puzzlebench.ai.altitudtracker.ui

import altitudtracker.shared.generated.resources.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** Route line over a drawing of 390 x 884: x and y of the start, and then of each curve. */
private class Contour(val width: Dp, val dashed: Boolean, vararg val points: Float)

private val contours = listOf(
    Contour(1.5.dp, true, -20f, 260f, 50f, 240f, 120f, 190f, 195f, 180f, 270f, 170f, 320f, 120f, 410f, 100f),
    Contour(1.dp, false, -20f, 310f, 70f, 290f, 140f, 240f, 210f, 230f, 280f, 220f, 330f, 180f, 410f, 160f),
    Contour(1.dp, false, -20f, 740f, 80f, 710f, 160f, 660f, 240f, 650f, 310f, 640f, 350f, 610f, 410f, 590f),
)

/** Background of every screen: a gradient, faint route lines and a soft light of color [glow]. */
@Composable
fun AmbientBackground(glow: Color, content: @Composable BoxScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dark = isDarkTheme
    val bottom = if (dark) scheme.surfaceContainer else scheme.secondaryContainer.copy(alpha = 0.4f).compositeOver(scheme.background)
    val light by animateColorAsState(glow.copy(alpha = if (dark) 0.22f else 0.25f), tween(500))
    val line = scheme.primary.copy(alpha = if (dark) 0.15f else 0.2f)

    CompositionLocalProvider(LocalContentColor provides scheme.onSurface) {
        Box(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(scheme.background, scheme.surfaceContainerLow, bottom))),
        ) {
            Canvas(Modifier.matchParentSize()) {
                contours.forEach { drawContour(it, line) }
                drawGlow(light)
            }
            content()
        }
    }
}

private fun DrawScope.drawContour(contour: Contour, color: Color) {
    fun x(index: Int) = contour.points[index] / 390f * size.width
    fun y(index: Int) = contour.points[index] / 884f * size.height

    val path = Path().apply {
        moveTo(x(0), y(1))
        for (i in 2 until contour.points.size step 6) {
            cubicTo(x(i), y(i + 1), x(i + 2), y(i + 3), x(i + 4), y(i + 5))
        }
    }
    val dash = if (contour.dashed) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 6.dp.toPx())) else null
    drawPath(path, color, style = Stroke(contour.width.toPx(), pathEffect = dash))
}

private fun DrawScope.drawGlow(color: Color) {
    val center = Offset(size.width / 2, 176.dp.toPx())
    val radius = 256.dp.toPx()
    scale(scaleX = 1f, scaleY = 0.8f, pivot = center) {
        drawCircle(
            Brush.radialGradient(
                0f to color,
                0.4f to color.copy(alpha = color.alpha * 0.8f),
                0.7f to color.copy(alpha = color.alpha * 0.25f),
                1f to color.copy(alpha = 0f),
                center = center,
                radius = radius,
            ),
            radius,
            center,
        )
    }
}

/**
 * Translucent surface with a bright edge. The background has no fine detail except the route lines,
 * so it looks frosted without the cost of a real blur.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    color: Color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkTheme) 0.7f else 0.8f),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = glassBorder(),
    raised: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val border = BorderStroke(1.dp, borderColor)
    Box(modifier, propagateMinConstraints = true) {
        if (raised) Box(Modifier.matchParentSize().glassShadow(shape))
        if (onClick == null) {
            Surface(shape = shape, color = color, contentColor = contentColor, border = border, content = content)
        } else {
            Surface(onClick, shape = shape, color = color, contentColor = contentColor, border = border, content = content)
        }
    }
}

@Composable
private fun glassBorder(): Color = with(MaterialTheme.colorScheme) {
    if (isDarkTheme) outlineVariant.copy(alpha = 0.4f) else surfaceBright.copy(alpha = 0.8f)
}

/** Shadow only around the shape: under a translucent surface it would show through. */
private fun Modifier.glassShadow(shape: Shape): Modifier = this
    .drawWithContent {
        val inside = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithContent)) }
        clipPath(inside, ClipOp.Difference) { this@drawWithContent.drawContent() }
    }
    .dropShadow(shape, Shadow(radius = 12.dp, color = Color.Black.copy(alpha = 0.12f), offset = DpOffset(0.dp, 4.dp)))

/** Icon in a colored square, at the start of a card. */
@Composable
fun IconTile(icon: DrawableResource, container: Color, content: Color, size: Dp, iconModifier: Modifier = Modifier) {
    Surface(Modifier.size(size), MaterialTheme.shapes.medium, container, content) {
        Box(contentAlignment = Alignment.Center) { AppIcon(icon, iconModifier) }
    }
}

/** Decorative icon: the text next to it already says the same. */
@Composable
fun AppIcon(icon: DrawableResource, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current, size: Dp = 24.dp) {
    Icon(painterResource(icon), contentDescription = null, modifier = modifier.size(size), tint = tint)
}
