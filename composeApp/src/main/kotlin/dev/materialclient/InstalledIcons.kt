package dev.materialclient

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest

// Отпечаток файла (с путём, размером и датой) → адрес значка, чтобы не пересчитывать каждый раз.
private class Known(val project: String, val icon: String)

private val known = java.util.concurrent.ConcurrentHashMap<String, Known>()

/** Какие проекты Modrinth уже лежат в папке (их ID). */
internal suspend fun installedProjects(folder: File, extensions: List<String>): Set<String> {
    val names = withContext(Dispatchers.IO) {
        folder.list()?.filter { name -> extensions.any { name.removeSuffix(".disabled").endsWith(it, ignoreCase = true) } }.orEmpty()
    }
    return lookup(folder, names).map { it.second.project }.filter { it.isNotEmpty() }.toSet()
}

/** Узнаёт у Modrinth значки установленных модов по содержимому файлов. Ответ: имя файла → адрес значка. */
internal suspend fun installedIcons(folder: File, fileNames: List<String>): Map<String, String> =
    lookup(folder, fileNames).filter { it.second.icon.isNotEmpty() }.associate { it.first to it.second.icon }

private suspend fun lookup(folder: File, fileNames: List<String>): List<Pair<String, Known>> = withContext(Dispatchers.IO) {
    val files = fileNames.map { File(folder, it) }.filter { it.isFile }
    fun key(f: File) = "${f.path}|${f.length()}|${f.lastModified()}"
    try {
        val fresh = files.filter { !known.containsKey(key(it)) }
        val hashes = fresh.associateBy { file ->
            val digest = MessageDigest.getInstance("SHA-1")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }
        if (hashes.isNotEmpty()) {
            val body = JsonObject().apply {
                add("hashes", JsonArray().also { array -> hashes.keys.forEach { array.add(it) } })
                addProperty("algorithm", "sha1")
            }
            val found = JsonParser.parseString(Net.postJson("${ModrinthApi.apiBase}/version_files", body.toString())).asJsonObject
            val projects = found.entrySet().associate { it.key to it.value.asJsonObject.get("project_id").asString }
            val icons = mutableMapOf<String, String>()
            projects.values.distinct().chunked(50).forEach { ids ->
                val query = URLEncoder.encode(ids.joinToString(",", "[", "]") { "\"$it\"" }, "UTF-8")
                JsonParser.parseString(Net.getText("${ModrinthApi.apiBase}/projects?ids=$query")).asJsonArray.forEach {
                    val project = it.asJsonObject
                    val icon = project.get("icon_url")
                    if (icon != null && !icon.isJsonNull) icons[project.get("id").asString] = icon.asString
                }
            }
            // Пустые строки: Modrinth такого не знает, больше не спрашиваем.
            hashes.forEach { (hash, file) -> known[key(file)] = Known(projects[hash].orEmpty(), icons[projects[hash]].orEmpty()) }
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (_: Exception) {
        // Нет сети: список просто останется с обычными значками.
    }
    files.mapNotNull { f -> known[key(f)]?.let { f.name to it } }
}
