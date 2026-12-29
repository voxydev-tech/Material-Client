package dev.materialclient

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.Month
import kotlin.math.sin
import kotlin.random.Random

/** Одна снежинка: все числа от 0 до 1, место на экране считается по времени. */
private class Flake(val x: Float, val y: Float, val size: Float, val speed: Float, val phase: Float)

private val winterMonths = setOf(Month.DECEMBER, Month.JANUARY, Month.FEBRUARY, Month.MARCH)

/** Снег поверх окна с декабря по март. Нажатиям не мешает. */
@Composable
internal fun SnowOverlay(enabled: Boolean, color: Color) {
    val window = LocalAppWindow.current
    // Свёрнутое окно или выключенный снег: ничего не считаем.
    if (!enabled || window?.state?.isMinimized == true || LocalDate.now().month !in winterMonths) return

    val flakes = remember {
        List(60) { Flake(Random.nextFloat(), Random.nextFloat(), Random.nextFloat(), Random.nextFloat(), Random.nextFloat() * 6.28f) }
    }
    var seconds by remember { mutableStateOf(0f) }
    // Пока вы в другом окне, снег замирает и не тратит процессор.
    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(focused) {
        if (!focused) return@LaunchedEffect
        var last = System.nanoTime()
        while (true) {
            delay(33) // около 30 кадров в секунду, этого снегу хватает
            val now = System.nanoTime()
            // Прибавляем только прошедшее время, чтобы после паузы снежинки не прыгали.
            seconds += (now - last) / 1_000_000_000f
            last = now
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        flakes.forEach { f ->
            val fall = (f.y + seconds * (0.03f + f.speed * 0.05f)) % 1f
            val sway = sin(seconds * 0.8f + f.phase) * 12.dp.toPx()
            drawCircle(
                color.copy(alpha = 0.25f + f.size * 0.35f),
                radius = (1f + f.size * 2f).dp.toPx(),
                center = Offset(f.x * size.width + sway, fall * (size.height + 12.dp.toPx()) - 6.dp.toPx())
            )
        }
    }
}
