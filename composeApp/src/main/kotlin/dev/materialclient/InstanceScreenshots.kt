package dev.materialclient

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import java.awt.Desktop
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.imageio.ImageIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Скриншоты игры из папки screenshots экземпляра. */
internal object InstanceScreenshots {
    private val extensions = setOf("png", "jpg", "jpeg")

    fun folder(instance: String): File = File(LauncherPaths.instanceDir(instance), "screenshots")

    /** Новые сверху. */
    fun list(instance: String): List<File> =
        folder(instance).listFiles { f -> f.isFile && f.extension.lowercase() in extensions }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()

    /** Уменьшенная копия для плитки: полный кадр 1920×1080 в десятках плиток занял бы много памяти. */
    // Synchronized: дюжина полных кадров одновременно не поместилась бы в память.
    @Synchronized
    fun thumbnail(file: File, width: Int = 420): ImageBitmap? {
        val source = ImageIO.read(file) ?: return null
        val scale = width.toDouble() / source.width
        if (scale >= 1.0) return source.toComposeImageBitmap()
        val h = (source.height * scale).toInt().coerceAtLeast(1)
        val out = BufferedImage(width, h, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        g.drawImage(source, 0, 0, width, h, null)
        g.dispose()
        return out.toComposeImageBitmap()
    }
}

private fun open(file: File) {
    try { if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(file) } catch (_: Exception) { }
}

@Composable
private fun ScreenshotTile(file: File, onDeleted: () -> Unit, modifier: Modifier) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, file) {
        value = withContext(Dispatchers.IO) { try { InstanceScreenshots.thumbnail(file) } catch (_: Throwable) { null } }
    }
    // Ключ — файл: после удаления плитка не должна унаследовать запрос «Точно?» для следующего скриншота.
    var confirm by remember(file) { mutableStateOf(false) }
    Surface(color = dlgPalette.surface, shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clickable { open(file) }) {
                val shown = bitmap
                if (shown != null) {
                    Image(bitmap = shown, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = dlgPalette.muted, modifier = Modifier.size(28.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US).format(Date(file.lastModified())),
                    color = dlgPalette.muted,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    if (confirm) {
                        try { file.delete() } catch (_: Exception) { }
                        onDeleted()
                    } else confirm = true
                }) {
                    if (confirm) Text(tr("Точно?"), fontSize = 12.sp, color = Color(0xFFF2B8B5))
                    else Icon(Icons.Default.Delete, contentDescription = tr("Удалить"), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/** Окно «Скриншоты» из контекстного меню экземпляра: плитки, открытие по клику, удаление, папка. */
@Composable
internal fun ScreenshotsDialog(profile: Instance, onDismiss: () -> Unit) {
    val dialogAnim = rememberDialogAnim()
    val onDismiss = dialogAnim.wrap(onDismiss)
    var refresh by remember { mutableStateOf(0) }
    var files by remember { mutableStateOf<List<File>>(emptyList()) }
    LaunchedEffect(profile.name, refresh) {
        files = withContext(Dispatchers.IO) { InstanceScreenshots.list(profile.name) }
    }
    val limit = 60
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(0.85f).dialogPop(dialogAnim),
        title = { Text(tr("Скриншоты")) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (files.isEmpty()) {
                    Text(tr("Скриншотов пока нет. В игре нажми F2."), color = dlgPalette.muted, fontSize = 13.sp)
                } else {
                    Text(
                        if (files.size > limit) tr("Показано {0} из {1}", limit, files.size) else tr("Всего: {0}", files.size),
                        color = dlgPalette.muted,
                        fontSize = 12.sp
                    )
                    files.take(limit).chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { file ->
                                ScreenshotTile(file, onDeleted = { refresh++ }, modifier = Modifier.weight(1f))
                            }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Закрыть")) } },
        dismissButton = {
            OutlinedButton(onClick = {
                val folder = InstanceScreenshots.folder(profile.name)
                folder.mkdirs()
                open(folder)
            }) { Text(tr("Открыть папку")) }
        }
    )
}
