package com.puzzlebench.ai.altitudtracker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.ui.theme.isDarkTheme

private const val DRAWING_WIDTH = 390f
private const val DRAWING_HEIGHT = 884f

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

/** Ground that rises over the lower part of the screen, from the farthest hill to the nearest. */
private val hills = listOf(
    path("M0,700C90,660 160,710 250,670C315,642 355,620 390,635L390,884L0,884Z"),
    path("M0,760C110,730 195,775 290,735C340,714 368,705 390,715L390,884L0,884Z"),
)

/** Lines of a topographic map: two around a summit over the top corner, and one that follows the hills. */
private class Contour(val width: Dp, val dashed: Boolean, val path: Path)

private val contours = listOf(
    Contour(1.5.dp, false, path("M230,-20C215,65 265,135 340,165C365,175 382,182 405,186")),
    Contour(1.25.dp, true, path("M185,-20C165,95 235,185 335,220C362,230 382,236 405,240")),
    Contour(1.25.dp, false, path("M-15,650C75,615 155,660 245,625C315,598 355,578 405,592")),
)

/** Background of every screen: a gradient, faint hills with topographic lines, and a soft light of color [glow] at the top. */
@Composable
fun AmbientBackground(glow: Color, content: @Composable BoxScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dark = isDarkTheme
    val bottom = if (dark) {
        scheme.surfaceContainer
    } else {
        scheme.secondaryContainer.copy(alpha = 0.4f).compositeOver(scheme.background)
    }
    val light by animateColorAsState(glow.copy(alpha = 0.2f), tween(500))
    val line = scheme.primary.copy(alpha = if (dark) 0.15f else 0.09f)
    val hill = line.copy(alpha = line.alpha * 0.35f)

    CompositionLocalProvider(LocalContentColor provides scheme.onSurface) {
        Box(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(scheme.background, scheme.surfaceContainerLow, bottom))),
        ) {
            Canvas(Modifier.matchParentSize()) {
                hills.forEach { drawPath(stretched(it), hill) }
                contours.forEach { drawContour(it, line) }
                drawGlow(light)
            }
            content()
        }
    }
}

/** The [path] of the drawing, stretched to fill the screen. The width of the lines does not change. */
private fun DrawScope.stretched(path: Path) = Path().apply {
    addPath(path)
    transform(Matrix().apply { scale(size.width / DRAWING_WIDTH, size.height / DRAWING_HEIGHT) })
}

private fun DrawScope.drawContour(contour: Contour, color: Color) {
    val dash = if (contour.dashed) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 8.dp.toPx())) else null
    drawPath(
        stretched(contour.path),
        color,
        style = Stroke(contour.width.toPx(), cap = StrokeCap.Round, pathEffect = dash),
    )
}

/** It fades little by little, like a blurred circle, so that no edge is seen. */
private fun DrawScope.drawGlow(color: Color) {
    val center = Offset(size.width / 2, 64.dp.toPx())
    val radius = 320.dp.toPx()
    fun stop(at: Float, strength: Float) = at to color.copy(alpha = color.alpha * strength)
    drawCircle(
        Brush.radialGradient(
            stop(0f, 0.96f),
            stop(0.125f, 0.93f),
            stop(0.25f, 0.83f),
            stop(0.375f, 0.65f),
            stop(0.5f, 0.42f),
            stop(0.625f, 0.21f),
            stop(0.75f, 0.08f),
            stop(0.875f, 0.02f),
            stop(1f, 0f),
            center = center,
            radius = radius,
        ),
        radius,
        center,
    )
}
