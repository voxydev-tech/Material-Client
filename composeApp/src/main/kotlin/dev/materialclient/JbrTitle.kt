package dev.materialclient

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import com.jetbrains.JBR
import com.jetbrains.WindowDecorations

/**
 * Своя шапка средствами JetBrains Runtime: окно остаётся обычным окном Windows,
 * поэтому анимации, прилипание к краям и растягивание делает сама система.
 * На другой Java [supported] равно false и работает прежняя самодельная шапка.
 */
internal object JbrTitle {
    private val decorations: WindowDecorations? = try {
        if (CUSTOM_FRAME && System.getProperty("os.name", "").startsWith("Windows", ignoreCase = true)) {
            JBR.getWindowDecorations()
        } else null
    } catch (_: Throwable) {
        null
    }
    private var bar: WindowDecorations.CustomTitleBar? = null

    val supported: Boolean get() = decorations != null

    fun install(window: java.awt.Frame) {
        val api = decorations ?: return
        val titleBar = api.createCustomTitleBar()
        titleBar.setHeight(46f)
        titleBar.putProperty("controls.visible", false) // кнопки у нас свои
        api.setCustomTitleBar(window, titleBar)
        bar = titleBar
    }

    /** Пустое место шапки: говорим системе, что это заголовок, за него можно тащить. */
    fun dragArea(modifier: Modifier): Modifier = modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent()
                bar?.forceHitTest(false)
            }
        }
    }
}
