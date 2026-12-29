package dev.materialclient

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import java.awt.Cursor
import java.awt.MouseInfo
import java.awt.Rectangle

/**
 * Опрашивает позицию курсора на экране каждые несколько миллисекунд, пока мышь зажата.
 * События Compose приходят только пока курсор над окном и отстают от движущегося окна, из-за чего перетаскивание «рвётся»;
 * опрос позиции даёт плавное движение с полной частотой кадров.
 */
private fun CoroutineScope.pollDrag(startX: Int, startY: Int, intervalMs: Long = 4, onMove: (dx: Int, dy: Int) -> Unit): Job = launch {
    var lastX = startX
    var lastY = startY
    while (isActive) {
        val p = MouseInfo.getPointerInfo()?.location
        if (p != null && (p.x != lastX || p.y != lastY)) {
            lastX = p.x; lastY = p.y
            onMove(p.x - startX, p.y - startY)
        }
        delay(intervalMs)
    }
}

// JNA создаёт прокси только для доступного интерфейса, поэтому он не private.
internal interface User32Api : com.sun.jna.Library {
    fun SetWindowPos(hWnd: com.sun.jna.Pointer, after: com.sun.jna.Pointer?, x: Int, y: Int, cx: Int, cy: Int, flags: Int): Int
    fun SetWindowRgn(hWnd: com.sun.jna.Pointer, region: com.sun.jna.Pointer?, redraw: Int): Int
}

internal interface Gdi32Api : com.sun.jna.Library {
    fun CreateRoundRectRgn(left: Int, top: Int, right: Int, bottom: Int, ellipseWidth: Int, ellipseHeight: Int): com.sun.jna.Pointer?
}

private val gdi32: Gdi32Api? by lazy {
    try {
        if (System.getProperty("os.name", "").startsWith("Windows", ignoreCase = true)) {
            com.sun.jna.Native.load("gdi32", Gdi32Api::class.java)
        } else null
    } catch (_: Throwable) {
        null
    }
}

/** Снимает область окна без перерисовки: на время изменения размера углы временно прямые, зато окно не дёргается. */
internal fun clearWindowRegion(window: java.awt.Window) {
    val user = user32 ?: return
    try {
        user.SetWindowRgn(com.sun.jna.Pointer(com.sun.jna.Native.getComponentID(window)), null, 0)
    } catch (_: Throwable) {
    }
}

/** Просит Windows 11 самой скруглить окно: тогда углы не пропадают при растягивании. */
internal fun applyRoundedCorners(window: java.awt.Window) {
    if (!System.getProperty("os.name", "").startsWith("Windows", ignoreCase = true)) return
    try {
        val hwnd = com.sun.jna.Pointer(com.sun.jna.Native.getComponentID(window))
        val api = com.sun.jna.Native.load("dwmapi", DwmWindowApi::class.java)
        api.DwmSetWindowAttribute(hwnd, 33, com.sun.jna.ptr.IntByReference(2), 4) // 2 = скруглять
    } catch (_: Throwable) {
    }
}

private val user32: User32Api? by lazy {
    try {
        if (System.getProperty("os.name", "").startsWith("Windows", ignoreCase = true)) {
            com.sun.jna.Native.load("user32", User32Api::class.java)
        } else null
    } catch (_: Throwable) {
        null
    }
}

/**
 * Двигает окно напрямую через Windows (SetWindowPos), не дожидаясь потока интерфейса: через AWT движение выходило ~20 раз в секунду.
 * Без системной функции окно двигается обычным setLocation.
 */
private fun CoroutineScope.dragWindow(window: java.awt.Window, startX: Int, startY: Int): Job = launch(Dispatchers.Default) {
    val loc = window.location
    val api = user32
    val hwnd = try { com.sun.jna.Pointer(com.sun.jna.Native.getComponentID(window)) } catch (_: Throwable) { null }
    // AWT считает координаты в «логических» пикселях, SetWindowPos — в физических.
    val scale = try { window.graphicsConfiguration.defaultTransform.scaleX } catch (_: Throwable) { 1.0 }
    pollDrag(startX, startY) { dx, dy ->
        if (api != null && hwnd != null) {
            // SWP_NOSIZE | SWP_NOZORDER | SWP_NOACTIVATE | SWP_ASYNCWINDOWPOS
            api.SetWindowPos(hwnd, null, Math.round((loc.x + dx) * scale).toInt(), Math.round((loc.y + dy) * scale).toInt(), 0, 0, 0x4015)
        } else {
            javax.swing.SwingUtilities.invokeLater { window.setLocation(loc.x + dx, loc.y + dy) }
        }
    }.join()
}

/** Изменение размера окна напрямую через Windows в фоновом потоке (см. [dragWindow]). */
private fun CoroutineScope.resizeWindow(
    window: java.awt.Window, startX: Int, startY: Int,
    left: Boolean, right: Boolean, top: Boolean, bottom: Boolean
): Job = launch(Dispatchers.Default) {
    val b = window.bounds
    val min = window.minimumSize
    val api = user32
    val hwnd = try { com.sun.jna.Pointer(com.sun.jna.Native.getComponentID(window)) } catch (_: Throwable) { null }
    val scale = try { window.graphicsConfiguration.defaultTransform.scaleX } catch (_: Throwable) { 1.0 }
    // Размер меняем не чаще ~60 раз в секунду: на каждый шаг интерфейс перестраивается и перерисовывается, и очередь шагов давала рывки.
    pollDrag(startX, startY, 16) { dx, dy ->
        var nx = b.x; var ny = b.y; var nw = b.width; var nh = b.height
        if (left) { nx = b.x + dx; nw = b.width - dx }
        if (right) nw = b.width + dx
        if (top) { ny = b.y + dy; nh = b.height - dy }
        if (bottom) nh = b.height + dy
        if (nw < min.width) { if (left) nx = b.x + b.width - min.width; nw = min.width }
        if (nh < min.height) { if (top) ny = b.y + b.height - min.height; nh = min.height }
        if (api != null && hwnd != null) {
            // SWP_NOZORDER | SWP_NOACTIVATE | SWP_ASYNCWINDOWPOS
            api.SetWindowPos(
                hwnd, null,
                Math.round(nx * scale).toInt(), Math.round(ny * scale).toInt(),
                Math.round(nw * scale).toInt(), Math.round(nh * scale).toInt(), 0x4014
            )
        } else {
            javax.swing.SwingUtilities.invokeLater { window.setBounds(nx, ny, nw, nh) }
        }
    }.join()
}

/** Разворачивает окно, оставляя панель задач видимой. */
private fun maximize(ctl: AppWindowControls) {
    ctl.scope.window.maximizedBounds = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
    ctl.state.placement = WindowPlacement.Maximized
}

/** Окно приложения для собственной шапки: перетаскивание, свернуть, развернуть, закрыть. */
internal class AppWindowControls(val scope: FrameWindowScope, val state: WindowState, val close: () -> Unit)

internal val LocalAppWindow = staticCompositionLocalOf<AppWindowControls?> { null }

/** Собственная шапка окна вместо системной: тянется мышью, двойной клик разворачивает окно. */
@Composable
internal fun AppTitleBar(textColor: Color, accent: Color) {
    // Значки и подложка чуть окрашены в цвет темы, как в плеере.
    val iconColor = lerp(textColor, accent, 0.15f).copy(alpha = 0.85f)
    val pillColor = textColor.copy(alpha = 0.11f)
    val ctl = LocalAppWindow.current ?: return
    val maximized = ctl.state.placement == WindowPlacement.Maximized
    val toggleMax = {
        if (maximized) ctl.state.placement = WindowPlacement.Floating
        else if (JbrTitle.supported) ctl.state.placement = WindowPlacement.Maximized
        else maximize(ctl)
    }
    val dragScope = rememberCoroutineScope()
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        // Слева боковая панель со своим логотипом: её не перекрываем, чтобы она оставалась кликабельной.
        Spacer(Modifier.width(68.dp))
        // Перетаскивание окна за пустую часть шапки (своя реализация: не зависит от версии Compose).
        if (JbrTitle.supported) {
            // Тащит, разворачивает и прилепляет окно сама Windows.
            Box(JbrTitle.dragArea(Modifier.weight(1f).fillMaxHeight()))
        } else Box(
            Modifier.weight(1f).fillMaxHeight()
                .pointerInput(maximized) { detectTapGestures(onDoubleTap = { toggleMax() }) }
                .pointerInput(maximized) {
                    awaitPointerEventScope {
                        var job: Job? = null
                        try { while (true) {
                            val e = awaitPointerEvent()
                            when (e.type) {
                                PointerEventType.Press -> if (!maximized && e.buttons.isPrimaryPressed) {
                                    val p = MouseInfo.getPointerInfo().location
                                    job?.cancel()
                                    job = dragScope.dragWindow(ctl.scope.window, p.x, p.y)
                                }
                                PointerEventType.Move -> if (job != null && !e.buttons.isPrimaryPressed) {
                                    val snap = MouseInfo.getPointerInfo().location.y <= 2
                                    job?.cancel(); job = null
                                    if (snap) maximize(ctl)
                                }
                                PointerEventType.Release -> {
                                    // Как в Windows: отпустили у верхнего края экрана — на весь экран.
                                    val snap = job != null && MouseInfo.getPointerInfo().location.y <= 2
                                    job?.cancel(); job = null
                                    if (snap) maximize(ctl)
                                }
                                else -> {}
                            }
                        } } finally {
                            // Иначе после двойного клика окно могло бы ездить за мышью.
                            job?.cancel()
                        }
                    }
                }
        )
        // Тёмная «таблетка» с кнопками, как в плеере. Полупрозрачная, поэтому берёт оттенок темы.
        Row(
            Modifier.offset(y = 3.dp).padding(end = 7.dp).height(34.dp)
                .background(pillColor, CircleShape)
                .border(1.dp, textColor.copy(alpha = 0.08f), CircleShape)
                .padding(horizontal = 1.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WinButton(WinGlyph.MINIMIZE, iconColor, textColor.copy(alpha = 0.14f)) { ctl.state.isMinimized = true }
            WinButton(if (maximized) WinGlyph.RESTORE else WinGlyph.MAXIMIZE, iconColor, textColor.copy(alpha = 0.14f)) { toggleMax() }
            WinButton(WinGlyph.CLOSE, iconColor, Color(0xFFFFB4AB)) { ctl.close() }
        }
    }
}

private enum class WinGlyph { MINIMIZE, MAXIMIZE, RESTORE, CLOSE }

@Composable
private fun WinButton(glyph: WinGlyph, tint: Color, hoverBg: Color, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    Box(
        Modifier.width(46.dp).fillMaxHeight()
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(source)
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Подсветка при наведении — вытянутый овал, плавно появляется и гаснет, как в плеере.
        val glow by animateColorAsState(if (hovered) hoverBg else hoverBg.copy(alpha = 0f), tween(180))
        Box(Modifier.fillMaxSize().padding(2.dp).background(glow, CircleShape))
        val c by animateColorAsState(
            if (glyph == WinGlyph.CLOSE && hovered) Color(0xFF690005) else tint, tween(180)
        )
        Canvas(Modifier.size(9.dp)) {
            val s = Stroke(width = 1.2.dp.toPx())
            val w = size.width
            when (glyph) {
                WinGlyph.MINIMIZE -> drawLine(c, Offset(0f, w / 2), Offset(w, w / 2), s.width)
                WinGlyph.MAXIMIZE -> drawRoundRect(c, Offset(0.5f, 0.5f), Size(w - 1f, w - 1f), CornerRadius(2.dp.toPx()), style = s)
                WinGlyph.RESTORE -> {
                    drawRect(c, Offset(0.5f, 2.5f), Size(w - 3f, w - 3f), style = s)
                    drawLine(c, Offset(2.5f, 2.5f), Offset(2.5f, 0.5f), s.width)
                    drawLine(c, Offset(2.5f, 0.5f), Offset(w - 0.5f, 0.5f), s.width)
                    drawLine(c, Offset(w - 0.5f, 0.5f), Offset(w - 0.5f, w - 2.5f), s.width)
                    drawLine(c, Offset(w - 0.5f, w - 2.5f), Offset(w - 2.5f, w - 2.5f), s.width)
                }
                WinGlyph.CLOSE -> {
                    drawLine(c, Offset(0f, 0f), Offset(w, w), s.width)
                    drawLine(c, Offset(w, 0f), Offset(0f, w), s.width)
                }
            }
        }
    }
}

/** Тонкие полосы по краям окна: без системной рамки размер меняется только ими. */
@Composable
internal fun BoxScope.ResizeHandles(window: java.awt.Window) {
    val scope = rememberCoroutineScope()
    // Верхняя полоса и углы тоньше, чтобы почти не перекрывать кнопки окна справа сверху.
    val t = 4.dp
    val c = 10.dp
    // left, right, top, bottom, курсор
    @Composable
    fun handle(mod: Modifier, align: Alignment, left: Boolean, right: Boolean, top: Boolean, bottom: Boolean, cursor: Int) {
        Box(
            Modifier.align(align).then(mod)
                .pointerHoverIcon(PointerIcon(Cursor.getPredefinedCursor(cursor)))
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        var job: Job? = null
                        while (true) {
                            val e = awaitPointerEvent()
                            when (e.type) {
                                PointerEventType.Press -> {
                                    val p = MouseInfo.getPointerInfo().location
                                    job?.cancel()
                                    job = scope.resizeWindow(window, p.x, p.y, left, right, top, bottom)
                                }
                                PointerEventType.Move -> if (job != null && !e.buttons.isPrimaryPressed) { job?.cancel(); job = null }
                                PointerEventType.Release -> { job?.cancel(); job = null }
                                else -> {}
                            }
                        }
                    }
                }
        )
    }
    handle(Modifier.fillMaxHeight().width(t), Alignment.CenterStart, true, false, false, false, Cursor.W_RESIZE_CURSOR)
    handle(Modifier.fillMaxHeight().width(t), Alignment.CenterEnd, false, true, false, false, Cursor.E_RESIZE_CURSOR)
    handle(Modifier.fillMaxWidth().height(t), Alignment.TopCenter, false, false, true, false, Cursor.N_RESIZE_CURSOR)
    handle(Modifier.fillMaxWidth().height(t), Alignment.BottomCenter, false, false, false, true, Cursor.S_RESIZE_CURSOR)
    handle(Modifier.size(c), Alignment.TopStart, true, false, true, false, Cursor.NW_RESIZE_CURSOR)
    handle(Modifier.size(c), Alignment.TopEnd, false, true, true, false, Cursor.NE_RESIZE_CURSOR)
    handle(Modifier.size(c), Alignment.BottomStart, true, false, false, true, Cursor.SW_RESIZE_CURSOR)
    handle(Modifier.size(c), Alignment.BottomEnd, false, true, false, true, Cursor.SE_RESIZE_CURSOR)
}

/** Тонкая рамка вокруг окна, чтобы без системной шапки края были видны на любом фоне. */
@Composable
internal fun WindowOutline(shape: androidx.compose.ui.graphics.Shape) {
    Box(Modifier.fillMaxSize().border(1.dp, Color.White.copy(alpha = 0.10f), shape))
}

/** Красит системную шапку Windows 11 в цвета темы. На Windows 10 ничего не происходит. */
internal fun applyCaptionColor(background: Color, text: Color) {
    if (!System.getProperty("os.name", "").startsWith("Windows", ignoreCase = true)) return
    // Windows ждёт цвет в порядке синий-зелёный-красный.
    fun colorRef(c: Color) = com.sun.jna.ptr.IntByReference(
        (Math.round(c.blue * 255) shl 16) or (Math.round(c.green * 255) shl 8) or Math.round(c.red * 255)
    )
    try {
        val window = java.awt.Frame.getFrames().firstOrNull { it.title == "Material Client" && it.isShowing } ?: return
        val hwnd = com.sun.jna.Pointer(com.sun.jna.Native.getComponentID(window))
        val api = com.sun.jna.Native.load("dwmapi", DwmWindowApi::class.java)
        api.DwmSetWindowAttribute(hwnd, 35, colorRef(background), 4) // фон шапки
        api.DwmSetWindowAttribute(hwnd, 36, colorRef(text), 4) // текст шапки
    } catch (_: Throwable) {
    }
}
