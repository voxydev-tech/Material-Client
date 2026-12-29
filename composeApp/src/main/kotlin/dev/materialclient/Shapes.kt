package dev.materialclient

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Волнистый круг в духе фигур Material: [lobes] — сколько «лепестков», [depth] — насколько они глубокие. */
internal class BlobShape(private val lobes: Int, private val depth: Float) : Shape {
    fun path(size: Size) = Path().apply {
        val steps = 180
        for (i in 0..steps) {
            val a = 2 * PI * i / steps
            val r = 1f - depth + depth * cos(lobes * a).toFloat()
            val x = size.width / 2 * (1 + r * cos(a - PI / 2).toFloat())
            val y = size.height / 2 * (1 + r * sin(a - PI / 2).toFloat())
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) = Outline.Generic(path(size))
}

internal val Cookie = BlobShape(9, 0.045f)
internal val Clover = BlobShape(4, 0.11f)
internal val Sunny = BlobShape(8, 0.08f)

/** У каждой сборки своя фигура, и она не меняется между запусками. */
internal fun shapeFor(name: String): BlobShape = listOf(Cookie, Clover, Sunny)[name.hashCode().mod(3)]

/** Крупные бледные фигуры на фоне. Они неподвижны, поэтому почти не нагружают компьютер. */
internal fun Modifier.materialBackdrop(color: Color): Modifier = drawBehind {
    fun blob(shape: BlobShape, centerX: Float, centerY: Float, side: Float) {
        translate(centerX - side / 2, centerY - side / 2) {
            drawPath(shape.path(Size(side, side)), color.copy(alpha = 0.08f))
        }
    }
    val unit = size.minDimension
    blob(Sunny, size.width * 0.94f, size.height * 0.08f, unit * 0.55f)
    blob(Clover, size.width * 0.06f, size.height * 0.92f, unit * 0.45f)
    blob(Cookie, size.width * 0.72f, size.height * 0.66f, unit * 0.32f)
}

private val iconColors = listOf(
    Color(0xFFFFB86B), Color(0xFF8FD694), Color(0xFF8EC5FF), Color(0xFFD7A8FF),
    Color(0xFFFF9EBB), Color(0xFF7FE0D4), Color(0xFFF2D974)
)

/** Цвет значка, если пользователь не выбрал свой. Зависит от названия и не меняется. */
internal fun autoIconColor(name: String): Color = iconColors[(name.hashCode() / 3).mod(iconColors.size)]
