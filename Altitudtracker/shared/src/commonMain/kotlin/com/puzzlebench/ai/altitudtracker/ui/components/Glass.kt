package com.puzzlebench.ai.altitudtracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.ui.theme.isDarkTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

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
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val border = BorderStroke(1.dp, borderColor)
    Box(modifier, propagateMinConstraints = true) {
        if (raised) Box(Modifier.matchParentSize().glassShadow(shape))
        if (onClick == null) {
            Surface(shape = shape, color = color, contentColor = contentColor, border = border, content = content)
        } else {
            Surface(
                onClick,
                // Here and not in [modifier], so that screen readers find one button and not two.
                Modifier.semantics { role = Role.Button },
                enabled,
                shape,
                color,
                contentColor,
                border = border,
                content = content,
            )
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
fun AppIcon(
    icon: DrawableResource,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 24.dp,
) {
    Icon(painterResource(icon), contentDescription = null, modifier = modifier.size(size), tint = tint)
}
