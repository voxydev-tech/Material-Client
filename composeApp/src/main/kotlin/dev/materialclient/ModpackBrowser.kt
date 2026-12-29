package dev.materialclient

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest

/** Одна версия сборки и её файл .mrpack. */
internal class PackVersion(val name: String, val details: String, val url: String, val sha1: String?)

private suspend fun loadVersions(projectId: String): List<PackVersion> = withContext(Dispatchers.IO) {
    val id = URLEncoder.encode(projectId, "UTF-8")
    JsonParser.parseString(Net.getText("${ModrinthApi.apiBase}/project/$id/version")).asJsonArray.mapNotNull { element ->
        val v = element.asJsonObject
        val files = v.getAsJsonArray("files").map { it.asJsonObject }
            .filter { it.get("filename").asString.endsWith(".mrpack") }
        val file = files.firstOrNull { it.get("primary").asBoolean } ?: files.firstOrNull() ?: return@mapNotNull null
        fun list(key: String) = v.getAsJsonArray(key).joinToString { it.asString }
        PackVersion(
            v.get("version_number").asString,
            "Minecraft ${list("game_versions")} · ${list("loaders")}",
            file.get("url").asString,
            file.getAsJsonObject("hashes")?.get("sha1")?.asString
        )
    }
}

/** Скачивает .mrpack во временный файл и проверяет, что он дошёл без искажений. */
internal suspend fun downloadPack(version: PackVersion): File = withContext(Dispatchers.IO) {
    check(MrPack.urlAllowed(version.url)) { tr("адрес загрузки не разрешён") }
    val temp = File.createTempFile("modpack", ".mrpack")
    temp.deleteOnExit()
    try {
        var sum = ""
        val connection = Net.open(version.url, 15_000, 60_000)
        try {
            check(connection.responseCode in 200..299) { "HTTP ${connection.responseCode}" }
            // Считаем сумму по ходу скачивания: большая сборка не должна целиком ложиться в память.
            val digest = MessageDigest.getInstance("SHA-1")
            java.security.DigestInputStream(connection.inputStream, digest).use { input -> temp.outputStream().use { input.copyTo(it) } }
            sum = digest.digest().joinToString("") { "%02x".format(it) }
        } finally {
            connection.disconnect()
        }
        check(version.sha1 != null && sum.equals(version.sha1, ignoreCase = true)) { tr("не совпала контрольная сумма") }
        temp
    } catch (e: Throwable) {
        temp.delete()
        throw e
    }
}

/** Окно: поиск сборок на Modrinth, затем выбор версии. */
@Composable
internal fun ModpackBrowser(onDismiss: () -> Unit, onPick: (PackVersion) -> Unit) {
    var query by remember { mutableStateOf("") }
    var packs by remember { mutableStateOf<List<ModrinthMod>?>(null) }
    var chosen by remember { mutableStateOf<ModrinthMod?>(null) }
    var versions by remember { mutableStateOf<List<PackVersion>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(query) {
        delay(350) // ждём, пока пользователь допечатает
        error = null
        packs = null
        try {
            packs = ModrinthApi.search(query, projectType = "modpack")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = Net.describe(e)
        }
    }
    LaunchedEffect(chosen) {
        versions = null
        val pack = chosen ?: return@LaunchedEffect
        error = null
        try {
            versions = loadVersions(pack.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = Net.describe(e)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(chosen?.title ?: tr("Сборки с Modrinth")) },
        text = {
            Column(Modifier.width(460.dp).height(420.dp)) {
                if (chosen == null) {
                    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Найти сборку")) })
                    Spacer(Modifier.height(8.dp))
                }
                val loading = if (chosen == null) packs == null else versions == null
                when {
                    error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    chosen == null -> LazyColumn {
                        items(packs.orEmpty(), key = { it.id }) { pack ->
                            Row(Modifier.fillMaxWidth().clickable { chosen = pack }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                ModrinthProjectIcon(pack.iconUrl, pack.title)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(pack.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(pack.description, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    else -> LazyColumn {
                        items(versions.orEmpty()) { version ->
                            Column(Modifier.fillMaxWidth().clickable { onPick(version) }.padding(vertical = 8.dp)) {
                                Text(version.name, fontWeight = FontWeight.SemiBold)
                                Text(version.details, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Закрыть")) } },
        dismissButton = {
            if (chosen != null) TextButton(onClick = { chosen = null; error = null }) { Text(tr("Назад")) }
        }
    )
}
