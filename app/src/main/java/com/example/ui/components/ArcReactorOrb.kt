package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.OrbState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanSoft
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.VoidNavy
import kotlin.math.cos
import kotlin.math.sin

/**
 * Precision wireframe Iron Man Mark-VII Arc Reactor microphone core.
 * Thin luminous hairlines, telemetry degree ticks, triangular inner reticle, restrained glow.
 */
@Composable
fun ArcReactorOrb(
    orbState: OrbState,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 172.dp
) {
    val infinite = rememberInfiniteTransition(label = "arc_hud")

    val slowRot by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    OrbState.THINKING -> 2600
                    OrbState.LISTENING -> 6000
                    else -> 18000
                },
                easing = LinearEasing
            )
        ),
        label = "slow_rot"
    )

    val counterRot by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    OrbState.THINKING -> 1900
                    OrbState.SPEAKING -> 4500
                    else -> 12000
                },
                easing = LinearEasing
            )
        ),
        label = "counter_rot"
    )

    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    OrbState.LISTENING -> 520
                    OrbState.SPEAKING -> 620
                    OrbState.THINKING -> 760
                    else -> 2400
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "core_pulse"
    )

    val smoothRms by animateFloatAsState(
        targetValue = if (orbState == OrbState.LISTENING) rmsLevel else 0f,
        animationSpec = tween(90),
        label = "rms_level"
    )

    val accent: Color
    val statusDesc: String
    when (orbState) {
        OrbState.IDLE -> {
            accent = ArcCyan
            statusDesc = "Tap to talk to Saathi"
        }
        OrbState.LISTENING -> {
            accent = ArcCyanSoft
            statusDesc = "Listening, tap to stop"
        }
        OrbState.THINKING -> {
            accent = AmberGold
            statusDesc = "Saathi is processing"
        }
        OrbState.SPEAKING -> {
            accent = SuccessMint
            statusDesc = "Saathi is speaking, tap to stop"
        }
        OrbState.ERROR -> {
            accent = DangerCoral
            statusDesc = "Error occurred, tap to retry"
        }
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(orbSize)
            .clip(CircleShape)
            .semantics { contentDescription = statusDesc }
            .testTag("mic_orb_button")
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = accent),
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Canvas(modifier = Modifier.size(orbSize)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f

            // Restrained atmospheric core glow (not cartoonish neon blob)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.22f + smoothRms * 0.22f),
                        accent.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR
                ),
                radius = maxR,
                center = center
            )

            // Crosshair reference lines extending to outer hairline
            val axisOuter = maxR * 0.96f
            val axisInner = maxR * 0.87f
            for (deg in listOf(0f, 90f, 180f, 270f)) {
                val rad = Math.toRadians(deg.toDouble())
                drawLine(
                    color = accent.copy(alpha = 0.55f),
                    start = Offset(center.x + (axisInner * cos(rad)).toFloat(), center.y + (axisInner * sin(rad)).toFloat()),
                    end = Offset(center.x + (axisOuter * cos(rad)).toFloat(), center.y + (axisOuter * sin(rad)).toFloat()),
                    strokeWidth = 1.1.dp.toPx()
                )
            }

            // Ultra-thin outer reference circle
            drawCircle(
                color = accent.copy(alpha = 0.22f),
                radius = maxR * 0.90f,
                center = center,
                style = Stroke(width = 0.7.dp.toPx())
            )

            // Outer precision sweeping arcs (3 segments)
            val outerR = maxR * (0.83f + smoothRms * 0.05f)
            rotate(degrees = slowRot, pivot = center) {
                val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Butt)
                val arcSize = Size(outerR * 2f, outerR * 2f)
                val topLeft = Offset(center.x - outerR, center.y - outerR)
                for (i in 0 until 3) {
                    drawArc(
                        color = accent.copy(alpha = 0.85f),
                        startAngle = i * 120f + 12f,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = stroke
                    )
                }
            }

            // 36 crisp telemetry degree ticks
            val tickOuter = maxR * 0.76f
            rotate(degrees = -slowRot * 0.35f, pivot = center) {
                for (i in 0 until 36) {
                    val isMajor = i % 3 == 0
                    val rIn = if (isMajor) maxR * 0.66f else maxR * 0.70f
                    val rad = Math.toRadians((i * 10).toDouble())
                    drawLine(
                        color = accent.copy(alpha = if (isMajor) 0.75f else 0.28f),
                        start = Offset(center.x + (rIn * cos(rad)).toFloat(), center.y + (rIn * sin(rad)).toFloat()),
                        end = Offset(center.x + (tickOuter * cos(rad)).toFloat(), center.y + (tickOuter * sin(rad)).toFloat()),
                        strokeWidth = if (isMajor) 1.3.dp.toPx() else 0.7.dp.toPx()
                    )
                }
            }

            // Counter-rotating dashed arc ring
            val midR = maxR * 0.60f
            rotate(degrees = counterRot, pivot = center) {
                val arcSize = Size(midR * 2f, midR * 2f)
                val topLeft = Offset(center.x - midR, center.y - midR)
                val s = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Butt)
                for (i in 0 until 6) {
                    drawArc(
                        color = accent.copy(alpha = if (i % 2 == 0) 0.7f else 0.25f),
                        startAngle = i * 60f + 6f,
                        sweepAngle = 42f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = s
                    )
                }
            }

            // Stark triangular inverted wireframe reticle inside ring
            val triR = maxR * 0.50f * pulse
            val triPath = Path().apply {
                for (k in 0 until 3) {
                    val deg = 90.0 + k * 120.0
                    val rad = Math.toRadians(deg)
                    val x = center.x + (triR * cos(rad)).toFloat()
                    val y = center.y + (triR * sin(rad)).toFloat()
                    if (k == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(
                path = triPath,
                color = accent.copy(alpha = 0.42f),
                style = Stroke(width = 1.0.dp.toPx())
            )

            // Dark metallic core housing with luminous hairline rim
            val coreR = maxR * (0.37f + smoothRms * 0.04f)
            drawCircle(
                color = VoidNavy.copy(alpha = 0.92f),
                radius = coreR,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                    center = center,
                    radius = coreR
                ),
                radius = coreR,
                center = center
            )
            drawCircle(
                color = accent,
                radius = coreR,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        val icon = when (orbState) {
            OrbState.IDLE -> Icons.Rounded.Mic
            OrbState.LISTENING -> Icons.Rounded.GraphicEq
            OrbState.THINKING -> Icons.Rounded.GraphicEq
            OrbState.SPEAKING -> Icons.AutoMirrored.Rounded.VolumeUp
            OrbState.ERROR -> Icons.Rounded.PriorityHigh
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(orbSize * 0.22f)
        )
    }
}
