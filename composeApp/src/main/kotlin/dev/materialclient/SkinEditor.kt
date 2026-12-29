package dev.materialclient

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.max
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import java.awt.FileDialog
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

private enum class SkinTool { PENCIL, ERASER, FILL, PICKER }

/** Зона скина на текстуре 64×64: [overlay] — второй слой (шляпа, куртка, рукава, штаны). */
private class SkinZone(val x: Int, val y: Int, val w: Int, val h: Int, val overlay: Boolean)

private object SkinLayout {
    // Лицевые стороны каждой части: голова 8×8, тело 8×12, рука и нога 4×12.
    // Все зоны для скинов 64×64 (классические руки шириной 4).
    private fun box(x: Int, y: Int, w: Int, h: Int, d: Int, overlay: Boolean, dx: Int = 0, dy: Int = 0) = listOf(
        SkinZone(x + d + dx, y + dy, w, d, overlay),
        SkinZone(x + d + w + dx, y + dy, w, d, overlay),
        SkinZone(x + dx, y + d + dy, d, h, overlay),
        SkinZone(x + d + dx, y + d + dy, w, h, overlay),
        SkinZone(x + d + w + dx, y + d + dy, d, h, overlay),
        SkinZone(x + d + w + d + dx, y + d + dy, w, h, overlay)
    )

    val zones: List<SkinZone> =
        box(0, 0, 8, 8, 8, false) + box(32, 0, 8, 8, 8, true) +                // голова, шляпа
            box(16, 16, 8, 12, 4, false) + box(16, 32, 8, 12, 4, true) +      // тело, куртка
            box(40, 16, 4, 12, 4, false) + box(40, 32, 4, 12, 4, true) +      // правая рука
            box(32, 48, 4, 12, 4, false) + box(48, 48, 4, 12, 4, true) +      // левая рука
            box(0, 16, 4, 12, 4, false) + box(0, 32, 4, 12, 4, true) +        // правая нога
            box(16, 48, 4, 12, 4, false) + box(0, 48, 4, 12, 4, true)         // левая нога

    private fun fill(px: IntArray, x: Int, y: Int, w: Int, h: Int, argb: Int) {
        for (yy in y until y + h) for (xx in x until x + w) px[yy * 64 + xx] = argb
    }

    /** Простой стартовый скин: кожа, футболка, штаны, ботинки. Слой поверх пустой. */
    fun template(): IntArray {
        val px = IntArray(64 * 64)
        val skin = 0xFFE0B08A.toInt()
        val hair = 0xFF4A3223.toInt()
        val shirt = 0xFF3FA7D6.toInt()
        val pants = 0xFF3B4A8C.toInt()
        val shoes = 0xFF444444.toInt()
        for (z in zones.filter { !it.overlay }) fill(px, z.x, z.y, z.w, z.h, skin)
        // Волосы: верх головы и по бокам.
        fill(px, 8, 0, 16, 8, hair)
        fill(px, 8, 8, 8, 2, hair); fill(px, 0, 8, 8, 3, hair); fill(px, 16, 8, 16, 3, hair)
        // Глаза.
        px[12 * 64 + 10] = 0xFFFFFFFF.toInt(); px[12 * 64 + 11] = 0xFF3355AA.toInt()
        px[12 * 64 + 13] = 0xFF3355AA.toInt(); px[12 * 64 + 14] = 0xFFFFFFFF.toInt()
        // Тело и рукава.
        fill(px, 16, 16, 24, 16, shirt); fill(px, 16, 20, 24, 12, shirt)
        fill(px, 40, 16, 16, 4, shirt); fill(px, 40, 20, 16, 4, shirt)
        fill(px, 32, 48, 16, 4, shirt); fill(px, 32, 52, 16, 4, shirt)
        // Ноги.
        fill(px, 0, 20, 16, 9, pants); fill(px, 16, 52, 16, 9, pants)
        fill(px, 0, 29, 16, 3, shoes); fill(px, 16, 61, 16, 3, shoes)
        return px
    }
}

private fun toBuffered(px: IntArray): BufferedImage {
    val img = BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB)
    img.setRGB(0, 0, 64, 64, px, 0, 64)
    return img
}

/** Читает PNG 64×64 или 64×32 (старый формат растягивается на 64×64 по правилам игры). */
private fun fromFile(file: File): IntArray {
    val src = OfflineSkins.validate(file)
    val px = IntArray(64 * 64)
    src.getRGB(0, 0, 64, src.height, px, 0, 64)
    if (src.height == 32) {
        // Старый формат 64×32: левые рука и нога — зеркальная копия правых (каждая грань отражается, боковые меняются местами).
        fun flip(sx: Int, sy: Int, dx: Int, dy: Int, w: Int, h: Int) {
            for (y in 0 until h) for (x in 0 until w) px[(dy + y) * 64 + dx + x] = px[(sy + y) * 64 + sx + (w - 1 - x)]
        }
        fun limb(ox: Int, oy: Int, nx: Int, ny: Int) {
            flip(ox + 4, oy, nx + 4, ny, 4, 4)           // верх
            flip(ox + 8, oy, nx + 8, ny, 4, 4)           // низ
            flip(ox + 8, oy + 4, nx, ny + 4, 4, 12)      // левая грань старой -> правая новой
            flip(ox + 4, oy + 4, nx + 4, ny + 4, 4, 12)  // перед
            flip(ox, oy + 4, nx + 8, ny + 4, 4, 12)      // правая грань старой -> левая новой
            flip(ox + 12, oy + 4, nx + 12, ny + 4, 4, 12) // зад
        }
        limb(0, 16, 16, 48)   // нога
        limb(40, 16, 32, 48)  // рука
    }
    return px
}

/** Рисует одну сторону персонажа (спереди или сзади) плоской картинкой 16×32 с учётом второго слоя. */
private fun paperDoll(px: IntArray, back: Boolean): BufferedImage {
    val out = BufferedImage(16, 32, BufferedImage.TYPE_INT_ARGB)
    fun put(dx: Int, dy: Int, sx: Int, sy: Int, w: Int, h: Int, ox: Int, oy: Int) {
        for (y in 0 until h) for (x in 0 until w) {
            var c = px[(sy + y) * 64 + sx + x]
            val o = px[(sy + oy + y) * 64 + sx + ox + x]
            if ((o ushr 24) > 0) c = o
            if ((c ushr 24) > 0) out.setRGB(dx + x, dy + y, c or (0xFF shl 24))
        }
    }
    if (!back) {
        put(4, 0, 8, 8, 8, 8, 32, 0)        // голова
        put(4, 8, 20, 20, 8, 12, 0, 16)     // тело
        put(0, 8, 44, 20, 4, 12, 0, 16)     // правая рука (слева от зрителя)
        put(12, 8, 36, 52, 4, 12, 16, 0)    // левая рука
        put(4, 20, 4, 20, 4, 12, 0, 16)     // правая нога
        put(8, 20, 20, 52, 4, 12, -16, 0)   // левая нога
    } else {
        put(4, 0, 24, 8, 8, 8, 32, 0)
        put(4, 8, 32, 20, 8, 12, 0, 16)
        put(12, 8, 52, 20, 4, 12, 0, 16)
        put(0, 8, 44, 52, 4, 12, 16, 0)
        put(8, 20, 12, 20, 4, 12, 0, 16)
        put(4, 20, 28, 52, 4, 12, -16, 0)
    }
    return out
}

private val quickColors = listOf(
    0xFF000000, 0xFF3C3C3C, 0xFF7F7F7F, 0xFFBFBFBF, 0xFFFFFFFF, 0xFF5B3A29, 0xFF8B5A2B, 0xFFE0B08A,
    0xFFF2D0B0, 0xFFD32F2F, 0xFFFF7043, 0xFFFFB300, 0xFFFFEE58, 0xFF9CCC65, 0xFF2E7D32, 0xFF26A69A,
    0xFF29B6F6, 0xFF1565C0, 0xFF3F51B5, 0xFF7E57C2, 0xFFAB47BC, 0xFFEC407A, 0xFF6D4C41, 0xFF37474F
).map { Color(it.toInt()) }

/** Пиксельный редактор скина: рисование по пикселям, заливка, пипетка, откат, предпросмотр персонажа. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun SkinEditorDialog(nick: String, instances: List<Instance>, onSaved: () -> Unit, onDismiss: () -> Unit) {
    val dialogAnim = rememberDialogAnim()
    val onDismiss = dialogAnim.wrap(onDismiss)
    val accent = dlgPalette.accent
    val muted = dlgPalette.muted
    val surface = dlgPalette.surface
    val pixels = remember {
        val initial: IntArray = run {
            if (OfflineSkins.hasSkin(nick)) {
                try { fromFile(OfflineSkins.libraryFile(nick)) } catch (_: Exception) { SkinLayout.template() }
            } else {
                SkinLayout.template()
            }
        }
        mutableStateOf(initial)
    }
    var rev by remember { mutableStateOf(0) }
    var tool by remember { mutableStateOf(SkinTool.PENCIL) }
    var color by remember { mutableStateOf(Color(0xFF3FA7D6)) }
    var hexText by remember { mutableStateOf("3FA7D6") }
    var showGrid by remember { mutableStateOf(true) }
    var showZones by remember { mutableStateOf(false) }
    var view3d by remember { mutableStateOf(true) }
    var overlayLayer by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val undo = remember { ArrayDeque<IntArray>() }
    val redo = remember { ArrayDeque<IntArray>() }
    val recent = remember { mutableStateOf(listOf<Color>()) }

    fun snapshot() {
        undo.addLast(pixels.value.copyOf())
        if (undo.size > 60) undo.removeFirst()
        redo.clear()
    }
    fun setColor(c: Color) {
        color = c.copy(alpha = 1f)
        hexText = String.format("%06X", c.toArgb() and 0xFFFFFF)
    }
    fun pushRecent(c: Color) {
        recent.value = (listOf(c) + recent.value.filter { it != c }).take(10)
    }
    fun paint(x: Int, y: Int) {
        if (x !in 0..63 || y !in 0..63) return
        val arr = pixels.value
        when (tool) {
            SkinTool.PENCIL -> { arr[y * 64 + x] = color.toArgb(); }
            SkinTool.ERASER -> arr[y * 64 + x] = 0
            SkinTool.PICKER -> {
                val c = arr[y * 64 + x]
                if ((c ushr 24) > 0) { setColor(Color(c)); tool = SkinTool.PENCIL }
            }
            SkinTool.FILL -> {}
        }
    }
    fun floodFill(x: Int, y: Int) {
        val arr = pixels.value
        val target = arr[y * 64 + x]
        val replacement = color.toArgb()
        if (target == replacement) return
        // Пустую (прозрачную) область заливаем только в пределах одной грани: иначе заливка пустого второго слоя
        // расползается по всем пустым местам текстуры сразу (шляпа, куртка, рукава, штаны).
        var minX = 0; var maxX = 63; var minY = 0; var maxY = 63
        if ((target ushr 24) == 0) {
            val z = SkinLayout.zones.firstOrNull { x >= it.x && x < it.x + it.w && y >= it.y && y < it.y + it.h }
            if (z != null) { minX = z.x; maxX = z.x + z.w - 1; minY = z.y; maxY = z.y + z.h - 1 }
            else { minX = x; maxX = x; minY = y; maxY = y }
        }
        val stack = ArrayDeque<Int>()
        stack.addLast(y * 64 + x)
        while (stack.isNotEmpty()) {
            val i = stack.removeLast()
            if (arr[i] != target) continue
            arr[i] = replacement
            val cx = i % 64; val cy = i / 64
            if (cx > minX) stack.addLast(i - 1)
            if (cx < maxX) stack.addLast(i + 1)
            if (cy > minY) stack.addLast(i - 64)
            if (cy < maxY) stack.addLast(i + 64)
        }
    }
    fun line(x0: Int, y0: Int, x1: Int, y1: Int) {
        var x = x0; var y = y0
        val dx = kotlin.math.abs(x1 - x0); val dy = -kotlin.math.abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1; val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        while (true) {
            paint(x, y)
            if (x == x1 && y == y1) break
            val e2 = 2 * err
            if (e2 >= dy) { err += dy; x += sx }
            if (e2 <= dx) { err += dx; y += sy }
        }
    }

    /** Рисование на 3D-модели: [first] — первое касание за мазок (заливка и пипетка работают только по нему). */
    fun texel(idx: Int, first: Boolean) {
        if (idx < 0) return
        val x = idx % 64; val y = idx / 64
        when (tool) {
            SkinTool.FILL -> { if (!first) return; floodFill(x, y) }
            SkinTool.PICKER -> { if (!first) return; paint(x, y) }
            else -> paint(x, y)
        }
        if (first && tool == SkinTool.PENCIL) pushRecent(color)
        rev++
    }

    val bitmap = remember(rev) { toBuffered(pixels.value).toComposeImageBitmap() }
    val front = remember(rev) { paperDoll(pixels.value, false).toComposeImageBitmap() }
    val back = remember(rev) { paperDoll(pixels.value, true).toComposeImageBitmap() }
    val canvasDp = 448.dp

    AlertDialog(
        onDismissRequest = onDismiss,
        // Случайный щелчок мимо окна не должен выбрасывать нарисованное.
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
        // Порядок важен: сначала предел 940 dp, потом доля от него. Иначе стандартный предел AlertDialog в 560 dp сжимает панель справа.
        modifier = Modifier.widthIn(max = 940.dp).fillMaxWidth(0.92f).dialogPop(dialogAnim),
        title = { Text(tr("Редактор скина")) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                if (view3d) {
                    Skin3DPane(Modifier.weight(1f, fill = false), pixels.value, rev, overlayLayer, muted, listOf(tool, color), ::snapshot, ::texel)
                } else
                // Холст 64×64.
                Box(
                    Modifier.size(canvasDp).clip(RoundedCornerShape(8.dp)).border(1.dp, muted.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .pointerInput(tool, color) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                fun px(o: Offset) = (o.x / size.width * 64).toInt().coerceIn(0, 63) to (o.y / size.height * 64).toInt().coerceIn(0, 63)
                                snapshot()
                                var (lx, ly) = px(down.position)
                                if (tool == SkinTool.FILL) floodFill(lx, ly) else paint(lx, ly)
                                if (tool == SkinTool.PENCIL) pushRecent(color)
                                rev++
                                if (tool != SkinTool.FILL) {
                                    do {
                                        val event = awaitPointerEvent()
                                        event.changes.forEach { change ->
                                            if (change.pressed) {
                                                val (cx, cy) = px(change.position)
                                                line(lx, ly, cx, cy)
                                                lx = cx; ly = cy
                                            }
                                            change.consume()
                                        }
                                        rev++
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                        }
                ) {
                    Canvas(Modifier.size(canvasDp)) {
                        val cell = size.width / 64f
                        for (y in 0 until 64) for (x in 0 until 64) {
                            drawRect(
                                if ((x + y) % 2 == 0) Color(0xFF4A4E57) else Color(0xFF3D4047),
                                Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f)
                            )
                        }
                    }
                    Image(bitmap, contentDescription = null, filterQuality = FilterQuality.None, modifier = Modifier.size(canvasDp))
                    Canvas(Modifier.size(canvasDp)) {
                        val cell = size.width / 64f
                        if (showGrid) {
                            val gridColor = Color.White.copy(alpha = 0.10f)
                            for (i in 1 until 64) {
                                drawLine(gridColor, Offset(i * cell, 0f), Offset(i * cell, size.height), 1f)
                                drawLine(gridColor, Offset(0f, i * cell), Offset(size.width, i * cell), 1f)
                            }
                        }
                        if (showZones) {
                            for (z in SkinLayout.zones) {
                                drawRect(
                                    if (z.overlay) Color(0xFFFFB86B).copy(alpha = 0.8f) else Color(0xFF72E5D1).copy(alpha = 0.8f),
                                    Offset(z.x * cell, z.y * cell), Size(z.w * cell, z.h * cell), style = Stroke(1.5f)
                                )
                            }
                        }
                    }
                }
                // Панель инструментов.
                Column(Modifier.widthIn(min = 300.dp, max = 330.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ModeChip(tr("3D"), view3d, accent) { view3d = true }
                        ModeChip(tr("2D"), !view3d, accent) { view3d = false }
                        Spacer(Modifier.width(8.dp))
                        if (view3d) {
                            ModeChip(tr("Основной слой"), !overlayLayer, accent) { overlayLayer = false }
                            ModeChip(tr("Второй слой"), overlayLayer, accent) { overlayLayer = true }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Triple(SkinTool.PENCIL, Icons.Default.Brush, tr("Карандаш")),
                            Triple(SkinTool.ERASER, Icons.Default.AutoFixHigh, tr("Ластик")),
                            Triple(SkinTool.FILL, Icons.Default.FormatColorFill, tr("Заливка")),
                            Triple(SkinTool.PICKER, Icons.Default.Colorize, tr("Пипетка"))
                        ).forEach { (t, icon, label) ->
                            ToolButton(icon, label, tool == t, accent) { tool = t }
                        }
                        Spacer(Modifier.weight(1f))
                        ToolButton(Icons.Default.Undo, tr("Отменить"), false, accent, enabled = undo.isNotEmpty()) {
                            if (undo.isNotEmpty()) { redo.addLast(pixels.value.copyOf()); pixels.value = undo.removeLast(); rev++ }
                        }
                        ToolButton(Icons.Default.Redo, tr("Вернуть"), false, accent, enabled = redo.isNotEmpty()) {
                            if (redo.isNotEmpty()) { undo.addLast(pixels.value.copyOf()); pixels.value = redo.removeLast(); rev++ }
                        }
                    }
                    Text(tr("Цвет"), fontSize = 13.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(color).border(1.dp, muted.copy(alpha = 0.5f), RoundedCornerShape(10.dp)))
                        OutlinedTextField(
                            value = hexText,
                            onValueChange = { v ->
                                val clean = v.uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                                hexText = clean
                                if (clean.length == 6) color = Color(0xFF000000.toInt() or clean.toInt(16))
                            },
                            prefix = { Text("#") },
                            singleLine = true,
                            modifier = Modifier.width(150.dp)
                        )
                    }
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickColors.forEach { c -> Swatch(c, color == c) { setColor(c) } }
                    }
                    if (recent.value.isNotEmpty()) {
                        Text(tr("Недавние"), color = muted, fontSize = 12.sp)
                        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            recent.value.forEach { c -> Swatch(c, color == c) { setColor(c) } }
                        }
                    }
                    if (!view3d) {
                        Text(tr("Предпросмотр"), fontSize = 13.sp)
                        Surface(color = surface, shape = RoundedCornerShape(12.dp)) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                Image(front, contentDescription = null, filterQuality = FilterQuality.None, modifier = Modifier.size(96.dp, 192.dp))
                                Image(back, contentDescription = null, filterQuality = FilterQuality.None, modifier = Modifier.size(96.dp, 192.dp))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showGrid = !showGrid }) { Text(if (showGrid) tr("Сетка: вкл") else tr("Сетка: выкл"), fontSize = 12.sp) }
                            OutlinedButton(onClick = { showZones = !showZones }) { Text(if (showZones) tr("Разметка: вкл") else tr("Разметка: выкл"), fontSize = 12.sp) }
                        }
                    } else {
                        Text(
                            tr("Левая кнопка — рисовать, правая кнопка + движение — вращать модель, колесо — приблизить. Второй слой рисуется поверх основного (шляпа, куртка, рукава, штаны); ластик на нём делает пиксель прозрачным."),
                            color = muted, fontSize = 11.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val file = chooseFile(tr("Выбери скин (PNG 64×64)"), FileDialog.LOAD, "*.png")
                            if (file != null) {
                                try {
                                    val loaded = fromFile(file)
                                    snapshot(); pixels.value = loaded; rev++; status = ""
                                } catch (e: Exception) { status = e.message ?: tr("Ошибка") }
                            }
                        }) { Text(tr("Открыть PNG…"), fontSize = 12.sp) }
                        OutlinedButton(onClick = { snapshot(); pixels.value = SkinLayout.template(); rev++ }) { Text(tr("Шаблон"), fontSize = 12.sp) }
                    }
                    Text(
                        tr("Оранжевая рамка в разметке — второй слой (шляпа, куртка, рукава, штаны): он рисуется поверх основного. Прозрачные пиксели основного слоя в игре могут стать чёрными."),
                        color = muted, fontSize = 11.sp
                    )
                    if (status.isNotBlank()) Text(status, color = if (I18n.isProblem(status)) androidx.compose.material3.MaterialTheme.colorScheme.error else muted, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = OfflineSkins.validNick(nick),
                onClick = {
                    try {
                        val target = OfflineSkins.libraryFile(nick)
                        target.parentFile.mkdirs()
                        ImageIO.write(toBuffered(pixels.value), "png", target)
                        instances.forEach { OfflineSkins.applyTo(it.name, nick) }
                        onSaved()
                        onDismiss()
                    } catch (e: Exception) {
                        status = tr("Ошибка: {0}", e.message ?: tr("ошибка"))
                    }
                }
            ) { Text(tr("Сохранить скин")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Отмена")) } }
    )
}

@Composable
private fun ToolButton(icon: ImageVector, label: String, selected: Boolean, accent: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
        shape = RoundedCornerShape(10.dp),
        border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, accent) else null,
        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = if (enabled) (if (selected) accent else Color.White.copy(alpha = 0.85f)) else Color.White.copy(alpha = 0.3f), modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun Swatch(c: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(26.dp).clip(RoundedCornerShape(6.dp)).background(c)
            .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    )
}

@Composable
private fun ModeChip(text: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
        shape = RoundedCornerShape(10.dp),
        border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, accent) else null,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick)
    ) {
        Text(text, fontSize = 12.sp, color = if (selected) accent else Color.White.copy(alpha = 0.85f), modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp))
    }
}

private const val FRAME_W = 560
private const val FRAME_H = 640

/** 3D-вид модели: левая кнопка рисует, правая вращает, колесо приближает. */
@Composable
private fun Skin3DPane(
    modifier: Modifier, pixels: IntArray, rev: Int, overlay: Boolean, muted: Color, strokeKey: Any,
    onStart: () -> Unit, onTexel: (Int, Boolean) -> Unit
) {
    val frame = remember { SkinFrame(FRAME_W, FRAME_H) }
    var yaw by remember { mutableStateOf(-0.5f) }
    var pitch by remember { mutableStateOf(0.15f) }
    var zoom by remember { mutableStateOf(1f) }
    var hover by remember { mutableStateOf(-1) }
    val image = remember(rev, yaw, pitch, zoom, overlay, hover) {
        Skin3D.render(frame, pixels, yaw, pitch, zoom, overlay)
        Skin3D.toImage(frame, hover, overlay).toComposeImageBitmap()
    }
    Box(
        // Ширина подстраивается под окно (но не больше 420 dp), пропорции сохраняются.
        modifier.widthIn(max = 420.dp).aspectRatio(420f / 480f).clip(RoundedCornerShape(8.dp))
            .border(1.dp, muted.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .pointerInput(strokeKey, overlay) {
                awaitPointerEventScope {
                    var painting = false
                    var rotating = false
                    var last = Offset.Zero
                    var lastIdx = -1
                    while (true) {
                        val event = awaitPointerEvent()
                        val ch = event.changes.first()
                        val p = Offset(ch.position.x / size.width * FRAME_W, ch.position.y / size.height * FRAME_H)
                        when (event.type) {
                            PointerEventType.Scroll -> {
                                zoom = (zoom * (1f - ch.scrollDelta.y * 0.08f)).coerceIn(0.6f, 3f)
                                ch.consume()
                            }
                            PointerEventType.Press -> {
                                last = p
                                if (event.buttons.isPrimaryPressed) {
                                    val idx = Skin3D.pick(frame, p.x.toInt(), p.y.toInt(), overlay)
                                    if (idx >= 0) {
                                        onStart(); onTexel(idx, true)
                                        painting = true; lastIdx = idx
                                    }
                                } else {
                                    rotating = true
                                }
                                ch.consume()
                            }
                            PointerEventType.Move -> {
                                if (painting && event.buttons.isPrimaryPressed) {
                                    val n = max(1, (Skin3D.dist(last.x, last.y, p.x, p.y) / 1.5f).toInt())
                                    for (k in 1..n) {
                                        val q = last + (p - last) * (k / n.toFloat())
                                        val idx = Skin3D.pick(frame, q.x.toInt(), q.y.toInt(), overlay)
                                        if (idx >= 0 && idx != lastIdx) { onTexel(idx, false); lastIdx = idx }
                                    }
                                } else if (rotating) {
                                    val dx = (p.x - last.x) * 0.012f
                                    val dy = (p.y - last.y) * 0.012f
                                    yaw += dx
                                    pitch = (pitch + dy).coerceIn(-1.4f, 1.4f)
                                } else {
                                    hover = Skin3D.pick(frame, p.x.toInt(), p.y.toInt(), overlay)
                                }
                                last = p
                                ch.consume()
                            }
                            PointerEventType.Release -> { painting = false; rotating = false; lastIdx = -1 }
                            PointerEventType.Exit -> hover = -1
                            else -> {}
                        }
                    }
                }
            }
    ) {
        Image(image, contentDescription = null, filterQuality = FilterQuality.Medium, modifier = Modifier.fillMaxSize())
        Surface(
            color = Color.Black.copy(alpha = 0.35f), shape = RoundedCornerShape(8.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(RoundedCornerShape(8.dp)).clickable { yaw = -0.5f; pitch = 0.15f; zoom = 1f }
        ) { Text(tr("Сбросить вид"), fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) }
    }
}
