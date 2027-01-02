package com.puzzlebench.ai.altitudtracker.ui.connect

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val SCENE_WIDTH = 200f
private const val SCENE_HEIGHT = 100f
private const val LOOP_MILLIS = 6000

// Moments of the loop, from 0 to 1. It ends linked, which is also what a phone without animations shows.
private const val JUMP_OUT = 0.05f
private const val WALK = 0.17f
private const val JUMP_IN = 0.63f
private const val LINKED = 0.74f

private const val GROUND_Y = 86f
private const val WALK_FROM = 66f
private const val WALK_TO = 134f
private const val STEPS = 3
private const val BUDDY_SCALE = 0.8f
private const val SCALE_IN_PHONE = 0.42f
private val DeviceCenter = Offset(25f, 72f)
private val PhoneCenter = Offset(175f, 56f)

// The colors and shapes of Buddy are those of the app icon: design/icon/build_icon.py.
private val Sky = Color(0xFF1B5E7A)
private val Hill = Color(0xFF246C89)
private val Night = Color(0xFF003548)
private val Amber = Color(0xFFF8BA7A)
private val Body = Color(0xFF94CEEE)
private val Leg = Color(0xFF5FA8CC)
private val Boot = Color(0xFFD9532C)
private val Cream = Color(0xFFFFEEE0)
private val Case = Color(0xFFE8EEF2)
private val Linked = Color(0xFF2E9E5B)

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

private val Hills = path("M0,74Q30,52 62,68T128,62T200,70V100H0z")
private val Peak = path("M-5,-38Q0,-46 5,-38L23.5,-6Q27,0 20,0L-20,0Q-27,0 -23.5,-6z")
private val Snow =
    path("M-5,-38Q0,-46 5,-38L12.5,-25Q9,-21 5.5,-24.5Q2,-27.5 -1.5,-24Q-5,-20.5 -8,-24Q-10.5,-26.5 -12.5,-25z")
private val Smile = path("M-2.8,-9.6Q2.3,-4 7.4,-9.6")
private val BootUpper = path("M-3.2,0L3.2,0L3.4,3.6Q8.6,4.2 8.8,8.6L-3.6,8.6z")
private val BootSole = path("M-4,8.2L9.4,8.2L9.4,10.8L2.4,10.8L1.6,9.9L0,9.9L-0.4,10.8L-4,10.8z")
private val BootLaces = path("M1.2,3.2L3.6,2.8M2,5.4L4.8,4.4")
private val Check = path("M-3,0.2L-0.9,2.4L3.2,-2.2")

/**
 * Buddy comes out of the device, walks to the phone and moves into the app: what linking does. It
 * waits next to the device while not [playing]. Decorative, so screen readers skip it.
 */
@Composable
fun BuddyScene(playing: Boolean, modifier: Modifier = Modifier) {
    val progress = if (playing) {
        rememberInfiniteTransition()
            .animateFloat(0f, 1f, infiniteRepeatable(tween(LOOP_MILLIS, easing = LinearEasing)))
    } else {
        remember { mutableFloatStateOf(WALK) }
    }
    Canvas(modifier.aspectRatio(SCENE_WIDTH / SCENE_HEIGHT).clip(MaterialTheme.shapes.large).background(Sky)) {
        withTransform({ scale(size.width / SCENE_WIDTH, size.width / SCENE_WIDTH, Offset.Zero) }) {
            drawLinking(progress.value)
        }
    }
}

/** How much of the part between [from] and [to] has passed, from 0 to 1. */
private fun Float.part(from: Float, to: Float) = ((this - from) / (to - from)).coerceIn(0f, 1f)

private fun mix(from: Float, to: Float, part: Float) = from + (to - from) * part

private fun DrawScope.drawLinking(time: Float) {
    // The end of the previous loop fades while Buddy gets ready.
    val linked = if (time < JUMP_OUT) 1 - time.part(0f, JUMP_OUT) else time.part(LINKED, LINKED + 0.05f)
    val out = time.part(JUMP_OUT, WALK)
    val walk = time.part(WALK, JUMP_IN)
    val jumpIn = time.part(JUMP_IN, LINKED)

    drawCircle(Amber, 7f, Offset(118f, 20f))
    drawPath(Hills, Hill)
    drawRect(Night, Offset(0f, GROUND_Y - 6), Size(SCENE_WIDTH, SCENE_HEIGHT))

    val buddyX = when {
        time < WALK -> mix(DeviceCenter.x, WALK_FROM, out)
        time < JUMP_IN -> mix(WALK_FROM, WALK_TO, walk)
        else -> mix(WALK_TO, PhoneCenter.x, jumpIn)
    }
    for (x in 54..142 step 11) { // the road lights up behind Buddy
        val lit = if (time < JUMP_OUT) {
            linked
        } else if (x < buddyX) {
            1f
        } else {
            0f
        }
        drawLine(
            Amber.copy(alpha = 0.3f + 0.7f * lit),
            Offset(x.toFloat(), 94f),
            Offset(x + 5f, 94f),
            1.6f,
            StrokeCap.Round,
        )
    }

    drawDevice(signal = time.part(0f, WALK))
    drawPhone(linked, buddy = if (time < LINKED) linked else 1f)

    if (time < JUMP_OUT || time >= LINKED) return // inside the device or the phone
    val feet = GROUND_Y - 11.3f * BUDDY_SCALE - 5 * BUDDY_SCALE // the base of the body when the boots touch the ground
    val y = when {
        time < WALK -> mix(DeviceCenter.y, feet, out) - 26 * sin(PI.toFloat() * out)
        time < JUMP_IN -> feet
        else -> mix(feet, PhoneCenter.y + 8, jumpIn) - 20 * sin(PI.toFloat() * jumpIn)
    }
    val size = BUDDY_SCALE * if (time < JUMP_IN) mix(0.15f, 1f, out) else mix(1f, SCALE_IN_PHONE / BUDDY_SCALE, jumpIn)
    drawBuddy(buddyX, y, size, walk * STEPS)
}

private fun DrawScope.drawBuddy(x: Float, y: Float, scale: Float, step: Float, legs: Boolean = true) {
    val bob = if (legs) 1.4f * abs(sin(2 * PI.toFloat() * step)) else 0f
    withTransform({
        translate(x, y)
        scale(scale, scale, Offset.Zero)
    }) {
        if (legs) {
            drawLeg(-6f, step + 0.5f)
            drawLeg(6f, step)
        }
        withTransform({
            translate(0f, -bob)
            rotate(if (legs) 3f else 0f, Offset.Zero)
        }) {
            drawPath(Peak, Body)
            drawPath(Snow, Color.White)
            drawCircle(Night, 2.5f, Offset(-4f, -15.5f))
            drawCircle(Night, 2.5f, Offset(8.5f, -15.5f))
            drawPath(Smile, Night, style = line(2.5f))
        }
    }
}

/** For half of the [step] the boot stays on the ground, and for the other half it swings forward. */
private fun DrawScope.drawLeg(hip: Float, step: Float) {
    // The boot on the ground moves back as fast as Buddy advances, so that it does not slide.
    val reach = (WALK_TO - WALK_FROM) / STEPS / BUDDY_SCALE / 4
    val phase = step % 1f
    val swing = (phase - 0.5f).coerceAtLeast(0f) * 2
    val onGround = phase < 0.5f
    val ankle = Offset(
        hip / 2 + if (onGround) mix(reach, -reach, phase * 2) else mix(-reach, reach, swing),
        5 - 5 * sin(PI.toFloat() * swing),
    )
    drawLine(Leg, Offset(hip, -3f), ankle, 5f, StrokeCap.Round)
    withTransform({
        translate(ankle.x, ankle.y)
        rotate(if (onGround) 0f else 24 * sin(PI.toFloat() * swing) * (1 - 1.5f * swing), Offset.Zero)
    }) {
        drawPath(BootUpper, Boot)
        drawPath(BootSole, Cream)
        drawLine(Cream, Offset(-3.4f, 0f), Offset(3.4f, 0f), 2f, StrokeCap.Round)
        drawPath(BootLaces, Cream, style = line(0.9f))
    }
}

private fun DrawScope.drawDevice(signal: Float) {
    val corner = Offset(DeviceCenter.x - 18, GROUND_Y - 28)
    if (signal in 0.01f..0.99f) {
        for (wave in 0..1) { // Bluetooth waves
            val radius = 6 + 7 * wave + 5 * signal
            drawArc(
                Color.White.copy(alpha = 1 - signal),
                -130f,
                80f,
                false,
                Offset(DeviceCenter.x - radius, corner.y - radius),
                Size(2 * radius, 2 * radius),
                style = line(1.8f),
            )
        }
    }
    drawRoundRect(Case, corner, Size(36f, 28f), CornerRadius(5f))
    drawRoundRect(Color(0xFF0B1114), corner + Offset(4f, 4f), Size(28f, 15f), CornerRadius(2f))
    withTransform({
        // the display shows Buddy at home
        translate(DeviceCenter.x, corner.y + 17)
        scale(0.27f, 0.27f, Offset.Zero)
    }) {
        drawPath(Peak, Body, style = line(4f))
        drawPath(Snow, Body)
    }
    drawCircle(Leg, 1.6f, Offset(DeviceCenter.x, corner.y + 23.5f))
}

/** [linked] lights the screen and [buddy] is the size of Buddy inside, both from 0 to 1. */
private fun DrawScope.drawPhone(linked: Float, buddy: Float) {
    val corner = Offset(PhoneCenter.x - 16, PhoneCenter.y - 30)
    drawRoundRect(Case, corner, Size(32f, 60f), CornerRadius(6f))
    val screen = corner + Offset(2.5f, 2.5f)
    drawRoundRect(Night, screen, Size(27f, 55f), CornerRadius(4f))
    drawRoundRect(Leg.copy(alpha = linked), screen, Size(27f, 55f), CornerRadius(4f))
    drawLine(
        Case,
        Offset(PhoneCenter.x - 4, screen.y + 3.5f),
        Offset(PhoneCenter.x + 4, screen.y + 3.5f),
        2f,
        StrokeCap.Round,
    )
    if (buddy == 0f) return
    drawBuddy(PhoneCenter.x, PhoneCenter.y + 8, SCALE_IN_PHONE * buddy, 0f, legs = false)
    withTransform({
        translate(PhoneCenter.x + 14, corner.y + 4)
        scale(linked, linked, Offset.Zero)
    }) {
        drawCircle(Color.White, 8f, Offset.Zero)
        drawCircle(Linked, 6.6f, Offset.Zero)
        drawPath(Check, Color.White, style = line(1.8f))
    }
}

private fun line(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
