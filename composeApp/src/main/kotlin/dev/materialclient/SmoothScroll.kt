package dev.materialclient

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.sign

/** Плавная прокрутка колёсиком: список мягко доезжает до нужного места. */
internal fun Modifier.smoothWheel(state: ScrollableState): Modifier = composed {
    val scope = rememberCoroutineScope()
    val left = remember { floatArrayOf(0f) } // сколько ещё осталось проехать
    pointerInput(state) {
        var job: Job? = null
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                // Ctrl + колесо меняет масштаб интерфейса, его не трогаем.
                if (event.type != PointerEventType.Scroll || event.keyboardModifiers.isCtrlPressed) continue
                val delta = event.changes.first().scrollDelta.y
                if (delta == 0f) continue
                event.changes.forEach { it.consume() }
                if (sign(delta) != sign(left[0])) left[0] = 0f // сменили направление
                left[0] += delta * 90.dp.toPx()
                job?.cancel()
                job = scope.launch {
                    state.scroll {
                        var before = 0f
                        animate(0f, left[0], animationSpec = tween(220, easing = LinearOutSlowInEasing)) { value, _ ->
                            val step = value - before
                            before = value
                            scrollBy(step)
                            left[0] -= step
                        }
                    }
                    left[0] = 0f
                }
            }
        }
    }
}
