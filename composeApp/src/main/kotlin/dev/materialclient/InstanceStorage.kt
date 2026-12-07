package dev.materialclient

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/** Размер экземпляра на диске и очистка логов. */
internal object InstanceStorage {
    class Usage(val total: Long, val worlds: Long, val mods: Long, val logs: Long)

    fun folderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        var sum = 0L
        dir.walkTopDown().forEach { f -> if (f.isFile) sum += f.length() }
        return sum
    }

    /** Файлы, которые можно безопасно удалить: журналы игры, краш-репорты и дампы JVM. */
    private fun logFiles(dir: File): List<File> {
        val out = mutableListOf<File>()
        File(dir, "logs").takeIf { it.isDirectory }?.walkTopDown()?.forEach { if (it.isFile) out += it }
        File(dir, "crash-reports").takeIf { it.isDirectory }?.walkTopDown()?.forEach { if (it.isFile) out += it }
        dir.listFiles()?.forEach { if (it.isFile && it.name.startsWith("hs_err_pid") && it.name.endsWith(".log")) out += it }
        return out
    }

    fun measure(dir: File): Usage = Usage(
        total = folderSize(dir),
        worlds = folderSize(File(dir, "saves")),
        mods = folderSize(File(dir, "mods")),
        logs = logFiles(dir).sumOf { it.length() }
    )

    /** Удаляет журналы и краш-репорты, возвращает освобождённое место в байтах. */
    fun clearLogs(dir: File): Long {
        var freed = 0L
        for (f in logFiles(dir)) {
            val size = f.length()
            if (f.delete()) freed += size
        }
        return freed
    }

    fun format(bytes: Long): String = when {
        bytes >= 1L shl 30 -> String.format(Locale.US, "%.1f GB", bytes / (1L shl 30).toDouble())
        bytes >= 1L shl 20 -> String.format(Locale.US, "%.1f MB", bytes / (1L shl 20).toDouble())
        bytes > 0 -> String.format(Locale.US, "%d KB", (bytes + 1023) / 1024)
        else -> "0 KB"
    }
}

/** Блок «Место на диске» в настройках экземпляра. */
@Composable
internal fun InstanceStorageSection(profile: Instance, running: Boolean, muted: Color, textColor: Color) {
    val dir = remember(profile.name) { LauncherPaths.instanceDir(profile.name) }
    var usage by remember(profile.name) { mutableStateOf<InstanceStorage.Usage?>(null) }
    var status by remember(profile.name) { mutableStateOf("") }
    var busy by remember(profile.name) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(profile.name) {
        usage = withContext(Dispatchers.IO) { InstanceStorage.measure(dir) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val u = usage
        Text(
            if (u == null) tr("Считаем место на диске…") else tr("На диске: {0}", InstanceStorage.format(u.total)),
            color = textColor,
            fontSize = 13.sp
        )
        if (u != null) {
            Text(
                tr("Миры: {0} • Моды: {1} • Логи: {2}", InstanceStorage.format(u.worlds), InstanceStorage.format(u.mods), InstanceStorage.format(u.logs)),
                color = muted,
                fontSize = 11.sp
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                enabled = !busy && !running && (u?.logs ?: 0L) > 0L,
                onClick = {
                    busy = true
                    scope.launch {
                        val freed = withContext(Dispatchers.IO) { InstanceStorage.clearLogs(dir) }
                        usage = withContext(Dispatchers.IO) { InstanceStorage.measure(dir) }
                        status = tr("Логи очищены, освободилось {0}.", InstanceStorage.format(freed))
                        busy = false
                    }
                }
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Очистить логи"), fontSize = 12.sp)
            }
            Spacer(Modifier.width(10.dp))
            if (running) {
                Text(tr("Остановите игру, чтобы очистить логи."), color = muted, fontSize = 11.sp)
            } else if (status.isNotBlank()) {
                Text(status, color = muted, fontSize = 11.sp)
            }
        }
    }
}
