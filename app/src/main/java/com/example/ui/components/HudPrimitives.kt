package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.BorderCyan
import com.example.ui.theme.CardNavy
import com.example.ui.theme.CodeMonoFont

/**
 * Chamfered tactical HUD panel shape with crisp diagonal corner cuts.
 */
@Composable
fun rememberHudCutShape(cut: Dp = 8.dp): GenericShape {
    val cutPx = with(LocalDensity.current) { cut.toPx() }
    return remember(cutPx) {
        GenericShape { size, _ ->
            val c = cutPx.coerceAtMost(size.minDimension / 4f)
            moveTo(c, 0f)
            lineTo(size.width - c, 0f)
            lineTo(size.width, c)
            lineTo(size.width, size.height - c)
            lineTo(size.width - c, size.height)
            lineTo(c, size.height)
            lineTo(0f, size.height - c)
            lineTo(0f, c)
            close()
        }
    }
}

/**
 * Draws a clean hairline border plus glowing Iron Man-style corner reticle ticks.
 */
fun Modifier.hudBrackets(
    borderColor: Color = BorderCyan,
    accentColor: Color = ArcCyan,
    bracketLength: Dp = 10.dp,
    borderWidth: Dp = 0.8.dp,
    bracketWidth: Dp = 1.6.dp
): Modifier = drawWithContent {
        drawContent()
        val bw = borderWidth.toPx()
        val cw = bracketWidth.toPx()
        val len = bracketLength.toPx().coerceAtMost(size.minDimension * 0.25f)
        val w = size.width
        val h = size.height

        // Subtle hairline perimeter
        drawLine(borderColor, Offset(0f, 0f), Offset(w, 0f), strokeWidth = bw)
        drawLine(borderColor, Offset(w, 0f), Offset(w, h), strokeWidth = bw)
        drawLine(borderColor, Offset(w, h), Offset(0f, h), strokeWidth = bw)
        drawLine(borderColor, Offset(0f, h), Offset(0f, 0f), strokeWidth = bw)

        // Glowing corner L-ticks
        val ac = accentColor.copy(alpha = 0.88f)
        // Top-left
        drawLine(ac, Offset(0f, 0f), Offset(len, 0f), strokeWidth = cw, cap = StrokeCap.Square)
        drawLine(ac, Offset(0f, 0f), Offset(0f, len), strokeWidth = cw, cap = StrokeCap.Square)
        // Top-right
        drawLine(ac, Offset(w - len, 0f), Offset(w, 0f), strokeWidth = cw, cap = StrokeCap.Square)
        drawLine(ac, Offset(w, 0f), Offset(w, len), strokeWidth = cw, cap = StrokeCap.Square)
        // Bottom-left
        drawLine(ac, Offset(0f, h - len), Offset(0f, h), strokeWidth = cw, cap = StrokeCap.Square)
        drawLine(ac, Offset(0f, h), Offset(len, h), strokeWidth = cw, cap = StrokeCap.Square)
        // Bottom-right
        drawLine(ac, Offset(w - len, h), Offset(w, h), strokeWidth = cw, cap = StrokeCap.Square)
        drawLine(ac, Offset(w, h - len), Offset(w, h), strokeWidth = cw, cap = StrokeCap.Square)
    }

@Composable
fun HudPanel(
    modifier: Modifier = Modifier,
    containerColor: Color = CardNavy,
    borderColor: Color = BorderCyan.copy(alpha = 0.7f),
    accentColor: Color = ArcCyan,
    content: @Composable () -> Unit
) {
    val shape = rememberHudCutShape(cut = 6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .hudBrackets(borderColor = borderColor, accentColor = accentColor)
    ) {
        content()
    }
}

@Composable
fun HudHairlineDivider(
    modifier: Modifier = Modifier,
    color: Color = BorderCyan.copy(alpha = 0.65f)
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .background(color)
    )
}

@Composable
fun HudSectionHeader(
    title: String,
    techCode: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .background(ArcCyan)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = techCode,
            fontFamily = CodeMonoFont,
            style = MaterialTheme.typography.labelSmall,
            color = ArcCyan.copy(alpha = 0.75f)
        )
    }
}

@Composable
fun HudStatusDot(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .hudBrackets(borderColor = color.copy(alpha = 0.45f), accentColor = color, bracketLength = 5.dp, bracketWidth = 1.2.dp)
            .background(color.copy(alpha = 0.08f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontFamily = CodeMonoFont,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}
