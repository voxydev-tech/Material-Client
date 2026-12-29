package dev.materialclient

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Волнистое кольцо загрузки. [progress] 0 — сколько скачано, ещё неизвестно: тогда дуга крутится. */
@Composable
internal fun WavyRing(progress: Float, color: Color, track: Color, modifier: Modifier) {
    val phase by rememberInfiniteTransition(label = "wave").animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "phase"
    )
    Canvas(modifier) {
        val amp = 1.4.dp.toPx()
        val width = 3.dp.toPx()
        val radius = size.minDimension / 2 - amp - width / 2
        val known = progress > 0f
        val start = if (known) -PI / 2 else phase.toDouble()
        val sweep = 2 * PI * if (known) progress.coerceIn(0f, 1f) else 0.3f
        drawCircle(track, radius, style = Stroke(width))
        val path = Path()
        val steps = 160
        for (i in 0..steps) {
            val a = start + sweep * i / steps
            val r = radius + amp * sin(10 * a + phase).toFloat()
            val x = center.x + r * cos(a).toFloat()
            val y = center.y + r * sin(a).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round))
    }
}

/** Волна вокруг кнопки-«пилюли» любого размера, бежит, пока идёт загрузка. */
@Composable
internal fun WavyOutline(color: Color, modifier: Modifier) {
    val phase by rememberInfiniteTransition(label = "outline").animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "phase"
    )
    Canvas(modifier) {
        val amp = 1.4.dp.toPx()
        // Кнопка на 4 dp ниже своего места сверху и снизу, волна идёт чуть снаружи неё.
        val left = -3.dp.toPx()
        val top = 1.dp.toPx()
        val w = size.width - 2 * left
        val h = size.height - 2 * top
        val r = h / 2.0
        val straight = (w - h).toDouble().coerceAtLeast(0.0)
        val arc = PI * r
        val total = 2 * straight + 2 * arc
        val waves = (total / 14.dp.toPx()).toInt().coerceAtLeast(8) // целое число, чтобы не было шва
        val path = Path()
        val steps = waves * 16
        for (i in 0 until steps) {
            val d = total * i / steps
            // Точка на краю «пилюли» и направление наружу.
            val x: Double
            val y: Double
            val angle: Double
            when {
                d < straight -> { x = r + d; y = 0.0; angle = -PI / 2 }
                d < straight + arc -> { angle = -PI / 2 + (d - straight) / r; x = r + straight + r * cos(angle); y = r + r * sin(angle) }
                d < 2 * straight + arc -> { x = r + straight - (d - straight - arc); y = h.toDouble(); angle = PI / 2 }
                else -> { angle = PI / 2 + (d - 2 * straight - arc) / r; x = r + r * cos(angle); y = r + r * sin(angle) }
            }
            val wave = amp * sin(2 * PI * waves * i / steps - phase)
            val px = (left + x + wave * cos(angle)).toFloat()
            val py = (top + y + wave * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        drawPath(path, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
    }
}
