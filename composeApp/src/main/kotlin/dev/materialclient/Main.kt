package dev.materialclient

import androidx.compose.foundation.lazy.grid.GridItemSpan
import kotlin.coroutines.coroutineContext
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.hoverable
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.platform.Font as ComposePlatformFont
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.net.URL
import javax.imageio.ImageIO
import java.util.Properties
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.launch
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.security.MessageDigest
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

@Composable
private fun LoaderLogo(domain: String, label: String, fallbackColor: Color, size: androidx.compose.ui.unit.Dp = 30.dp) {
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue = null, domain) {
        value = withContext(Dispatchers.IO) {
            try {
                val url = URL("https://www.google.com/s2/favicons?domain_url=https://$domain&sz=128")
                val connection = url.openConnection().apply {
                    connectTimeout = 3500
                    readTimeout = 3500
                    setRequestProperty("User-Agent", "MaterialClient/1.0")
                }
                ImageCache.get(url.toString(), 144) { connection.getInputStream().use { readImage(it) } }
            } catch (_: Exception) {
                null
            }
        }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap!!, contentDescription = "$label logo", modifier = Modifier.size(size))
    } else {
        Surface(shape = RoundedCornerShape(8.dp), color = fallbackColor, modifier = Modifier.size(size)) {
            Box(contentAlignment = Alignment.Center) {
                Text(label.take(2).uppercase(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Палитра акцента: название (оно же ключ перевода) и цвет. */
private val AccentPalette: List<Pair<String, Color>> = listOf(
    "Бирюзовый" to Color(0xFF72E5D1),
    "Голубой" to Color(0xFF80DEEA),
    "Синий" to Color(0xFF82B1FF),
    "Фиолетовый" to Color(0xFFB9A2FF),
    "Сиреневый" to Color(0xFFE1A6F2),
    "Розовый" to Color(0xFFFF9ECF),
    "Красный" to Color(0xFFFF8A80),
    "Коралловый" to Color(0xFFFF8F6B),
    "Оранжевый" to Color(0xFFFFB86B),
    "Жёлтый" to Color(0xFFFFE082),
    "Лаймовый" to Color(0xFFC5E884),
    "Зелёный" to Color(0xFF7EE2A0),
    "Белый" to Color(0xFFE6E9EE)
)

private val AppBg = Color(0xFF17191D)
/** Насколько плотные плашки: меньше число — прозрачнее. */
private const val PANEL_ALPHA = 0.68f
private val SurfaceA = Color(0xFF202329)
private val SurfaceB = Color(0xFF292E35)
private val Accent = Color(0xFF72E5D1)
private val AccentDark = Color(0xFF8B70E8)
private val AccentSoft = Color(0xFF2A3540)
private val TextMain = Color(0xFFF1F3F6)
private val TextMuted = Color(0xFFADB4BE)

private data class GameVersion(val id: String, val type: String)

data class Instance(
    val name: String,
    val version: String,
    val loader: String = "Vanilla",
    /** Память игры, МБ. 0 — как в общих настройках. */
    val memoryMb: Int = 0,
    /** Дополнительные JVM-аргументы этого экземпляра. */
    val jvmArgs: String = "",
    /** Когда экземпляр запускали последний раз (мс с 1970 года). 0 — ещё не запускали. */
    val lastPlayed: Long = 0L,
    /** Значок экземпляра: ключ из InstanceIcons или "image" (своя картинка icon.png в папке экземпляра). Пусто — по загрузчику. */
    val icon: String = "",
    /** Цвет значка в виде #RRGGBB; пусто — цвет интерфейса. */
    val iconColor: String = "",
    /** Сколько секунд наиграно в этом экземпляре. */
    val playTimeSec: Long = 0L,
    /** Закреплённые экземпляры всегда идут первыми в списке. */
    val pinned: Boolean = false
)

internal object ProfileStore {
    private val file = File(
        System.getProperty("user.home"),
        ".material-client/profiles.properties"
    )

    fun load(): List<Instance> {
        if (!file.exists()) {
            return listOf(Instance("Vanilla Survival", "1.21.1"))
        }

        return try {
            val p = Properties().apply {
                file.inputStream().use { load(it) }
            }
            val count = p.getProperty("count", "0").toInt()
            // Пустой список допустим: после удаления всех экземпляров они не должны появляться снова.
            (0 until count).mapNotNull { i ->
                val name = p.getProperty("profile.$i.name") ?: return@mapNotNull null
                val version = p.getProperty("profile.$i.version") ?: return@mapNotNull null
                val loader = p.getProperty("profile.$i.loader", "Vanilla")
                val memory = p.getProperty("profile.$i.memory", "0").trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
                val lastPlayed = p.getProperty("profile.$i.lastPlayed", "0").trim().toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                Instance(
                    name, version, loader, memory, p.getProperty("profile.$i.jvmArgs", ""), lastPlayed,
                    icon = p.getProperty("profile.$i.icon", ""),
                    iconColor = p.getProperty("profile.$i.iconColor", ""),
                    playTimeSec = p.getProperty("profile.$i.playTime", "0").trim().toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                    pinned = p.getProperty("profile.$i.pinned", "false").trim().toBoolean()
                )
            }
        } catch (_: Exception) {
            // Файл повреждён: сохраняем копию, чтобы следующая запись списка не затёрла его без возможности вернуть.
            try { file.copyTo(File(file.parentFile, "profiles.properties.broken"), overwrite = true) } catch (_: Exception) { }
            listOf(Instance("Vanilla Survival", "1.21.1"))
        }
    }

    @Synchronized
    fun save(instances: List<Instance>) {
        try {
            file.parentFile.mkdirs()
            val p = Properties()
            p.setProperty("count", instances.size.toString())
            instances.forEachIndexed { i, instance ->
                p.setProperty("profile.$i.name", instance.name)
                p.setProperty("profile.$i.version", instance.version)
                p.setProperty("profile.$i.loader", instance.loader)
                p.setProperty("profile.$i.memory", instance.memoryMb.toString())
                p.setProperty("profile.$i.jvmArgs", instance.jvmArgs)
                p.setProperty("profile.$i.lastPlayed", instance.lastPlayed.toString())
                p.setProperty("profile.$i.icon", instance.icon)
                p.setProperty("profile.$i.iconColor", instance.iconColor)
                p.setProperty("profile.$i.playTime", instance.playTimeSec.toString())
                p.setProperty("profile.$i.pinned", instance.pinned.toString())
            }
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.outputStream().use {
                p.store(it, "Material Client profiles")
            }
            try {
                java.nio.file.Files.move(tmp.toPath(), file.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE)
            } catch (_: Exception) {
                java.nio.file.Files.move(tmp.toPath(), file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

private object JavaPreferences {
    /** Путь к Java из настроек. Пустая строка — лаунчер выбирает и при необходимости скачивает Java сам. */
    fun loadJavaPath(): String = GameSettings.javaPath

    fun saveJavaPath(path: String) {
        GameSettings.saveJavaPath(path)
    }
}


private object ThemePreferences {
    private val file = File(
        System.getProperty("user.home"),
        ".material-client/settings.properties"
    )

    fun load(): Properties = try {
        Properties().also { if (file.isFile) file.inputStream().use(it::load) }
    } catch (_: Exception) {
        Properties()
    }

    fun save(choice: String, customHex: String) {
        val props = load()
        props.setProperty("themeChoice", choice)
        props.setProperty("themeCustomHex", customHex)
        file.parentFile?.mkdirs()
        file.outputStream().use { props.store(it, "Material Client settings") }
    }

    fun saveProperty(key: String, value: String) {
        val props = load()
        props.setProperty(key, value)
        file.parentFile?.mkdirs()
        file.outputStream().use { props.store(it, "Material Client settings") }
    }
}

private object OfflineAccountPreferences {
    private val file = File(
        System.getProperty("user.home"),
        ".material-client/account.properties"
    )

    private fun readProperties() = Properties().apply {
        if (file.isFile) file.inputStream().use { load(it) }
    }

    fun loadAccounts(): List<String> {
        return try {
            val p = readProperties()
            val count = p.getProperty("offlineAccountCount", "0").toIntOrNull() ?: 0
            val saved = (0 until count).mapNotNull { p.getProperty("offlineAccount.$it") }
            val legacy = p.getProperty("offlineUsername", "Player")
            (saved + legacy).map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
                .ifEmpty { listOf("Player") }
        } catch (_: Exception) { listOf("Player") }
    }

    fun loadUsername(): String = try {
        readProperties().getProperty("offlineUsername", "Player")
    } catch (_: Exception) { "Player" }

    fun saveUsername(username: String) {
        val accounts = (loadAccounts() + username.trim()).distinctBy { it.lowercase() }
        file.parentFile?.mkdirs()
        val properties = readProperties().apply {
            setProperty("offlineUsername", username.trim())
            setProperty("offlineAccountCount", accounts.size.toString())
            accounts.forEachIndexed { index, name -> setProperty("offlineAccount.$index", name) }
        }
        file.outputStream().use { properties.store(it, "Material Client offline accounts") }
    }

    fun validateUsername(username: String): String? {
        return when {
            !username.matches(Regex("[A-Za-z0-9_]{3,16}")) ->
                tr("Ник должен содержать 3–16 латинских букв, цифр или _")

            else -> null
        }
    }
}

private object VersionRepository {
    suspend fun fetch(): List<GameVersion> = withContext(Dispatchers.IO) {
        // Через общий сетевой слой: учитывает прокси и переходит на зеркало, если сайт Mojang недоступен.
        val manifestUrl = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
        val json = Net.fetchFirst(
            listOfNotNull(
                Net.Source(manifestUrl, false) { it },
                JavaRuntimes.mirrorOf(manifestUrl)?.let { Net.Source(it, true) { text -> text } }
            )
        )

        // Разбираем манифест как JSON, а не регулярным выражением: порядок полей в нём не гарантирован.
        JsonParser.parseString(json).asJsonObject
            .getAsJsonArray("versions")
            .map { element ->
                val entry = element.asJsonObject
                GameVersion(
                    id = entry.get("id").asString,
                    type = entry.get("type").asString
                )
            }
            .distinctBy { it.id }
    }
}


private data class NewsItem(val title: String, val type: String, val summary: String, val url: String, val imageUrl: String?)

/** Заметки об обновлениях Minecraft: Java Edition с сервера Mojang для вкладки «Главная». */
private object MinecraftNews {
    @Volatile var cached: List<NewsItem>? = null

    suspend fun fetch(): List<NewsItem> = withContext(Dispatchers.IO) {
        val json = Net.fetchFirst(listOf(Net.Source("https://launchercontent.mojang.com/v2/javaPatchNotes.json", false) { it }))
        JsonParser.parseString(json).asJsonObject
            .getAsJsonArray("entries")
            .mapNotNull { element ->
                val e = element.asJsonObject
                fun str(key: String) = e.get(key)?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                val version = str("version")
                val title = str("title").ifBlank { version }
                if (title.isBlank()) return@mapNotNull null
                val type = str("type")
                val slug = version.lowercase().replace('.', '-').replace(' ', '-')
                val url = if (type == "snapshot") "https://www.minecraft.net/article/minecraft-snapshot-$slug"
                    else "https://www.minecraft.net/article/minecraft-java-edition-$slug"
                val imagePath = try {
                    e.get("image")?.takeIf { it.isJsonObject }?.asJsonObject?.get("url")?.takeIf { !it.isJsonNull }?.asString
                } catch (_: Exception) { null }
                val imageUrl = imagePath?.takeIf { it.isNotBlank() }?.let {
                    if (it.startsWith("http")) it else "https://launchercontent.mojang.com" + (if (it.startsWith("/")) it else "/$it")
                }
                NewsItem(title, type, str("shortText").replace(Regex("\\s+"), " ").trim(), url, imageUrl)
            }
            .take(10)
    }
}

internal object MinecraftInstaller {
    @Volatile private var cancelRequested = false
    @Volatile private var activeConnection: HttpURLConnection? = null

    // Parallelize small asset/library files, while keeping a shared bandwidth ceiling
    // so installation does not saturate the user's whole connection.
    private const val MAX_CONCURRENT_DOWNLOADS = 16

    fun requestCancel() {
        cancelRequested = true
        activeConnection?.disconnect()
    }

    /** Сбрасывает признак отмены перед новой операцией (запуск игры, загрузка Java). */
    fun resetCancel() {
        cancelRequested = false
    }

    internal data class DownloadItem(
        val url: String,
        val file: File,
        val sha1: String? = null,
        /** Запасные адреса (зеркала): к ним лаунчер переходит, если основной сайт не отвечает. */
        val fallbackUrls: List<String> = emptyList()
    )

    private fun readJson(url: String): JsonObject {
        val parse = { text: String -> JsonParser.parseString(text).asJsonObject }
        return Net.fetchFirst(
            listOfNotNull(
                Net.Source(url, false, parse),
                JavaRuntimes.mirrorOf(url)?.let { Net.Source(it, true, parse) }
            )
        )
    }

    /** Контрольная сумма рядом с файлом на официальном сайте; null, если сайт не отвечает. */
    private fun officialSha1(url: String): String? = try {
        val connection = Net.open("$url.sha1", 8_000, 8_000)
        try {
            if (connection.responseCode !in 200..299) null
            else connection.inputStream.bufferedReader().use { it.readText() }.trim().take(40)
                .takeIf { it.matches(Regex("[0-9a-fA-F]{40}")) }
        } finally {
            connection.disconnect()
        }
    } catch (_: java.io.IOException) {
        null
    }

    private fun sha1(file: File): String {
        val digest = MessageDigest.getInstance("SHA-1")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") {
            "%02x".format(it)
        }
    }

    internal fun cancelled() {
        if (cancelRequested || Thread.currentThread().isInterrupted) {
            throw java.util.concurrent.CancellationException(tr("Установка отменена"))
        }
    }

    /** Описание загрузчика, который ставится его официальным установщиком (Forge, NeoForge). */
    internal class InstallerSpec(
        val name: String,
        val loaderKey: String,
        /** Подходящие версии загрузчика для версии Minecraft, лучшие первыми. */
        val candidates: (String) -> List<String>,
        val installerUrl: (String) -> String,
        val installerFileName: (String) -> String,
        /** true, если папка в versions создана установщиком этого загрузчика для данной версии Minecraft. */
        val ownsVersionDir: (String, String) -> Boolean,
        /** Адрес установщика на зеркале или null. */
        val installerMirrorUrl: (String) -> String? = { null }
    )

    internal fun httpGetText(url: String): String = Net.getText(url)

    private val forgeSpec = InstallerSpec(
        name = "Forge",
        loaderKey = "Forge",
        candidates = { mc -> LoaderInstaller.forgeCandidates(mc) },
        installerUrl = { v -> "${LoaderEndpoints.forgeMaven}/net/minecraftforge/forge/$v/forge-$v-installer.jar" },
        installerFileName = { v -> "forge-$v-installer.jar" },
        ownsVersionDir = { mc, dir -> dir.startsWith("$mc-forge-") },
        installerMirrorUrl = { v -> LoaderEndpoints.mirrorUrl("/maven/net/minecraftforge/forge/$v/forge-$v-installer.jar") }
    )

    private val neoForgeSpec = InstallerSpec(
        name = "NeoForge",
        loaderKey = "NeoForge",
        candidates = { mc -> LoaderInstaller.neoForgeCandidates(mc) },
        installerUrl = { v -> "${LoaderEndpoints.neoForgeMaven}/releases/net/neoforged/neoforge/$v/neoforge-$v-installer.jar" },
        installerFileName = { v -> "neoforge-$v-installer.jar" },
        ownsVersionDir = { _, dir -> dir.startsWith("neoforge-") },
        installerMirrorUrl = { v -> LoaderEndpoints.mirrorUrl("/maven/net/neoforged/neoforge/$v/neoforge-$v-installer.jar") }
    )

    suspend fun installForge(
        minecraftVersion: String,
        javaPath: String,
        onStatus: (String) -> Unit
    ) = installWithInstaller(forgeSpec, minecraftVersion, javaPath, onStatus)

    suspend fun installNeoForge(
        minecraftVersion: String,
        javaPath: String,
        onStatus: (String) -> Unit
    ) = installWithInstaller(neoForgeSpec, minecraftVersion, javaPath, onStatus)

    private suspend fun installWithInstaller(
        spec: InstallerSpec,
        minecraftVersion: String,
        javaPath: String,
        onStatus: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        // Флаг отмены здесь не сбрасывается: его сбрасывает начало install(), а нажатие «Отмена»
        // сразу после скачивания файлов Minecraft не должно теряться.
        require(minecraftVersion.matches(Regex("[A-Za-z0-9._-]+"))) {
            tr("Некорректная версия Minecraft: {0}", minecraftVersion)
        }
        // Установщик требует ту же Java, что и сама версия Minecraft; пустой путь — подбор и загрузка автоматически.
        val requiredJava = VersionResolver.requiredJava(minecraftVersion)
        val selection = JavaProvider.ensure(
            javaPath, requiredJava, JavaProvider.maxMajorFor(spec.loaderKey, requiredJava),
            onStatus = { message -> onStatus("${spec.name}: $message") }
        )
        val java = selection.java
        if (selection.note != null) onStatus("${spec.name}: ${selection.note}")

        val root = File(System.getProperty("user.home"), ".material-client")
        val installerDir = File(root, "installers").apply { mkdirs() }
        val versionsDir = File(root, "versions").apply { mkdirs() }
        // Установщик отказывается работать в папке без launcher_profiles.json.
        val launcherProfiles = File(root, "launcher_profiles.json")
        if (!launcherProfiles.isFile) {
            launcherProfiles.writeText("{\"profiles\":{},\"settings\":{},\"version\":3}")
        }
        onStatus(tr("{0}: получаем список доступных версий для Minecraft {1}…", spec.name, minecraftVersion))

        val candidates = spec.candidates(minecraftVersion)
        check(candidates.isNotEmpty()) {
            tr("Для Minecraft {0} нет версий {1}. Выбери другую версию Minecraft.", minecraftVersion, spec.name)
        }
        // В метаданных бывают версии без установщика (404): идём вниз по списку, пока не найдём скачиваемый.
        var installerVersion: String? = null
        var installer: File? = null
        var someSiteUnreachable = false
        for (candidate in candidates.take(8)) {
            cancelled()
            val file = File(installerDir, spec.installerFileName(candidate))
            if (file.isFile && file.length() >= 100_000L) {
                installerVersion = candidate
                installer = file
                break
            }
            onStatus(tr("{0}: скачиваем установщик {1}…", spec.name, candidate))
            try {
                download(
                    DownloadItem(
                        spec.installerUrl(candidate),
                        file,
                        officialSha1(spec.installerUrl(candidate)),
                        listOfNotNull(spec.installerMirrorUrl(candidate))
                    )
                ) { _, read, total ->
                    val size = if (total > 0) tr("{0} / {1} КБ", read / 1024, total / 1024) else tr("{0} КБ", read / 1024)
                    onStatus(tr("{0}: скачиваем установщик {1} — {2}", spec.name, candidate, size))
                }
            } catch (notFound: HttpStatusException) {
                if (notFound.unreachable) someSiteUnreachable = true
                continue
            }
            if (file.length() <= 100_000L) {
                val size = file.length()
                file.delete()
                error(tr("Скачанный установщик {0} слишком маленький ({1} байт): сайт вернул не файл, а заглушку или ошибку.", spec.name, size))
            }
            installerVersion = candidate
            installer = file
            break
        }
        if (installerVersion == null || installer == null) {
            error(
                tr("Для Minecraft {0} не найден доступный установщик {1}. ", minecraftVersion, spec.name) +
                    (if (someSiteUnreachable) Net.HINT else tr("Проверь версию Minecraft."))
            )
        }

        onStatus(tr("{0}: запускаем установщик {1} через {2}…", spec.name, installerVersion, java.name))
        val dirsBefore = versionsDir.list()?.toSet() ?: emptySet()
        val logDir = File(root, "logs").apply { mkdirs() }
        val installLog = File(logDir, "${spec.name.lowercase()}-install.log")
        // Прокси и системные сетевые настройки передаём и установщику: он сам качает библиотеки.
        val process = ProcessBuilder(
            listOf(java.absolutePath) + Net.childJvmArgs() +
                listOf("-jar", installer.absolutePath, "--installClient", root.absolutePath)
        ).directory(root).redirectErrorStream(true).start()
        val output = StringBuilder()
        val lastLine = AtomicReference("")
        val reader = Thread {
            try {
                // Полный вывод установщика сохраняется в logs/<загрузчик>-install.log.
                installLog.bufferedWriter().use { log ->
                    process.inputStream.bufferedReader().forEachLine { line ->
                        log.write(line)
                        log.newLine()
                        log.flush()
                        if (line.isNotBlank()) lastLine.set(line.trim())
                        synchronized(output) {
                            if (output.length < 20000) output.append(line).append('\n')
                        }
                    }
                }
            } catch (_: Exception) {
                // Процесс остановлен: чтение вывода просто заканчивается.
            }
        }.apply { isDaemon = true; start() }

        val startedAt = System.nanoTime()
        // Установщик скачивает библиотеки и собирает клиент: это занимает несколько минут.
        val deadline = startedAt + TimeUnit.MINUTES.toNanos(20)
        var installed = false
        try {
            while (process.isAlive) {
                cancelled()
                if (System.nanoTime() > deadline) {
                    error(tr("Установщик {0} не завершился за 20 минут. Вывод: {1}", spec.name, output.toString().takeLast(2500)))
                }
                val seconds = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - startedAt)
                val line = lastLine.get().take(90)
                onStatus(
                    tr("{0}: устанавливаем {1} ({2}:{3})", spec.name, installerVersion, seconds / 60, "%02d".format(seconds % 60)) +
                        (if (line.isNotEmpty()) " — $line" else "")
                )
                process.waitFor(400, TimeUnit.MILLISECONDS)
            }
            reader.join(2000)
            check(process.exitValue() == 0) {
                val tail = output.toString().takeLast(1500)
                val networkProblem = Regex("(?i)timed out|timeout|UnknownHost|ConnectException|SSLHandshake|Connection reset|Unable to tunnel")
                    .containsMatchIn(output.toString())
                tr("Установщик {0} завершился с кодом {1}. Полный вывод: {2}. ", spec.name, process.exitValue(), installLog.absolutePath) +
                    (if (networkProblem) "${Net.HINT} " else "") + tail
            }
            onStatus(tr("{0}: проверяем установленный профиль…", spec.name))
            val versionId = MinecraftLauncher.resolveLaunchVersionId(minecraftVersion, spec.loaderKey)
            check(versionId != null) {
                tr("Установщик завершился без ошибки, но профиль {0} не найден в {1}. Вывод установщика: {2}", spec.name, versionsDir.absolutePath, output.toString().takeLast(1500))
            }
            val problem = MinecraftLauncher.verify(versionId)
            check(problem == null) { tr("{0} установлен не полностью: {1}", spec.name, problem) }
            installed = true
        } finally {
            // Отмена, ошибка или таймаут не должны оставлять работающий установщик и «полупрофиль»:
            // иначе игра потом жалуется на ненайденные библиотеки.
            if (process.isAlive) {
                process.descendants().forEach { it.destroyForcibly() }
                process.destroyForcibly()
            }
            if (!installed) {
                versionsDir.listFiles()
                    ?.filter { it.isDirectory && it.name !in dirsBefore && spec.ownsVersionDir(minecraftVersion, it.name) }
                    ?.forEach { it.deleteRecursively() }
            }
        }
        onStatus(tr("{0} {1} успешно установлен.", spec.name, installerVersion))
    }

    internal suspend fun download(
        item: DownloadItem,
        onFileProgress: (String, Long, Long) -> Unit
    ) {
        cancelled()

        val target = item.file
        target.parentFile?.mkdirs()

        // Reuse a file only when its checksum is known and verified.
        if (target.isFile && item.sha1 != null &&
            sha1(target).equals(item.sha1, ignoreCase = true)
        ) {
            onFileProgress(target.name, target.length(), target.length())
            return
        }

        val temp = File(target.parentFile, target.name + ".part")
        var lastError: Exception? = null
        var lastUrl = item.url

        // Основной адрес и запасные (зеркала). Если до этого официальный сайт уже не отвечал, зеркало идёт первым.
        val allUrls = if (Net.mirrorFirst && item.fallbackUrls.isNotEmpty()) item.fallbackUrls + item.url else listOf(item.url) + item.fallbackUrls
        // Адреса, на которых файла нет (404), повторно не опрашиваем.
        val missing = mutableSetOf<String>()
        val totalAttempts = if (allUrls.size > 1) 4 else 3

        // Temporary network failures are common on large libraries/assets; retry safely.
        for (attempt in 1..totalAttempts) {
            cancelled()
            val urls = allUrls.filter { it !in missing }
            if (urls.isEmpty()) break
            val url = urls[(attempt - 1) % urls.size]
            lastUrl = url
            var connection: HttpURLConnection? = null
            try {
                temp.delete()
                connection = Net.open(url, Net.CONNECT_TIMEOUT_MS, Net.READ_TIMEOUT_MS)
                activeConnection = connection
                connection.setRequestProperty("Accept-Encoding", "identity")
                connection.connect()

                val code = connection.responseCode
                if (code !in 200..299) throw HttpStatusException(code, url)

                val expectedLength = connection.contentLengthLong
                var bytesRead = 0L
                onFileProgress(target.name, 0L, expectedLength)
                connection.inputStream.use { input ->
                    temp.outputStream().buffered().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            cancelled()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            bytesRead += count
                            onFileProgress(target.name, bytesRead, expectedLength)
                        }
                        output.flush()
                    }
                }

                cancelled()
                check(temp.isFile && temp.length() > 0L) {
                    tr("Сервер вернул пустой файл: {0}", target.name)
                }
                if (expectedLength >= 0L) {
                    check(temp.length() == expectedLength) {
                        tr("Загрузка {0} прервалась: ожидалось {1} байт, получено {2}", target.name, expectedLength, temp.length())
                    }
                }
                if (item.sha1 != null) {
                    check(sha1(temp).equals(item.sha1, ignoreCase = true)) {
                        tr("Проверка SHA-1 не пройдена для {0}", target.name)
                    }
                }

                // Replace the destination only after the temporary file is complete and verified.
                try {
                    java.nio.file.Files.move(
                        temp.toPath(),
                        target.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE
                    )
                } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                    java.nio.file.Files.move(
                        temp.toPath(),
                        target.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING
                    )
                }
                // Если до этого был сбой сети, запоминаем, какой адрес сработал: дальше идём сразу туда.
                val earlierNetworkFailure = lastError?.let { Net.isNetworkError(it) } == true
                if (earlierNetworkFailure && item.fallbackUrls.isNotEmpty()) Net.mirrorFirst = url != item.url
                return
            } catch (cancel: java.util.concurrent.CancellationException) {
                throw cancel
            } catch (error: Exception) {
                lastError = error
                temp.delete()
                if (error is HttpStatusException && error.code == 404) missing += url
                if (attempt < totalAttempts) {
                    // Short bounded backoff; cancellation is checked before retry.
                    try {
                        Thread.sleep(500L * attempt)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw java.util.concurrent.CancellationException(tr("Установка отменена"))
                    }
                }
            } finally {
                connection?.disconnect()
                if (activeConnection === connection) activeConnection = null
            }
        }

        temp.delete()
        // Файла нет на адресах, до которых достучались, а остальные недоступны: вызывающий код может попробовать другую версию.
        val sawOnlyMissingOrNetwork = lastError is HttpStatusException || lastError?.let { Net.isNetworkError(it) } == true
        if (missing.isNotEmpty() && sawOnlyMissingOrNetwork) {
            throw HttpStatusException(404, item.url, unreachable = missing.size < allUrls.size)
        }
        val reason = lastError?.let { Net.explain(lastUrl, it) } ?: tr("неизвестная ошибка")
        throw IllegalStateException(tr("Не удалось загрузить {0}: {1}", target.name, reason), lastError)
    }

    // Те же правила, что использует запуск игры: раньше здесь была отдельная неточная копия.
    private fun allowedByRules(library: JsonObject): Boolean = MinecraftRules.libraryAllowed(library)

    private fun extractNatives(archive: File, destination: File) {
        destination.mkdirs()
        val canonicalRoot = destination.canonicalFile

        java.util.zip.ZipInputStream(archive.inputStream().buffered()).use { zip ->
            while (true) {
                cancelled()
                val entry = zip.nextEntry ?: break

                if (entry.isDirectory) continue
                if (entry.name.startsWith("META-INF/")) continue

                val output = File(destination, entry.name).canonicalFile

                check(output.toPath().startsWith(canonicalRoot.toPath())) {
                    tr("Некорректный путь в native-архиве")
                }

                output.parentFile?.mkdirs()
                output.outputStream().buffered().use { stream ->
                    zip.copyTo(stream)
                }
            }
        }
    }

    suspend fun install(
        version: String,
        onStatus: (String) -> Unit,
        onProgress: (String, Long, Long, Int, Int, Float) -> Unit = { _, _, _, _, _, _ -> }
    ) {
        cancelRequested = false
        withContext(Dispatchers.IO) {
            require(version.matches(Regex("[A-Za-z0-9._-]+"))) {
                tr("Некорректный идентификатор версии")
            }

            val root = File(
                System.getProperty("user.home"),
                ".material-client"
            )

            val versionDir = File(root, "versions/$version")
            val librariesDir = File(root, "libraries")
            val assetsDir = File(root, "assets")
            val nativesDir = File(versionDir, "natives")

            onStatus(tr("Подготовка файлов Minecraft…"))
            cancelled()

            val manifest = readJson(
                "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
            )

            val entry = manifest.getAsJsonArray("versions")
                .firstOrNull {
                    it.asJsonObject.get("id").asString == version
                }?.asJsonObject
                ?: error(tr("Версия {0} не найдена в манифесте Mojang", version))

            val metadata = readJson(entry.get("url").asString)
            versionDir.mkdirs()

            File(versionDir, "$version.json").writeText(metadata.toString())

            val client = metadata.getAsJsonObject("downloads")
                .getAsJsonObject("client")

            val jobs = linkedMapOf<String, DownloadItem>()

            fun add(item: DownloadItem) {
                jobs[item.file.absolutePath] = item
            }

            add(
                DownloadItem(
                    client.get("url").asString,
                    File(versionDir, "$version.jar"),
                    client.get("sha1")?.asString
                )
            )

            val libraries = metadata.getAsJsonArray("libraries")

            for (element in libraries) {
                cancelled()

                val library = element.asJsonObject
                if (!allowedByRules(library)) continue

                val downloads = library.getAsJsonObject("downloads")
                    ?: continue

                val artifact = downloads.getAsJsonObject("artifact")
                if (artifact != null) {
                    val path = artifact.get("path").asString
                    add(
                        DownloadItem(
                            artifact.get("url").asString,
                            File(librariesDir, path),
                            artifact.get("sha1")?.asString
                        )
                    )
                }

                val natives = library.getAsJsonObject("natives")
                val windowsNative = natives?.get("windows")?.asString

                if (windowsNative != null) {
                    val classifiers = downloads.getAsJsonObject("classifiers")
                    val classifier = windowsNative.replace(
                        "\${arch}",
                        if (System.getProperty("os.arch").contains("64")) "64" else "32"
                    )

                    val nativeArtifact = classifiers?.getAsJsonObject(classifier)

                    if (nativeArtifact != null) {
                        val nativeFile = File(
                            librariesDir,
                            nativeArtifact.get("path").asString
                        )

                        add(
                            DownloadItem(
                                nativeArtifact.get("url").asString,
                                nativeFile,
                                nativeArtifact.get("sha1")?.asString
                            )
                        )
                    }
                }
            }

            val assetIndexInfo = metadata.getAsJsonObject("assetIndex")
            val assetIndexId = assetIndexInfo.get("id").asString
            val assetIndexFile = File(assetsDir, "indexes/$assetIndexId.json")

            add(
                DownloadItem(
                    assetIndexInfo.get("url").asString,
                    assetIndexFile,
                    assetIndexInfo.get("sha1")?.asString
                )
            )

            // Конфигурация log4j: без неё версии 1.7–1.18.0 уязвимы к Log4Shell.
            val loggingFile = metadata.getAsJsonObject("logging")
                ?.getAsJsonObject("client")
                ?.getAsJsonObject("file")
            if (loggingFile != null) {
                add(
                    DownloadItem(
                        loggingFile.get("url").asString,
                        File(assetsDir, "log_configs/${File(loggingFile.get("id").asString).name}"),
                        loggingFile.get("sha1")?.asString
                    )
                )
            }

            onStatus(tr("Подготавливаем список файлов…"))

            // Индекс ресурсов нужен для построения списка загрузок. Сам файл индекса скачивается
            // как обычный элемент списка (с проверкой SHA-1), поэтому отдельно его не перезаписываем.
            val indexJson = readJson(assetIndexInfo.get("url").asString)

            val objects = indexJson.getAsJsonObject("objects")
            for ((_, value) in objects.entrySet()) {
                cancelled()

                val asset = value.asJsonObject
                val hash = asset.get("hash").asString
                val prefix = hash.take(2)

                add(
                    DownloadItem(
                        "https://resources.download.minecraft.net/$prefix/$hash",
                        File(assetsDir, "objects/$prefix/$hash"),
                        hash
                    )
                )
            }

            // Up to 16 simultaneous requests helps with the many small asset files.
            // The shared 5 MiB/s limiter above prevents all connections from saturating
            // the user's entire internet connection.
            val allJobs = jobs.values.toList()
            val completed = java.util.concurrent.atomic.AtomicInteger(0)
            val semaphore = Semaphore(MAX_CONCURRENT_DOWNLOADS)
            val progressLock = Any()
            val partialProgress = mutableMapOf<String, Float>()
            // Тысячи мелких файлов не должны перерисовывать окно на каждый чих.
            val lastProgress = java.util.concurrent.atomic.AtomicLong(0)
            val lastStatus = java.util.concurrent.atomic.AtomicLong(0)
            fun due(last: java.util.concurrent.atomic.AtomicLong, done: Int): Boolean {
                val now = System.nanoTime()
                if (done < allJobs.size && now - last.get() < 100_000_000L) return false
                last.set(now)
                return true
            }

            onStatus(tr("Загрузка файлов в {0} потоков: 0 / {1}", MAX_CONCURRENT_DOWNLOADS, allJobs.size))
            coroutineScope {
                allJobs.map { item ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            cancelled()
                            download(item) { fileName, bytesRead, totalBytes ->
                                val fraction = if (totalBytes > 0L) {
                                    (bytesRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                                val snapshot = synchronized(progressLock) {
                                    partialProgress[item.file.absolutePath] = fraction
                                    val overall = ((completed.get() + partialProgress.values.sum()) / allJobs.size.toFloat())
                                        .coerceIn(0f, 1f)
                                    completed.get() to overall
                                }
                                if (due(lastProgress, snapshot.first)) onProgress(fileName, bytesRead, totalBytes, snapshot.first, allJobs.size, snapshot.second)
                            }
                            val snapshot = synchronized(progressLock) {
                                val done = completed.incrementAndGet()
                                partialProgress.remove(item.file.absolutePath)
                                val overall = ((done + partialProgress.values.sum()) / allJobs.size.toFloat())
                                    .coerceIn(0f, 1f)
                                done to overall
                            }
                            if (due(lastStatus, snapshot.first)) onStatus(tr("Загрузка файлов: {0} / {1}", snapshot.first, allJobs.size))
                            if (due(lastProgress, snapshot.first)) onProgress(
                                item.file.name,
                                item.file.length(),
                                item.file.length(),
                                snapshot.first,
                                allJobs.size,
                                snapshot.second
                            )
                        }
                    }
                }.awaitAll()
            }

            // Распаковываем Windows natives после их загрузки.
            nativesDir.deleteRecursively()
            nativesDir.mkdirs()

            for (element in libraries) {
                cancelled()

                val library = element.asJsonObject
                if (!allowedByRules(library)) continue

                val downloads = library.getAsJsonObject("downloads") ?: continue
                val natives = library.getAsJsonObject("natives") ?: continue
                val windowsNative = natives.get("windows")?.asString ?: continue

                val classifier = windowsNative.replace(
                    "\${arch}",
                    if (System.getProperty("os.arch").contains("64")) "64" else "32"
                )

                val nativeArtifact = downloads
                    .getAsJsonObject("classifiers")
                    ?.getAsJsonObject(classifier)
                    ?: continue

                val nativeFile = File(
                    librariesDir,
                    nativeArtifact.get("path").asString
                )

                if (nativeFile.isFile) {
                    extractNatives(nativeFile, nativesDir)
                }
            }

            cancelled()
            // Установка не должна считаться успешной, если хотя бы одна библиотека не оказалась на диске.
            val missingLibraries = VersionResolver.classpathLibraries(VersionResolver.resolve(version))
                .filter { !it.isFile }
            check(missingLibraries.isEmpty()) {
                tr("Не скачаны библиотеки ({0}), например {1}. Запусти установку ещё раз.", missingLibraries.size, missingLibraries.first().name)
            }
            onStatus(tr("Основные файлы Minecraft {0} установлены", version))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
data class ModrinthMod(
    val id: String,
    val title: String,
    val description: String,
    val author: String,
    val downloads: Long,
    val iconUrl: String?
)

@Composable
internal fun ModrinthProjectIcon(url: String?, title: String) {
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue = null, url) {
        value = withContext(Dispatchers.IO) {
            if (url.isNullOrBlank()) null else try {
                val connection = URL(url).openConnection().apply {
                    connectTimeout = 5000
                    readTimeout = 7000
                    setRequestProperty("User-Agent", "MaterialClient/1.0")
                }
                ImageCache.get(url, 144) { connection.getInputStream().use { readImage(it) } }
            } catch (_: Exception) { null }
        }
    }
    Surface(
        modifier = Modifier.size(48.dp),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        if (bitmap != null) {
            Image(bitmap = bitmap!!, contentDescription = "$title icon", modifier = Modifier.fillMaxSize())
        } else {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(Icons.Default.Extension, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            }
        }
    }
}

/** Картинка новости; пока она грузится (или формат не поддерживается), показывается цветная заглушка. */
@Composable
private fun NewsThumbnail(url: String?, accent: Color, accentSoft: Color) {
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue = null, url) {
        value = withContext(Dispatchers.IO) {
            if (url.isNullOrBlank()) null else try {
                val connection = URL(url).openConnection().apply {
                    connectTimeout = 5000
                    readTimeout = 8000
                    setRequestProperty("User-Agent", "MaterialClient/1.0")
                }
                ImageCache.get(url, 640) { connection.getInputStream().use { readImage(it) } }
            } catch (_: Exception) { null }
        }
    }
    val shown = bitmap
    if (shown != null) {
        Image(
            bitmap = shown,
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Box(
            Modifier.fillMaxSize().background(Brush.linearGradient(listOf(accentSoft, accent.copy(alpha = 0.35f)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Public, contentDescription = null, tint = accent, modifier = Modifier.size(36.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun App() {
    var profiles by remember { mutableStateOf(ProfileStore.load()) }
    var currentPage by remember { mutableStateOf("Главная") }
    // Язык интерфейса лежит в I18n (состояние Compose): любой tr() на экране перерисовывается при его смене.
    val uiLanguage = I18n.language
    var contextMenuProfile by remember { mutableStateOf<Instance?>(null) }
    var iconTarget by remember { mutableStateOf<Instance?>(null) }
    var worldsTarget by remember { mutableStateOf<Instance?>(null) }
    var screenshotsTarget by remember { mutableStateOf<Instance?>(null) }
    var exportTarget by remember { mutableStateOf<Instance?>(null) }
    var deleteTarget by remember { mutableStateOf<Instance?>(null) }
    var renameTarget by remember { mutableStateOf<Instance?>(null) }
    var renameText by remember { mutableStateOf("") }
    var renameError by remember { mutableStateOf<String?>(null) }
    var renameBusy by remember { mutableStateOf(false) }
    val savedTheme = remember { ThemePreferences.load() }
    var accentChoice by remember { mutableStateOf(savedTheme.getProperty("themeChoice", "Бирюзовый")) }
    var customHex by remember { mutableStateOf(savedTheme.getProperty("themeCustomHex", "#72E5D1")) }
    var amoled by remember { mutableStateOf(savedTheme.getProperty("amoled", "false") == "true") }
    var snow by remember { mutableStateOf(savedTheme.getProperty("snow", "true") != "false") }
    var uiScale by remember { mutableFloatStateOf(savedTheme.getProperty("uiScale", "1.0").toFloatOrNull()?.coerceIn(0.8f, 1.6f) ?: 1.0f) }
    var uiScalePending by remember { mutableFloatStateOf(uiScale) }
    var scaleHintTick by remember { mutableStateOf(0) }
    var scaleHintVisible by remember { mutableStateOf(false) }
    LaunchedEffect(scaleHintTick) {
        if (scaleHintTick > 0) {
            scaleHintVisible = true
            kotlinx.coroutines.delay(1200)
            scaleHintVisible = false
        }
    }
    var cardScale by remember { mutableFloatStateOf(savedTheme.getProperty("instanceCardScale", "1.0").toFloatOrNull()?.coerceIn(0.8f, 1.2f) ?: 1.0f) }
    var selectedFontPath by remember { mutableStateOf(savedTheme.getProperty("customFontPath", "")) }
    var fontStatus by remember { mutableStateOf("") }
    // Основной шрифт лаунчера (Onest, лицензия OFL) лежит внутри приложения; свой шрифт из настроек главнее.
    val bundledFontFamily = remember {
        try {
            // Читаем шрифты из ресурсов сами и отдаём Compose готовые байты: так не зависим от поиска ресурсов.
            fun bundled(file: String, weight: FontWeight) = ComposePlatformFont(
                identity = "Onest-$file",
                data = checkNotNull(object {}.javaClass.getResourceAsStream("/fonts/Onest-$file.ttf")) { "font $file" }.use { it.readBytes() },
                weight = weight
            )
            FontFamily(
                bundled("Regular", FontWeight.Normal),
                bundled("Medium", FontWeight.Medium),
                bundled("SemiBold", FontWeight.SemiBold),
                bundled("Bold", FontWeight.Bold)
            )
        } catch (_: Throwable) { FontFamily.SansSerif }
    }
    val interfaceFontFamily = remember(selectedFontPath) {
        if (selectedFontPath.isNotBlank()) {
            try {
                val fontFile = File(selectedFontPath)
                if (fontFile.isFile) FontFamily(
                    ComposePlatformFont(file = fontFile, weight = FontWeight.Normal),
                    ComposePlatformFont(file = fontFile, weight = FontWeight.Bold)
                ) else bundledFontFamily
            } catch (_: Throwable) { bundledFontFamily }
        } else bundledFontFamily
    }
    fun saveFontPath(path: String) {
        selectedFontPath = path
        val props = ThemePreferences.load()
        props.setProperty("customFontPath", path)
        val settingsFile = File(System.getProperty("user.home"), ".material-client/settings.properties")
        settingsFile.parentFile?.mkdirs()
        settingsFile.outputStream().use { props.store(it, "Material Client settings") }
    }
    fun parseHex(value: String, fallback: Color): Color {
        return try {
            val normalized = value.trim().removePrefix("#")
            require(normalized.length == 6)
            Color(normalized.toLong(16) or 0xFF000000L)
        } catch (_: Exception) {
            fallback
        }
    }
    val accentTarget = when (accentChoice) {
        "Свой цвет" -> parseHex(customHex, Color(0xFF72E5D1))
        else -> AccentPalette.firstOrNull { it.first == accentChoice }?.second ?: Color(0xFF72E5D1)
    }
    // Смена акцента перетекает плавно, а не скачком.
    val Accent by animateColorAsState(accentTarget, tween(350), label = "accent")
    val AccentDark = Accent.copy(red = (Accent.red * 0.68f).coerceIn(0f, 1f), green = (Accent.green * 0.68f).coerceIn(0f, 1f), blue = (Accent.blue * 0.68f).coerceIn(0f, 1f))
    val AccentSoft = Color(
        red = (0.10f + Accent.red * 0.10f).coerceIn(0f, 1f),
        green = (0.11f + Accent.green * 0.10f).coerceIn(0f, 1f),
        blue = (0.13f + Accent.blue * 0.10f).coerceIn(0f, 1f),
        alpha = 1f
    )
    // Фон получает лишь лёгкий оттенок выбранного акцента, не яркость самой кнопки.
    val AppBg by animateColorAsState(
        if (amoled) Color.Black else Color(
            red = (0.075f + Accent.red * 0.025f).coerceIn(0f, 1f),
            green = (0.080f + Accent.green * 0.025f).coerceIn(0f, 1f),
            blue = (0.095f + Accent.blue * 0.035f).coerceIn(0f, 1f),
            alpha = 1f
        ),
        tween(350), label = "AppBg"
    )
    val SurfaceA by animateColorAsState(
        if (amoled) Color(
            red = (0.045f + Accent.red * 0.012f).coerceIn(0f, 1f),
            green = (0.045f + Accent.green * 0.012f).coerceIn(0f, 1f),
            blue = (0.045f + Accent.blue * 0.016f).coerceIn(0f, 1f),
            alpha = 1f
        ) else Color(
            red = (0.115f + Accent.red * 0.025f).coerceIn(0f, 1f),
            green = (0.125f + Accent.green * 0.025f).coerceIn(0f, 1f),
            blue = (0.145f + Accent.blue * 0.035f).coerceIn(0f, 1f),
            alpha = 1f
        ),
        tween(350), label = "SurfaceA"
    )
    val SurfaceB by animateColorAsState(
        if (amoled) Color(
            red = (0.090f + Accent.red * 0.012f).coerceIn(0f, 1f),
            green = (0.090f + Accent.green * 0.012f).coerceIn(0f, 1f),
            blue = (0.090f + Accent.blue * 0.016f).coerceIn(0f, 1f),
            alpha = 1f
        ) else Color(
            red = (0.155f + Accent.red * 0.025f).coerceIn(0f, 1f),
            green = (0.165f + Accent.green * 0.025f).coerceIn(0f, 1f),
            blue = (0.185f + Accent.blue * 0.035f).coerceIn(0f, 1f),
            alpha = 1f
        ),
        tween(350), label = "SurfaceB"
    )
    val TextMain = Color(0xFFF1F3F6)
    val TextMuted = Color(0xFFADB4BE)
    var selectedName by remember {
        mutableStateOf(profiles.firstOrNull()?.name.orEmpty())
    }
    var modTargetInstance by remember { mutableStateOf(profiles.firstOrNull()?.name.orEmpty()) }
    // Что сейчас качается.
    var modQueue by remember { mutableStateOf(emptySet<String>()) }
    var modInstalledCount by remember { mutableStateOf(0) }
    // Не больше четырёх загрузок разом, чтобы не забить интернет.
    val modDownloadSlots = remember { kotlinx.coroutines.sync.Semaphore(4) }
    val selectedProfile = profiles.firstOrNull { it.name == selectedName }

    var versions by remember { mutableStateOf<List<GameVersion>>(emptyList()) }
    var versionStatus by remember { mutableStateOf(tr("Загружаем список версий…")) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var createError by remember { mutableStateOf<String?>(null) }
    var newName by remember { mutableStateOf("Minecraft 1.21.1") }
    var newVersion by remember { mutableStateOf("1.21.1") }
    var newLoader by remember { mutableStateOf("Vanilla") }
    var installOptiFine by remember { mutableStateOf(false) }
    var showSnapshots by remember { mutableStateOf(false) }
    var showAlphaBeta by remember { mutableStateOf(false) }
    var versionMenuExpanded by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(tr("Готов к работе")) }
    var installing by remember { mutableStateOf(false) }
    var installStatus by remember { mutableStateOf("") }
    var installFileName by remember { mutableStateOf("") }
    var installProgress by remember { mutableStateOf(0f) }
    var installBytesRead by remember { mutableStateOf(0L) }
    var installBytesTotal by remember { mutableStateOf(-1L) }
    var installCompletedFiles by remember { mutableStateOf(0) }
    var installTotalFiles by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    var installJob by remember { mutableStateOf<Job?>(null) }
    var modQuery by remember { mutableStateOf("") }
    var instanceQuery by remember { mutableStateOf("") }
    var mods by remember { mutableStateOf<List<ModrinthMod>>(emptyList()) }
    var modsLoading by remember { mutableStateOf(false) }
    var modsError by remember { mutableStateOf<String?>(null) }
    var gameStatus by remember {
        mutableStateOf(tr("Игра не запущена"))
    }
    var gameRunning by remember {
        mutableStateOf(false)
    }
    // Процесс запущенной игры (для кнопки «Закрыть Minecraft») и экземпляр, который сейчас играет.
    var gameProcess by remember { mutableStateOf<Process?>(null) }
    var runningInstance by remember { mutableStateOf("") }
    var gameStopRequested by remember { mutableStateOf(false) }
    var javaPath by remember { mutableStateOf(JavaPreferences.loadJavaPath()) }
    var javaSettingsStatus by remember { mutableStateOf("") }
    var autoJava by remember { mutableStateOf(GameSettings.autoJava) }
    var foundJavaReport by remember { mutableStateOf("") }
    var globalMemoryText by remember { mutableStateOf(GameSettings.memoryMb.let { if (it > 0) it.toString() else "" }) }
    var globalJvmArgsText by remember { mutableStateOf(GameSettings.jvmArgs) }
    var launchSettingsStatus by remember { mutableStateOf("") }
    val totalRamMb = remember { GameMemory.totalMb() }
    var settingsTarget by remember { mutableStateOf<Instance?>(null) }
    var settingsMemoryText by remember { mutableStateOf("") }
    var settingsJvmArgsText by remember { mutableStateOf("") }
    var settingsError by remember { mutableStateOf<String?>(null) }
    var installedMods by remember { mutableStateOf<List<ModEntry>>(emptyList()) }
    var installedModsStatus by remember { mutableStateOf("") }
    var installedModsRefresh by remember { mutableStateOf(0) }
    var modDeleteTarget by remember { mutableStateOf<ModEntry?>(null) }
    var logInstance by remember { mutableStateOf(profiles.firstOrNull()?.name.orEmpty()) }
    var logSourceLabel by remember { mutableStateOf("") }
    var logRefresh by remember { mutableStateOf(0) }
    var logView by remember { mutableStateOf<LogView?>(null) }

    // Обновление модов и импорт сборок .mrpack.
    var modUpdateCheck by remember { mutableStateOf<ModUpdateCheck?>(null) }
    var modUpdateBusy by remember { mutableStateOf(false) }
    var modUpdateStatus by remember { mutableStateOf("") }
    var packImportBusy by remember { mutableStateOf(false) }
    var packImportStatus by remember { mutableStateOf("") }
    var instanceSort by remember { mutableStateOf(InstanceSort.normalize(GameSettings.instanceSort)) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(modTargetInstance) {
        modUpdateCheck = null
        modUpdateStatus = ""
    }

    fun checkModUpdates() {
        val target = profiles.firstOrNull { it.name == modTargetInstance } ?: return
        if (modUpdateBusy) return
        modUpdateBusy = true
        modUpdateStatus = tr("Проверяем обновления модов…")
        scope.launch {
            try {
                val result = ModrinthApi.checkUpdates(target) { modUpdateStatus = it }
                modUpdateCheck = result
                modUpdateStatus = when {
                    result.total == 0 -> tr("В папке mods нет модов.")
                    result.updates.isEmpty() -> tr("Все моды актуальны (проверено: {0}, не найдено на Modrinth: {1}).", result.total, result.unknown)
                    else -> tr("Найдено обновлений: {0}.", result.updates.size)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                modUpdateStatus = tr("Не удалось проверить обновления модов: {0}", e.message ?: tr("ошибка"))
            } finally {
                modUpdateBusy = false
            }
        }
    }

    fun applyModUpdates() {
        val target = profiles.firstOrNull { it.name == modTargetInstance } ?: return
        val check = modUpdateCheck ?: return
        if (modUpdateBusy) return
        if (gameRunning) {
            modUpdateStatus = tr("Закрой игру перед обновлением модов.")
            return
        }
        modUpdateBusy = true
        modUpdateStatus = tr("Обновляем моды…")
        scope.launch {
            try {
                val report = ModrinthApi.updateMods(target, check) { modUpdateStatus = it }
                modUpdateStatus = report.message
                modUpdateCheck = null
                installedModsRefresh += 1
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                modUpdateStatus = tr("Ошибка: не удалось обновить моды: {0}", e.message ?: tr("ошибка"))
            } finally {
                modUpdateBusy = false
            }
        }
    }

    var showModpacks by remember { mutableStateOf(false) }

    // Общий путь для файла с компьютера и для сборки, скачанной с Modrinth.
    fun importFrom(temporary: Boolean = false, source: suspend () -> File) {
        if (packImportBusy || installing) return
        packImportBusy = true
        packImportStatus = tr("Читаем сборку…")
        scope.launch {
            var downloadedFile: File? = null
            try {
                val chosen = source()
                if (temporary) downloadedFile = chosen
                val index = withContext(kotlinx.coroutines.Dispatchers.IO) { MrPack.read(chosen) }
                val name = MrPack.uniqueName(MrPack.suggestedName(index, tr("Сборка")), profiles.map { it.name })
                val created = Instance(name, index.minecraft, index.loader)
                profiles = profiles + created
                selectedName = created.name
                modTargetInstance = created.name
                if (logInstance.isBlank()) logInstance = created.name
                ProfileStore.save(profiles)
                val report = withContext(kotlinx.coroutines.Dispatchers.IO) {
                    MrPack.install(chosen, index, LauncherPaths.instanceDir(name), { packImportStatus = it })
                }
                packImportStatus = report.message + " " +
                    tr("Экземпляр «{0}» создан: нажми «Установить / проверить файлы», чтобы поставить Minecraft {1} и загрузчик.", name, index.minecraft)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                packImportStatus = tr("Ошибка: не удалось импортировать сборку: {0}", e.message ?: tr("ошибка"))
            } finally {
                downloadedFile?.delete()
                packImportBusy = false
            }
        }
    }

    fun importPack() {
        if (packImportBusy || installing) return
        val dialog = FileDialog(null as Frame?, tr("Выбери файл сборки (.mrpack)"), FileDialog.LOAD)
        dialog.file = "*.mrpack"
        dialog.isVisible = true
        val chosen = dialog.file?.let { File(dialog.directory, it) } ?: return
        importFrom { chosen }
    }

    fun duplicateInstance(source: Instance) {
        if (packImportBusy || installing) return
        if (gameRunning && runningInstance == source.name) {
            packImportStatus = tr("Нельзя копировать экземпляр, пока он запущен.")
            return
        }
        val name = MrPack.uniqueName(tr("{0} (копия)", source.name), profiles.map { it.name })
        packImportBusy = true
        packImportStatus = tr("Копируем экземпляр «{0}»…", source.name)
        scope.launch {
            try {
                val created = withContext(kotlinx.coroutines.Dispatchers.IO) {
                    InstanceCopy.copy(source, name) { packImportStatus = tr("Копируем экземпляр «{0}»: файлов {1}…", source.name, it) }
                }
                profiles = profiles + created
                selectedName = created.name
                ProfileStore.save(profiles)
                packImportStatus = tr("Экземпляр скопирован: «{0}».", created.name)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                packImportStatus = tr("Ошибка: не удалось скопировать экземпляр: {0}", e.message ?: tr("ошибка"))
            } finally {
                packImportBusy = false
            }
        }
    }
    // Иконки расширенного набора создаются при первом обращении и тормозят первое открытие меню: готовим их заранее.
    LaunchedEffect(Unit) {
        withContext(kotlinx.coroutines.Dispatchers.Default) {
            runCatching {
                listOf(
                    Icons.Default.Folder, Icons.Default.Extension, Icons.Default.Info, Icons.Default.Edit, Icons.Default.Settings,
                    Icons.Default.Palette, Icons.Default.Backup, Icons.Default.Upload, Icons.Default.ContentCopy, Icons.Default.Delete
                ).size
            }
        }
    }
    // Сообщение об успешной установке показывается несколько секунд и пропадает; ошибки остаются на экране.
    LaunchedEffect(installStatus, installing) {
        if (!installing && installStatus.isNotBlank() && !I18n.isProblem(installStatus)) {
            kotlinx.coroutines.delay(6000)
            installStatus = ""
        }
    }
    fun renameInstance(target: Instance) {
        if (renameBusy) return
        val newName = renameText.trim()
        if (newName == target.name) { renameTarget = null; return }
        val problem = InstanceRename.validate(newName, target, profiles)
            ?: if (gameRunning && runningInstance == target.name) tr("Не удалось переименовать: {0}", tr("игра запущена")) else null
        if (problem != null) { renameError = problem; return }
        renameBusy = true
        scope.launch {
            try {
                val renamed = withContext(kotlinx.coroutines.Dispatchers.IO) { InstanceRename.rename(target, newName) }
                profiles = profiles.map { if (it.name == target.name) renamed else it }
                if (selectedName == target.name) selectedName = renamed.name
                if (modTargetInstance == target.name) modTargetInstance = renamed.name
                if (logInstance == target.name) logInstance = renamed.name
                ProfileStore.save(profiles)
                renameTarget = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                renameError = e.message ?: tr("Не удалось переименовать: {0}", tr("ошибка"))
            } finally {
                renameBusy = false
            }
        }
    }
    LaunchedEffect(currentPage, modTargetInstance, installedModsRefresh) {
        if (currentPage == "Установленные моды") {
            installedMods = withContext(kotlinx.coroutines.Dispatchers.IO) { InstalledMods.list(modTargetInstance) }
        }
    }
    LaunchedEffect(currentPage, logInstance, logSourceLabel, logRefresh) {
        if (currentPage == "Журнал игры") {
            logView = withContext(kotlinx.coroutines.Dispatchers.IO) {
                GameLogs.load(logInstance, logSourceLabel.ifBlank { null })
            }
        }
    }
    var proxyText by remember { mutableStateOf(Net.savedProxy()) }
    var proxyStatus by remember { mutableStateOf("") }
    var networkReport by remember { mutableStateOf("") }
    var networkChecking by remember { mutableStateOf(false) }

    var microsoftStatus by remember {
        mutableStateOf(tr("Не выполнен вход"))
    }
    var microsoftCode by remember {
        mutableStateOf("")
    }
    var microsoftVerificationUrl by remember {
        mutableStateOf("")
    }
    var microsoftBusy by remember {
        mutableStateOf(false)
    }

    var offlineUsername by remember {
        mutableStateOf(OfflineAccountPreferences.loadUsername())
    }
    var offlineAccounts by remember { mutableStateOf(OfflineAccountPreferences.loadAccounts()) }
    var accountMenuExpanded by remember { mutableStateOf(false) }
    var skinDialogOpen by remember { mutableStateOf(false) }
    var skinRevision by remember { mutableStateOf(0) }
    var showAddOfflineAccountDialog by remember { mutableStateOf(false) }
    var newOfflineUsername by remember { mutableStateOf("") }

    var accountStatus by remember {
        mutableStateOf("")
    }

    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateStatus by remember { mutableStateOf("") }
    var updateChecking by remember { mutableStateOf(false) }
    var updateDownloading by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableStateOf(0f) }
    var updateDismissed by remember { mutableStateOf(false) }
    var autoUpdateCheck by remember { mutableStateOf(GameSettings.autoUpdateCheck) }

    suspend fun checkUpdates(manual: Boolean) {
        val repo = AppInfo.updateRepo()
        if (!Updater.isValidRepo(repo)) {
            if (manual) updateStatus = tr("Укажи репозиторий в виде «владелец/имя».")
            return
        }
        updateChecking = true
        if (manual) updateStatus = tr("Проверяем обновления…")
        try {
            val found = withContext(Dispatchers.IO) { Updater.check(repo) }
            updateInfo = found
            updateDismissed = false
            if (manual) {
                updateStatus = if (found == null) tr("У тебя последняя версия: {0}", AppInfo.VERSION)
                else tr("Доступна версия {0}", found.version)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (manual) updateStatus = tr("Не удалось проверить обновления: {0}", e.message ?: tr("ошибка"))
        } finally {
            updateChecking = false
        }
    }

    fun installUpdate() {
        val info = updateInfo ?: return
        if (updateDownloading) return
        if (installing || gameRunning) {
            updateStatus = tr("Сначала дождись конца установки или закрой игру.")
            return
        }
        if (info.assetUrl == null) {
            // В релизе нет установщика: открываем страницу релиза, чтобы скачать вручную.
            try {
                java.awt.Desktop.getDesktop().browse(java.net.URI(info.pageUrl))
            } catch (e: Exception) {
                updateStatus = tr("Не удалось открыть страницу: {0}", e.message ?: tr("ошибка"))
            }
            return
        }
        updateDownloading = true
        updateProgress = 0f
        updateStatus = tr("Скачиваем обновление…")
        scope.launch {
            try {
                val repo = AppInfo.updateRepo()
                val file = withContext(Dispatchers.IO) {
                    Updater.download(repo, info) { done, total ->
                        if (total > 0) updateProgress = (done.toFloat() / total).coerceIn(0f, 1f)
                    }
                }
                updateStatus = tr("Запускаем установщик…")
                val launchError = withContext(Dispatchers.IO) { Updater.launch(file) }
                if (launchError != null) {
                    // Установщик скачан, но Windows не дал его запустить: подробности в журнал, папку с файлом открываем.
                    withContext(Dispatchers.IO) {
                        try {
                            val log = File(LauncherPaths.root, "logs/update.log")
                            log.parentFile.mkdirs()
                            log.appendText("${java.util.Date()} ${file.absolutePath}\n$launchError\n\n")
                        } catch (_: Exception) { }
                        try { ProcessBuilder("explorer.exe", "/select,${file.absolutePath}").start() } catch (_: Exception) { }
                    }
                    updateStatus = tr("Ошибка: установщик скачан, но не запустился сам. Запусти его вручную: {0}", file.absolutePath)
                    return@launch
                }
                // Установщик заменяет файлы лаунчера, поэтому сам лаунчер закрывается.
                kotlinx.coroutines.delay(800)
                System.exit(0)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateStatus = tr("Не удалось скачать обновление: {0}", e.message ?: tr("ошибка"))
            } finally {
                updateDownloading = false
            }
        }
    }

    // Сообщения, которые уже появились на экране, остались бы на прежнем языке, поэтому при смене языка
    // они обновляются или сбрасываются. Новые сообщения сразу создаются на выбранном языке.
    fun setLanguage(code: String) {
        val language = I18n.normalize(code)
        if (language == I18n.language) return
        I18n.language = language
        try {
            GameSettings.saveLanguage(language)
        } catch (_: Exception) {
            // Не записался файл настроек: язык сменится до закрытия лаунчера.
        }
        fontStatus = ""
        versionStatus = if (versions.isNotEmpty()) {
            tr("Версий загружено: {0}", versions.size)
        } else {
            I18n.retranslate(versionStatus, "Загружаем список версий…", "Не удалось загрузить версии. Проверь интернет.") ?: versionStatus
        }
        if (!installing) {
            status = tr("Готов к работе")
            installStatus = ""
        }
        gameStatus = if (gameRunning) tr("Minecraft запущен…") else tr("Игра не запущена")
        microsoftStatus = if (microsoftBusy) tr("Ожидаем подтверждения в браузере…") else tr("Не выполнен вход")
        accountStatus = ""
        if (!updateDownloading) updateStatus = ""
        javaSettingsStatus = ""
        launchSettingsStatus = ""
        proxyStatus = ""
        installedModsStatus = ""
        foundJavaReport = ""
        if (!networkChecking) networkReport = ""
        settingsError = null
        createError = null
    }

    LaunchedEffect(Unit) {
        if (autoUpdateCheck) {
            kotlinx.coroutines.delay(3_000)
            checkUpdates(manual = false)
        }
    }

    LaunchedEffect(Unit) {
        // Если сеть ещё не поднялась (запуск вместе с системой), пробуем ещё несколько раз.
        for (attempt in 1..4) {
            try {
                versions = VersionRepository.fetch()
                versionStatus = tr("Версий загружено: {0}", versions.size)
                if (versions.isNotEmpty() && versions.none { it.id == newVersion }) {
                    newVersion = versions.firstOrNull { it.type == "release" }?.id ?: versions.first().id
                    newName = "Minecraft $newVersion"
                }
                break
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                versionStatus = tr("Не удалось загрузить версии. Проверь интернет.")
                if (attempt < 4) kotlinx.coroutines.delay(5_000L * attempt)
            }
        }
    }

    SideEffect { dlgPalette = DlgPalette(Accent, SurfaceB, TextMuted) }

    // Шапка окна повторяет цвет фона; задержка ждёт появления окна и конца анимации.
    LaunchedEffect(AppBg) {
        kotlinx.coroutines.delay(400)
        applyCaptionColor(AppBg, TextMain)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            // Цвет текста на кнопках зависит от яркости акцента: тёмный на светлом, белый на тёмном.
            onPrimary = if (Accent.luminance() > 0.45f) Color(0xFF10201C) else Color.White,
            secondary = Accent,
            background = AppBg,
            surface = SurfaceA,
            surfaceContainer = SurfaceB.copy(alpha = 0.90f), // выпадающие меню
            onSurface = TextMain
        ),
        // Скругление выпадающих и контекстных меню (по умолчанию у них extraSmall = 4 dp).
        shapes = androidx.compose.material3.Shapes(extraSmall = RoundedCornerShape(16.dp)),
        typography = Typography().let { t ->
            val sansBold = interfaceFontFamily
            t.copy(
                displayLarge = t.displayLarge.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                displayMedium = t.displayMedium.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                displaySmall = t.displaySmall.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                headlineLarge = t.headlineLarge.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                headlineMedium = t.headlineMedium.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                headlineSmall = t.headlineSmall.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                titleLarge = t.titleLarge.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                titleMedium = t.titleMedium.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                titleSmall = t.titleSmall.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                bodyLarge = t.bodyLarge.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                bodyMedium = t.bodyMedium.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                bodySmall = t.bodySmall.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                labelLarge = t.labelLarge.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                labelMedium = t.labelMedium.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold),
                labelSmall = t.labelSmall.copy(fontFamily = sansBold, fontWeight = FontWeight.Bold)
            )
        }
    ) {
        val baseDensity = LocalDensity.current
        CompositionLocalProvider(
            LocalTextStyle provides LocalTextStyle.current.copy(
                fontFamily = interfaceFontFamily,
                fontWeight = FontWeight.Bold
            ),
            // Масштаб интерфейса: растягивает и размеры, и текст сразу во всём лаунчере (меню и диалоги тоже).
            LocalDensity provides Density(baseDensity.density * uiScale, baseDensity.fontScale)
        ) {
        Box(Modifier.fillMaxSize().background(AppBg)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(AppBg)
                // Ctrl+Shift + колесо мыши меняет масштаб интерфейса, как в браузере.
                .onPointerEvent(PointerEventType.Scroll, PointerEventPass.Initial) { event ->
                    if (event.keyboardModifiers.isCtrlPressed && event.keyboardModifiers.isShiftPressed) {
                        val dy = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                        if (dy != 0f) {
                            val stepped = uiScale + if (dy < 0f) 0.1f else -0.1f
                            val next = (Math.round(stepped * 10f) / 10f).coerceIn(0.8f, 1.6f)
                            if (next != uiScale) {
                                uiScale = next
                                uiScalePending = next
                                try { ThemePreferences.saveProperty("uiScale", next.toString()) } catch (_: Exception) { }
                            }
                            scaleHintTick++
                        }
                        event.changes.forEach { it.consume() }
                    }
                }
        ) {
            if (scaleHintVisible) {
                Surface(
                    color = SurfaceB,
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Accent.copy(alpha = 0.5f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp).zIndex(10f)
                ) {
                    Text(
                        tr("Масштаб: {0}%", Math.round(uiScale * 100)),
                        color = TextMain,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }

            // Боковая панель: в покое узкая (только значки), при наведении курсора плавно раскрывается поверх страницы.
            // Маска логотипа (тёмный рисунок «M» с прозрачностью): рисуется поверх акцентного фона, поэтому значок следует цвету темы.
            val logoMask = remember {
                try {
                    androidx.compose.ui.res.useResource("logo_mask.png") { androidx.compose.ui.res.loadImageBitmap(it) }
                } catch (_: Exception) {
                    null
                }
            }
            val sideSource = remember { MutableInteractionSource() }
            val sideHovered by sideSource.collectIsHoveredAsState()
            // После выбора вкладки панель сворачивается, даже если курсор ещё на ней; снова раскроется, когда курсор уйдёт и вернётся.
            var sideSuppressed by remember { mutableStateOf(false) }
            LaunchedEffect(currentPage) { sideSuppressed = true }
            LaunchedEffect(sideHovered) { if (!sideHovered) sideSuppressed = false }
            val sideOpen = sideHovered && !sideSuppressed
            val sideFrac by animateFloatAsState(
                if (sideOpen) 1f else 0f,
                if (sideOpen) tween(420, easing = FastOutSlowInEasing) else tween(360, easing = FastOutSlowInEasing),
                label = "sideFrac"
            )
            // Подписи проявляются чуть позже, чем раскрывается панель, и исчезают раньше.
            val textFrac = ((sideFrac - 0.45f) / 0.55f).coerceIn(0f, 1f)
            if (sideFrac > 0.01f) {
                // Когда панель раскрыта, остальное окно слегка затемняется, а у края панели ложится тень.
                Box(
                    Modifier
                        .fillMaxSize()
                        .zIndex(0.5f)
                        .graphicsLayer { alpha = sideFrac }
                        .background(Color.Black.copy(alpha = 0.4f))
                )
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .zIndex(0.9f)
                        .offset(x = (68f + 136f * sideFrac).dp)
                        .width(28.dp)
                        .fillMaxHeight()
                        .graphicsLayer { alpha = sideFrac }
                        .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent)))
                )
            }
            Column(
                Modifier
                    .align(Alignment.TopStart)
                    .zIndex(1f)
                    .width((68f + 136f * sideFrac).dp)
                    .fillMaxHeight()
                    .hoverable(sideSource)
                    .background(SurfaceA.copy(alpha = 0.85f))
                    .clipToBounds()
                    .padding(12.dp)
            ) {
                Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Логотип лаунчера: значок перекрашивается в акцентный цвет темы.
                    LogoMark(42.dp, Accent, logoMask)

                    Spacer(Modifier.width(10.dp))

                    Column(Modifier.graphicsLayer { alpha = textFrac }) {
                        Text(
                            "MATERIAL",
                            color = TextMain,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            lineHeight = 17.sp,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            "CLIENT",
                            color = Accent,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            lineHeight = 17.sp,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Группа разделов стоит по вертикали посередине панели.
                Spacer(Modifier.weight(1f))


                // Основные разделы сверху, «Настройки» отдельно внизу.
                val topNav = listOf(
                    "Главная" to Icons.Default.Home,
                    "Экземпляры" to Icons.Default.Computer,
                    "Каталог модов" to Icons.Default.Extension
                )
                // Раздел «Установленные моды» открывается из меню экземпляра, подсвечиваем «Экземпляры».
                val topIndex = topNav.indexOfFirst { it.first == currentPage || (it.first == "Экземпляры" && currentPage == "Установленные моды") }
                val pillY by androidx.compose.animation.core.animateDpAsState(
                    (topIndex.coerceAtLeast(0) * 56).dp,
                    androidx.compose.animation.core.spring(dampingRatio = 0.62f, stiffness = 380f),
                    label = "navPill"
                )
                val pillAlpha by animateFloatAsState(if (topIndex >= 0) 1f else 0f, tween(220), label = "navPillAlpha")
                Box(Modifier.fillMaxWidth()) {
                    // Подсветка выбранного раздела плавно «переезжает» между пунктами с лёгкой пружиной.
                    Box(
                        Modifier
                            .offset(y = pillY)
                            .fillMaxWidth()
                            .height(46.dp)
                            .graphicsLayer { alpha = pillAlpha }
                            .background(AccentSoft, RoundedCornerShape(12.dp))
                    ) {
                        Box(
                            Modifier
                                .align(Alignment.CenterStart)
                                .width(4.dp)
                                .height(22.dp)
                                .background(Accent, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        topNav.forEachIndexed { index, (label, icon) ->
                            SidebarItem(label, icon, index == topIndex, false, textFrac, Accent, AccentSoft, TextMain, TextMuted) { currentPage = label }
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                SidebarItem("Настройки", Icons.Default.Settings, currentPage == "Настройки", true, textFrac, Accent, AccentSoft, TextMain, TextMuted) { currentPage = "Настройки" }
            }


            // Запуск игры нужен и на «Главной», и в нижней панели «Экземпляров».
            val startGame: (Instance?) -> Unit = startGame@{ profileArg ->
                if (installing || gameRunning) return@startGame
                                val profile = profileArg

                                if (profile == null) {
                                    gameStatus = tr("Сначала выбери профиль")
                                } else {
                                    val username = offlineUsername.trim()
                                    val usernameProblem =
                                        OfflineAccountPreferences.validateUsername(username)

                                    if (usernameProblem != null) {
                                        gameStatus = usernameProblem
                                    } else {
                                        gameRunning = true
                                        gameStopRequested = false
                                        gameProcess = null
                                        runningInstance = profile.name
                                        gameStatus = tr("Запускаем Minecraft…")

                                        val startedAt = System.currentTimeMillis()
                                        scope.launch {
                                            try {
                                                val result = withContext(
                                                    kotlinx.coroutines.Dispatchers.IO
                                                ) {
                                                    OfflineAccountPreferences.saveUsername(username)
                                                    // Скин ника кладём в папку экземпляра для CustomSkinLoader (если скин выбран).
                                                    try { OfflineSkins.applyTo(profile.name, username) } catch (_: Exception) { }

                                                    // Проверка файлов, выбор версии (для Forge это установленный
                                                    // профиль Forge) и запуск выполняются вне UI-потока.
                                                    MinecraftLauncher.launchProfile(
                                                        baseVersion = profile.version,
                                                        loader = profile.loader,
                                                        profileName = profile.name,
                                                        username = username,
                                                        javaPath = javaPath.trim(),
                                                        memoryMb = profile.memoryMb,
                                                        extraJvmArgs = profile.jvmArgs,
                                                        // Скачивание Java перед запуском: показываем, что происходит.
                                                        onStatus = { message -> gameStatus = message }
                                                    )
                                                }

                                                gameStatus = result.message

                                                val process = result.process
                                                if (result.success && process == null) {
                                                    gameStatus = tr("Процесс Minecraft не создан")
                                                } else if (process != null) {
                                                    gameProcess = process
                                                    val playedAt = System.currentTimeMillis()
                                                    profiles = profiles.map { if (it.name == profile.name) it.copy(lastPlayed = playedAt) else it }
                                                    withContext(kotlinx.coroutines.Dispatchers.IO) { ProfileStore.save(profiles) }
                                                    val exitCode = withContext(
                                                        kotlinx.coroutines.Dispatchers.IO
                                                    ) {
                                                        process.waitFor()
                                                    }
                                                    // Учитываем время игры (сессия короче секунды не считается).
                                                    val sessionSeconds = (System.currentTimeMillis() - playedAt) / 1000
                                                    profiles = PlayTime.add(profiles, profile.name, sessionSeconds)
                                                    withContext(kotlinx.coroutines.Dispatchers.IO) { ProfileStore.save(profiles) }

                                                    // После падения ищем в журналах понятную причину.
                                                    // Если игру закрыл сам пользователь кнопкой, это не сбой: без подсказок и ошибки.
                                                    val stopped = gameStopRequested
                                                    val crashHint = if (exitCode == 0 || stopped) null else withContext(
                                                        kotlinx.coroutines.Dispatchers.IO
                                                    ) {
                                                        try {
                                                            GameLogs.load(profile.name, GameLogs.LAUNCH).hints.firstOrNull()
                                                                ?: GameLogs.load(profile.name, GameLogs.CRASH)
                                                                    .takeIf { (it.file?.lastModified() ?: 0L) >= startedAt - 5_000 }
                                                                    ?.hints?.firstOrNull()
                                                        } catch (_: Exception) {
                                                            null
                                                        }
                                                    }
                                                    if (exitCode != 0 && !stopped) logInstance = profile.name

                                                    gameStatus = if (stopped) {
                                                        tr("Minecraft закрыт")
                                                    } else if (exitCode == 0) {
                                                        tr("Minecraft завершил работу (код 0)")
                                                    } else {
                                                        tr("Ошибка: Minecraft завершился с кодом {0}. ", exitCode) +
                                                            (crashHint?.let { "$it " } ?: "") +
                                                            tr("Подробности: страница «Журнал игры».")
                                                    }
                                                }
                                            } catch (e: Exception) {
                                                gameStatus =
                                                    tr("Ошибка запуска: {0}", e.message ?: tr("неизвестная ошибка"))
                                            } finally {
                                                gameRunning = false
                                                gameProcess = null
                                                runningInstance = ""
                                            }
                                        }
                                    }
                                }
            }

            // Смена раздела: старая страница уезжает вверх и ещё видна, новая заезжает снизу (как листание).
            AnimatedContent(
                targetState = currentPage,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 68.dp)
                    // Страница чуть отъезжает вправо вместе с раскрытием панели.
                    .graphicsLayer { translationX = 18.dp.toPx() * sideFrac }
                    .background(AppBg)
                    .materialBackdrop(Accent),
                transitionSpec = {
                    (slideInVertically(tween(320, easing = FastOutSlowInEasing)) { (it * 0.4f).toInt() } + fadeIn(tween(240))) togetherWith
                        (slideOutVertically(tween(320, easing = FastOutSlowInEasing)) { -(it * 0.4f).toInt() } + fadeOut(tween(240)))
                },
                label = "page"
            ) { animPage ->
            Column(
                Modifier
                    .fillMaxSize()
                    .then(
                        if (animPage == "Настройки" || animPage == "Главная") run { val pageScroll = rememberScrollState(); Modifier.smoothWheel(pageScroll).verticalScroll(pageScroll) }
                        else Modifier
                    )
                    .padding(horizontal = 30.dp, vertical = 26.dp)
            ) {
                updateInfo?.takeIf { !updateDismissed }?.let { info ->
                    Surface(
                        color = AccentSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Accent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = Accent)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(tr("Доступна новая версия {0}", info.version), color = TextMain, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (updateDownloading) tr("Скачиваем… {0}%", (updateProgress * 100).toInt())
                                    else updateStatus.ifBlank { tr("Сейчас у тебя {0}", AppInfo.VERSION) },
                                    color = if (I18n.isProblem(updateStatus)) MaterialTheme.colorScheme.error else TextMuted,
                                    fontSize = 12.sp,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = { updateDismissed = true }, enabled = !updateDownloading) { Text(tr("Позже")) }
                            Button(onClick = { installUpdate() }, enabled = !updateDownloading) { Text(tr("Обновить лаунчер")) }
                        }
                    }
                }

                if (animPage == "Экземпляры") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                tr(animPage),
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextMain
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                tr("Управляй своими сборками Minecraft"),
                                color = TextMuted
                            )
                        }
                    }
                } else {
                    Text(
                        tr(animPage),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMain
                    )
                }

                Spacer(Modifier.height(6.dp))

                when (animPage) {
                    "Главная" -> {
                        Text(
                            if (selectedProfile != null) tr("Рад видеть тебя, {0}!", offlineUsername.trim().ifBlank { "Player" })
                            else tr("Создай первый экземпляр, чтобы начать играть"),
                            color = TextMuted
                        )
                        Spacer(Modifier.height(18.dp))
                        // Большая карточка: выбранный экземпляр и быстрый запуск.
                        Surface(color = SurfaceA.copy(alpha = PANEL_ALPHA), border = androidx.compose.foundation.BorderStroke(1.dp, TextMain.copy(alpha = 0.10f)), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.padding(22.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Box(
                                    Modifier.size(72.dp).background(AccentSoft, Cookie),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Computer, contentDescription = null, tint = Accent, modifier = Modifier.size(38.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(tr("Продолжить игру"), color = TextMuted, fontSize = 13.sp)
                                    Text(
                                        selectedProfile?.name ?: tr("Нет профиля"),
                                        color = TextMain,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        selectedProfile?.let {
                                            val played = if (it.playTimeSec >= 60) " · " + tr("Играл: {0}", PlayTime.format(it.playTimeSec)) else ""
                                            "${it.version} • ${it.loader}$played"
                                        } ?: "",
                                        color = Accent,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (selectedProfile != null) {
                                    Button(
                                        enabled = !installing && !gameRunning,
                                        onClick = { startGame(selectedProfile) },
                                        modifier = Modifier.height(48.dp).widthIn(min = 160.dp).bouncy(1.03f, 0.95f)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (gameRunning) tr("Запуск…") else tr("Играть"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = { currentPage = "Экземпляры"; showCreateDialog = true },
                                        modifier = Modifier.height(48.dp).bouncy(1.03f, 0.95f)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(tr("Создать экземпляр"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        // Короткая сводка.
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            val totalSec = profiles.sumOf { it.playTimeSec }
                            listOf(
                                tr("Экземпляров") to profiles.size.toString(),
                                tr("Всего в игре") to if (totalSec >= 60) PlayTime.format(totalSec) else "—",
                                tr("Версия лаунчера") to AppInfo.VERSION
                            ).forEach { (label, value) ->
                                Surface(color = SurfaceA.copy(alpha = PANEL_ALPHA), border = androidx.compose.foundation.BorderStroke(1.dp, TextMain.copy(alpha = 0.10f)), shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f)) {
                                    Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                                        Text(label, color = TextMuted, fontSize = 12.sp)
                                        Text(value, color = TextMain, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        Surface(
                            color = AccentSoft,
                            shape = RoundedCornerShape(18.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Accent.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                var releaseNotes by remember { mutableStateOf(ReleaseNotes.cached) }
                                var releaseFailed by remember { mutableStateOf(false) }
                                LaunchedEffect(Unit) {
                                    if (ReleaseNotes.cached == null) {
                                        try {
                                            val loaded = withContext(Dispatchers.IO) { Updater.latestNotes(AppInfo.updateRepo()) }
                                            ReleaseNotes.cached = loaded
                                            releaseNotes = loaded
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (_: Exception) {
                                            releaseFailed = true
                                        }
                                    }
                                }
                                val notes = releaseNotes
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (notes != null) tr("Что нового в {0}", notes.tag) else tr("Что нового"),
                                        color = Accent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (notes != null && notes.pageUrl.isNotBlank()) {
                                        TextButton(onClick = {
                                            try { if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(java.net.URI(notes.pageUrl)) } catch (_: Exception) { }
                                        }) { Text(tr("Открыть на GitHub")) }
                                    }
                                }
                                when {
                                    notes != null && notes.lines.isNotEmpty() ->
                                        notes.lines.forEach { Text("• $it", color = TextMain, fontSize = 13.sp) }
                                    notes != null -> Text(tr("В описании релиза пока нет изменений."), color = TextMuted, fontSize = 13.sp)
                                    releaseFailed -> Text(tr("Не удалось загрузить изменения с GitHub."), color = TextMuted, fontSize = 13.sp)
                                    else -> Text(tr("Загружаем изменения…"), color = TextMuted, fontSize = 13.sp)
                                }
                            }
                        }
                        // Новости Minecraft: последние заметки об обновлениях с сайта Mojang.
                        Spacer(Modifier.height(22.dp))
                        Text(tr("Новости"), fontSize = 18.sp, color = TextMain, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        var newsList by remember { mutableStateOf(MinecraftNews.cached) }
                        var newsFailed by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            if (MinecraftNews.cached == null) {
                                try {
                                    val loaded = MinecraftNews.fetch()
                                    MinecraftNews.cached = loaded
                                    newsList = loaded
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    newsFailed = true
                                }
                            }
                        }
                        val shownNews = newsList
                        when {
                            shownNews != null && shownNews.isNotEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                shownNews.chunked(5).forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        row.forEach { item ->
                                            Surface(
                                                color = SurfaceA.copy(alpha = PANEL_ALPHA),
                                                shape = RoundedCornerShape(12.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                                modifier = Modifier.weight(1f).bouncy(1.02f, 0.98f).clip(RoundedCornerShape(12.dp)).clickable {
                                                    try { if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(java.net.URI(item.url)) } catch (_: Exception) { }
                                                }
                                            ) {
                                                Column {
                                                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                                                        NewsThumbnail(item.imageUrl, Accent, AccentSoft)
                                                        Surface(
                                                            color = Color.Black.copy(alpha = 0.6f),
                                                            shape = RoundedCornerShape(50),
                                                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                                        ) {
                                                            Text(
                                                                if (item.type == "snapshot") tr("Снапшот") else tr("Релиз"),
                                                                color = Accent,
                                                                fontSize = 10.sp,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(item.title, color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                        if (item.summary.isNotBlank()) {
                                                            Text(item.summary, color = TextMuted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                            newsFailed -> Text(tr("Не удалось загрузить новости. Проверь интернет."), color = TextMuted, fontSize = 13.sp)
                            else -> Text(tr("Загружаем новости…"), color = TextMuted, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                    "Экземпляры" -> {
                        Spacer(Modifier.height(14.dp))
                        if (profiles.size > 1 || instanceQuery.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = instanceQuery,
                                onValueChange = { instanceQuery = it },
                                label = { Text(tr("Найти экземпляр")) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (instanceQuery.isNotEmpty()) {
                                        IconButton(onClick = { instanceQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = null)
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(10.dp))
                            Box {
                                OutlinedButton(onClick = { sortMenuOpen = true }) {
                                    Icon(Icons.Default.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        tr("Сортировка: {0}", tr(
                                            when (instanceSort) {
                                                InstanceSort.RECENT -> "Недавно играл"
                                                InstanceSort.NAME -> "По названию"
                                                InstanceSort.VERSION -> "По версии Minecraft"
                                                else -> "В порядке создания"
                                            }
                                        ))
                                    )
                                }
                                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                                    for ((mode, label) in listOf(
                                        InstanceSort.ADDED to "В порядке создания",
                                        InstanceSort.RECENT to "Недавно играл",
                                        InstanceSort.NAME to "По названию",
                                        InstanceSort.VERSION to "По версии Minecraft"
                                    )) {
                                        DropdownMenuItem(
                                            text = { Text(tr(label)) },
                                            leadingIcon = {
                                                if (instanceSort == mode) Icon(Icons.Default.Check, contentDescription = null)
                                            },
                                            onClick = {
                                                instanceSort = mode
                                                GameSettings.saveInstanceSort(mode)
                                                sortMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                            }
                        }
                        if (packImportStatus.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                packImportStatus,
                                color = if (I18n.isProblem(packImportStatus)) MaterialTheme.colorScheme.error else TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                    }

                    "Каталог модов" -> {
                        var catalogKind by remember { mutableStateOf(ContentKind.MOD) }
                        var modInstallStatus by remember { mutableStateOf<String?>(null) }
                        Text(
                            when (catalogKind) {
                                ContentKind.MOD -> if (modQuery.isBlank()) tr("Популярные моды на Modrinth") else tr("Ищи моды и расширяй свою сборку")
                                ContentKind.RESOURCEPACK -> tr("Ресурспаки меняют текстуры и звуки игры")
                                ContentKind.SHADER -> tr("Шейдеры улучшают освещение и картинку")
                            },
                            color = TextMuted
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for ((kind, label) in listOf(
                                ContentKind.MOD to "Моды",
                                ContentKind.RESOURCEPACK to "Ресурспаки",
                                ContentKind.SHADER to "Шейдеры"
                            )) {
                                FilterChip(
                                    selected = catalogKind == kind,
                                    onClick = { if (catalogKind != kind) { catalogKind = kind; mods = emptyList(); modInstallStatus = null } },
                                    label = { Text(tr(label)) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        // Каталог сам подбирает моды под версию Minecraft и загрузчик выбранного экземпляра.
                        val catalogTarget = profiles.firstOrNull { it.name == modTargetInstance }
                        var modLoaderFilter by remember { mutableStateOf(ModLoaders.canonical(catalogTarget?.loader) ?: "Все") }
                        suspend fun loadMods() {
                            modsLoading = true
                            modsError = null
                            try {
                                mods = ModrinthApi.search(
                                    modQuery,
                                    catalogTarget?.version,
                                    if (catalogKind != ContentKind.MOD || modLoaderFilter == "Все") null else modLoaderFilter,
                                    catalogKind.projectType
                                )
                            } catch (e: CancellationException) {
                                // Поиск перезапускается при вводе и смене раздела: отмена не ошибка и на экран не попадает.
                                throw e
                            } catch (e: Exception) {
                                modsError = e.message ?: tr("Не удалось загрузить моды")
                            } finally {
                                modsLoading = false
                            }
                        }
                        LaunchedEffect(modTargetInstance, catalogTarget?.loader) {
                            ModLoaders.canonical(catalogTarget?.loader)?.let { modLoaderFilter = it }
                        }
                        // Поиск запускается сам через долю секунды после последнего символа (кнопка «Найти» остаётся).
                        LaunchedEffect(modTargetInstance, catalogTarget?.version, modLoaderFilter, modQuery, catalogKind) {
                            kotlinx.coroutines.delay(350)
                            loadMods()
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(tr("Установить в:"), color = TextMuted)
                            var targetMenuExpanded by remember { mutableStateOf(false) }
                            Box {
                                TextButton(onClick = { targetMenuExpanded = true }) { Text(modTargetInstance.ifBlank { tr("Выбрать экземпляр") }) }
                                DropdownMenu(expanded = targetMenuExpanded, onDismissRequest = { targetMenuExpanded = false }) {
                                    profiles.forEach { profile -> DropdownMenuItem(text = { Text("${profile.name} (${profile.version})") }, onClick = { modTargetInstance = profile.name; targetMenuExpanded = false }) }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            var loaderMenuExpanded by remember { mutableStateOf(false) }
                            if (catalogKind == ContentKind.MOD) Box {
                                TextButton(onClick = { loaderMenuExpanded = true }) { Text(tr("Загрузчик: {0}", tr(modLoaderFilter))) }
                                DropdownMenu(expanded = loaderMenuExpanded, onDismissRequest = { loaderMenuExpanded = false }) {
                                    listOf("Все", "Fabric", "Forge", "NeoForge", "Quilt").forEach { loader -> DropdownMenuItem(text = { Text(tr(loader)) }, onClick = { modLoaderFilter = loader; loaderMenuExpanded = false }) }
                                }
                            }
                        }
                        if (catalogTarget != null) {
                            Text(
                                when {
                                    catalogKind == ContentKind.RESOURCEPACK -> tr("Показаны ресурспаки для Minecraft {0}", catalogTarget.version)
                                    catalogKind == ContentKind.SHADER -> tr("Показаны шейдеры для Minecraft {0}. Для них в игре нужен мод Iris (Fabric и Quilt) или OptiFine.", catalogTarget.version)
                                    modLoaderFilter == "Все" -> tr("Показаны моды для Minecraft {0}", catalogTarget.version)
                                    else -> tr("Показаны моды для Minecraft {0} и загрузчика {1}", catalogTarget.version, modLoaderFilter)
                                },
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        modInstallStatus?.let { Text(it, color = if (I18n.isProblem(it)) MaterialTheme.colorScheme.error else TextMuted, fontSize = 12.sp) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = modQuery,
                                onValueChange = { modQuery = it },
                                label = { Text(when (catalogKind) { ContentKind.MOD -> tr("Название мода"); ContentKind.RESOURCEPACK -> tr("Название ресурспака"); ContentKind.SHADER -> tr("Название шейдера") }) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )

                            Button(
                                onClick = { scope.launch { loadMods() } },
                                enabled = !modsLoading
                            ) {
                                Text(if (modsLoading) tr("Поиск...") else tr("Найти"))
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        modsError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }

                        if (modsLoading) {
                            CircularProgressIndicator()
                        } else if (mods.isEmpty() && modsError == null) {
                            Text(if (catalogKind == ContentKind.MOD) tr("Для этой версии Minecraft и загрузчика ничего не найдено.") else tr("Для этой версии Minecraft ничего не найдено."), color = TextMuted)
                        }

                        // Что уже стоит в выбранной сборке: список обновляется после каждой установки.
                        var installedIds by remember(modTargetInstance, catalogKind) { mutableStateOf(emptySet<String>()) }
                        LaunchedEffect(modTargetInstance, catalogKind, modInstalledCount) {
                            installedIds = if (modTargetInstance.isBlank()) emptySet() else installedProjects(
                                File(InstalledMods.dir(modTargetInstance).parentFile, catalogKind.folder), catalogKind.extensions
                            )
                        }

                        // Список подгружается порциями, когда долистываешь до конца.
                        var noMoreMods by remember(modTargetInstance, catalogTarget?.version, modLoaderFilter, modQuery, catalogKind) { mutableStateOf(false) }

                        // Новый поиск или фильтр начинается с верха списка.
                        val catalogState = remember(modTargetInstance, modLoaderFilter, modQuery, catalogKind) {
                            androidx.compose.foundation.lazy.LazyListState()
                        }
                        LazyColumn(
                            state = catalogState,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(mods) { mod ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ModrinthProjectIcon(mod.iconUrl, mod.title)
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                mod.title,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextMain
                                            )

                                            Text(
                                                mod.description,
                                                color = TextMuted,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            Text(
                                                tr("Автор: {0} • Загрузок: {1}", mod.author, String.format(java.util.Locale.US, "%,d", mod.downloads)),
                                                color = TextMuted,
                                                fontSize = 11.sp,
                                                maxLines = 1
                                            )
                                        }
                                        val queueKey = "$modTargetInstance|$catalogKind|${mod.id}"
                                        Box {
                                        Button(enabled = mod.id !in installedIds && queueKey !in modQueue, onClick = {
                                            val target = profiles.firstOrNull { it.name == modTargetInstance }
                                            val kind = catalogKind
                                            if (target == null) { modInstallStatus = tr("Ошибка: сначала создай экземпляр") }
                                            else if (kind == ContentKind.MOD && modLoaderFilter != "Все" && !target.loader.equals(modLoaderFilter, true)) { modInstallStatus = tr("Ошибка: выбранный экземпляр использует {0}, а фильтр — {1}", target.loader, modLoaderFilter) }
                                            else {
                                                modQueue = modQueue + queueKey
                                                modInstallStatus = null
                                                scope.launch {
                                                    try {
                                                        modDownloadSlots.withPermit {
                                                            val result = if (kind == ContentKind.MOD) ModrinthApi.installLatestCompatible(mod.id, target) { }
                                                                else ModrinthApi.installContent(kind, mod.id, target) { }
                                                            // Сразу пишем «Установлено», не дожидаясь перепроверки папки.
                                                            installedIds = installedIds + mod.id
                                                            // Сверху пишем только о проблемах.
                                                            if (I18n.isProblem(result)) modInstallStatus = result
                                                        }
                                                    }
                                                    catch (e: CancellationException) { throw e }
                                                    catch (e: Exception) { modInstallStatus = tr("Ошибка установки {0}: {1}", mod.title, e.message ?: e.javaClass.simpleName) }
                                                    finally {
                                                        modQueue = modQueue - queueKey
                                                        modInstalledCount++
                                                    }
                                                }
                                            }
                                        }) { Text(if (mod.id in installedIds) tr("Установлено") else tr("Установить")) }
                                        // Волна лежит поверх и повторяет размер кнопки.
                                        if (queueKey in modQueue) WavyOutline(Accent, Modifier.matchParentSize())
                                        }
                                    }
                                }
                            }
                            if (mods.isNotEmpty() && !noMoreMods && !modsLoading) item {
                                LaunchedEffect(mods.size, modTargetInstance, modLoaderFilter, modQuery, catalogKind) {
                                    try {
                                        val more = ModrinthApi.search(
                                            modQuery,
                                            catalogTarget?.version,
                                            if (catalogKind != ContentKind.MOD || modLoaderFilter == "Все") null else modLoaderFilter,
                                            catalogKind.projectType,
                                            offset = mods.size
                                        )
                                        val fresh = more.filter { new -> mods.none { it.id == new.id } }
                                        if (fresh.isEmpty()) noMoreMods = true else mods = mods + fresh
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Exception) {
                                        noMoreMods = true
                                    }
                                }
                                LinearProgressIndicator(Modifier.fillMaxWidth())
                            }
                        }
                    }

                    "Установленные моды" -> {
                        Text(
                            tr("Включай, выключай и удаляй моды выбранного экземпляра"),
                            color = TextMuted
                        )

                        Spacer(Modifier.height(14.dp))

                        var modsPageMenuExpanded by remember { mutableStateOf(false) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(tr("Экземпляр:"), color = TextMuted)
                            Box {
                                TextButton(onClick = { modsPageMenuExpanded = true }) {
                                    Text(modTargetInstance.ifBlank { tr("Выбрать экземпляр") })
                                }
                                DropdownMenu(
                                    expanded = modsPageMenuExpanded,
                                    onDismissRequest = { modsPageMenuExpanded = false }
                                ) {
                                    profiles.forEach { profile ->
                                        DropdownMenuItem(
                                            text = { Text("${profile.name} (${profile.version})") },
                                            onClick = {
                                                modTargetInstance = profile.name
                                                installedModsStatus = ""
                                                modsPageMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            OutlinedButton(
                                onClick = { checkModUpdates() },
                                enabled = modTargetInstance.isNotBlank() && !modUpdateBusy
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (modUpdateBusy) tr("Проверяем…") else tr("Проверить обновления модов"))
                            }
                            OutlinedButton(onClick = {
                                installedModsStatus = ""
                                installedModsRefresh += 1
                            }) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Обновить"))
                            }
                            OutlinedButton(
                                onClick = {
                                    try {
                                        val folder = InstalledMods.dir(modTargetInstance)
                                        folder.mkdirs()
                                        if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(folder)
                                    } catch (e: Exception) {
                                        installedModsStatus = tr("Не удалось открыть папку: {0}", e.message ?: e.javaClass.simpleName)
                                    }
                                },
                                enabled = modTargetInstance.isNotBlank()
                            ) {
                                Text(tr("Открыть папку"))
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Text(
                            if (modTargetInstance.isBlank()) {
                                tr("Сначала создай экземпляр.")
                            } else {
                                tr("Модов: {0}, выключено: {1}. Выключенный мод остаётся в папке с расширением .jar.disabled, игра его не загружает.", installedMods.size, installedMods.count { !it.enabled })
                            },
                            color = TextMuted,
                            fontSize = 12.sp
                        )

                        if (installedModsStatus.isNotBlank()) {
                            Text(
                                installedModsStatus,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp
                            )
                        }

                        if (modUpdateStatus.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                modUpdateStatus,
                                color = if (I18n.isProblem(modUpdateStatus)) MaterialTheme.colorScheme.error else TextMuted,
                                fontSize = 12.sp
                            )
                        }

                        modUpdateCheck?.takeIf { it.updates.isNotEmpty() }?.let { check ->
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = AccentSoft,
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Accent.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(tr("Доступно обновлений: {0}", check.updates.size), color = TextMain, fontWeight = FontWeight.SemiBold)
                                        check.updates.take(6).forEach { update ->
                                            Text(
                                                "${update.title}: ${update.currentVersion} → ${update.newVersion}",
                                                color = TextMuted,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (check.updates.size > 6) {
                                            Text(tr("и ещё {0}", check.updates.size - 6), color = TextMuted, fontSize = 12.sp)
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Button(onClick = { applyModUpdates() }, enabled = !modUpdateBusy) {
                                        Text(tr("Обновить все"))
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        if (installedMods.isEmpty() && modTargetInstance.isNotBlank()) {
                            Text(
                                tr("В папке mods пока ничего нет. Моды можно поставить из каталога."),
                                color = TextMuted
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { currentPage = "Каталог модов" }) {
                                Text(tr("Открыть каталог модов"))
                            }
                        }

                        var modIcons by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
                        LaunchedEffect(installedMods, modTargetInstance) {
                            modIcons = installedIcons(InstalledMods.dir(modTargetInstance), installedMods.map { it.fileName })
                        }

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(installedMods, key = { it.fileName }) { mod ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = mod.enabled,
                                            onCheckedChange = { wanted ->
                                                installedModsStatus =
                                                    InstalledMods.setEnabled(modTargetInstance, mod.fileName, wanted).orEmpty()
                                                installedModsRefresh += 1
                                            }
                                        )
                                        ModrinthProjectIcon(modIcons[mod.fileName], mod.name)
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                listOfNotNull(mod.name, mod.version).joinToString("  "),
                                                color = if (mod.enabled) TextMain else TextMuted,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                listOfNotNull(mod.loader, InstalledMods.sizeText(mod.sizeBytes), mod.fileName)
                                                    .joinToString("  •  "),
                                                color = TextMuted,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!mod.enabled) {
                                            Text(tr("Выключен"), color = TextMuted, fontSize = 12.sp)
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        TextButton(onClick = { modDeleteTarget = mod }) {
                                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(tr("Удалить"))
                                        }
                                    }
                                }
                            }
                        }

                        if (modDeleteTarget != null) {
                            val dialogAnim = rememberDialogAnim()
                            AlertDialog(
                                modifier = Modifier.dialogPop(dialogAnim),
                                onDismissRequest = { dialogAnim.close { modDeleteTarget = null } },
                                title = { Text(tr("Удалить мод?")) },
                                text = {
                                    Text(tr("Файл {0} будет удалён с диска без возможности восстановления.", modDeleteTarget?.fileName ?: ""))
                                },
                                confirmButton = {
                                    TextButton(onClick = {
                                        val target = modDeleteTarget
                                        if (target != null) {
                                            installedModsStatus = InstalledMods.delete(modTargetInstance, target.fileName).orEmpty()
                                            installedModsRefresh += 1
                                        }
                                        dialogAnim.close { modDeleteTarget = null }
                                    }) { Text(tr("Удалить")) }
                                },
                                dismissButton = { TextButton(onClick = { dialogAnim.close { modDeleteTarget = null } }) { Text(tr("Отмена")) } }
                            )
                        }
                    }

                    "Журнал игры" -> {
                        Text(
                            tr("Вывод запуска, latest.log и последний краш-репорт выбранного экземпляра"),
                            color = TextMuted
                        )

                        Spacer(Modifier.height(14.dp))

                        var logMenuExpanded by remember { mutableStateOf(false) }
                        var logActionStatus by remember { mutableStateOf("") }
                        val currentLog = logView
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(tr("Экземпляр:"), color = TextMuted)
                            Box {
                                TextButton(onClick = { logMenuExpanded = true }) {
                                    Text(logInstance.ifBlank { tr("Выбрать экземпляр") })
                                }
                                DropdownMenu(
                                    expanded = logMenuExpanded,
                                    onDismissRequest = { logMenuExpanded = false }
                                ) {
                                    profiles.forEach { profile ->
                                        DropdownMenuItem(
                                            text = { Text("${profile.name} (${profile.version})") },
                                            onClick = {
                                                logInstance = profile.name
                                                logSourceLabel = ""
                                                logActionStatus = ""
                                                logMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            OutlinedButton(onClick = {
                                logActionStatus = ""
                                logRefresh += 1
                            }) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Обновить"))
                            }
                            OutlinedButton(
                                onClick = {
                                    logActionStatus = try {
                                        java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(
                                            java.awt.datatransfer.StringSelection(currentLog?.text.orEmpty()),
                                            null
                                        )
                                        tr("Журнал скопирован в буфер обмена.")
                                    } catch (e: Exception) {
                                        tr("Не удалось скопировать: {0}", e.message ?: e.javaClass.simpleName)
                                    }
                                },
                                enabled = currentLog != null && currentLog.text.isNotEmpty()
                            ) {
                                Text(tr("Копировать"))
                            }
                            OutlinedButton(
                                onClick = {
                                    try {
                                        val folder = currentLog?.file?.parentFile ?: LauncherPaths.instanceDir(logInstance)
                                        folder.mkdirs()
                                        if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(folder)
                                    } catch (e: Exception) {
                                        logActionStatus = tr("Не удалось открыть папку: {0}", e.message ?: e.javaClass.simpleName)
                                    }
                                },
                                enabled = logInstance.isNotBlank()
                            ) {
                                Text(tr("Открыть папку"))
                            }
                        }

                        if (currentLog != null && currentLog.sources.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                currentLog.sources.forEach { label ->
                                    FilterChip(
                                        selected = currentLog.selected == label,
                                        onClick = { logSourceLabel = label },
                                        label = { Text(tr(label)) }
                                    )
                                }
                            }
                        }

                        if (currentLog != null && currentLog.hints.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = AccentSoft,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        tr("Возможные причины"),
                                        color = Accent,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    currentLog.hints.forEach { hint ->
                                        Text("• $hint", color = TextMain, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        if (logActionStatus.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(logActionStatus, color = TextMuted, fontSize = 12.sp)
                        }

                        Spacer(Modifier.height(10.dp))

                        if (currentLog == null || currentLog.sources.isEmpty()) {
                            Text(
                                if (logInstance.isBlank()) tr("Сначала создай экземпляр.")
                                else tr("Журналов пока нет: они появятся после первого запуска игры."),
                                color = TextMuted
                            )
                        } else {
                            val logLines = remember(currentLog.text) { currentLog.text.lines() }
                            val logListState = rememberLazyListState()
                            LaunchedEffect(logLines) {
                                if (logLines.isNotEmpty()) logListState.scrollToItem(logLines.lastIndex)
                            }
                            Surface(
                                color = SurfaceA.copy(alpha = PANEL_ALPHA), border = androidx.compose.foundation.BorderStroke(1.dp, TextMain.copy(alpha = 0.10f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f)
                            ) {
                                LazyColumn(
                                    state = logListState,
                                    modifier = Modifier.fillMaxSize().padding(10.dp)
                                ) {
                                    items(logLines) { line ->
                                        val problem = line.contains("ERROR") || line.contains("FATAL") || line.contains("Exception")
                                        Text(
                                            line,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = if (problem) MaterialTheme.colorScheme.error else TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "Настройки" -> {
                        var settingsTab by remember { mutableStateOf("look") }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                            listOf(
                                "look" to "Внешний вид",
                                "java" to "Java и память",
                                "network" to "Сеть",
                                "about" to "О лаунчере"
                            ).forEach { (tabId, tabLabel) ->
                                val tabSelected = settingsTab == tabId
                                Surface(
                                    color = if (tabSelected) AccentSoft else Color.Transparent,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { settingsTab = tabId }
                                ) {
                                    Text(
                                        tr(tabLabel),
                                        color = if (tabSelected) Accent else TextMuted,
                                        fontWeight = if (tabSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        Spacer(Modifier.height(16.dp))

                        // Смена вкладки настроек: содержимое сдвигается вбок в сторону новой вкладки и плавно проявляется.
                        val settingsTabOrder = listOf("look", "java", "network", "about")
                        AnimatedContent(
                            targetState = settingsTab,
                            modifier = Modifier.fillMaxWidth(),
                            transitionSpec = {
                                val dir = if (settingsTabOrder.indexOf(targetState) >= settingsTabOrder.indexOf(initialState)) 1 else -1
                                (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { dir * (it / 6) } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { -dir * (it / 6) } + fadeOut(tween(180)))
                            },
                            label = "settingsTab"
                        ) { animTab ->
                        Column(Modifier.fillMaxWidth()) {
                        if (animTab == "look") {
                        Text(tr("Язык интерфейса"), fontSize = 18.sp, color = TextMain, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = uiLanguage == I18n.RU, onClick = { setLanguage(I18n.RU) }, label = { Text("Русский") })
                            FilterChip(selected = uiLanguage == I18n.EN, onClick = { setLanguage(I18n.EN) }, label = { Text("English") })
                        }
                        Text(tr("Выбор сохраняется и применяется сразу. Сообщения, уже показанные на экране, при переключении очищаются."), color = TextMuted, fontSize = 12.sp)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            tr("Настрой Material Client под себя"),
                            color = TextMuted
                        )

                        Spacer(Modifier.height(20.dp))

                        Text(
                            tr("Цвет интерфейса"),
                            fontSize = 18.sp,
                            color = TextMain,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            tr("Выбери основной акцент для кнопок, выделения и элементов навигации"),
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AccentPalette.forEach { (name, swatch) ->
                                val picked = accentChoice == name
                                Box(
                                    Modifier
                                        .size(40.dp)
                                        .bouncy(1.12f, 0.9f)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(if (picked) 3.dp else 1.dp, if (picked) TextMain else Color.White.copy(alpha = 0.18f), CircleShape)
                                        .clickable { accentChoice = name; ThemePreferences.save(accentChoice, customHex) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (picked) Icon(Icons.Default.Check, contentDescription = tr(name), tint = Color(0xFF10201C), modifier = Modifier.size(22.dp))
                                }
                            }
                            FilterChip(
                                selected = accentChoice == "Свой цвет",
                                onClick = { accentChoice = "Свой цвет"; ThemePreferences.save(accentChoice, customHex) },
                                label = { Text(tr("Свой цвет")) },
                                modifier = Modifier.height(40.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            tr("Выбран цвет: {0}", tr(accentChoice)),
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(tr("Режим AMOLED"), fontSize = 18.sp, color = TextMain, fontWeight = FontWeight.SemiBold)
                                Text(
                                    tr("Чёрный фон и почти чёрные панели: экономит заряд на OLED-экранах и выглядит глубже."),
                                    color = TextMuted,
                                    fontSize = 13.sp
                                )
                            }
                            Switch(
                                checked = amoled,
                                onCheckedChange = {
                                    amoled = it
                                    try { ThemePreferences.saveProperty("amoled", it.toString()) } catch (_: Exception) { }
                                }
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(tr("Снег зимой"), fontSize = 18.sp, color = TextMain, fontWeight = FontWeight.SemiBold)
                                Text(tr("Падающие снежинки с декабря по март."), color = TextMuted, fontSize = 13.sp)
                            }
                            Switch(
                                checked = snow,
                                onCheckedChange = {
                                    snow = it
                                    try { ThemePreferences.saveProperty("snow", it.toString()) } catch (_: Exception) { }
                                }
                            )
                        }
                        if (accentChoice == "Свой цвет") {
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customHex,
                                    onValueChange = { customHex = it },
                                    label = { Text(tr("Свой цвет HEX")) },
                                    placeholder = { Text("#72E5D1") },
                                    singleLine = true,
                                    modifier = Modifier.widthIn(min = 180.dp, max = 280.dp)
                                )
                                Button(onClick = {
                                    customHex = if (customHex.startsWith("#")) customHex else "#$customHex"
                                    ThemePreferences.save(accentChoice, customHex)
                                }) { Text(tr("Применить")) }
                            }
                            Text(tr("Введи цвет в формате #RRGGBB. Фон автоматически подстроится мягким оттенком."), color = TextMuted, fontSize = 12.sp)
                        }

                        Spacer(Modifier.height(20.dp))
                        Text(tr("Шрифт интерфейса"), fontSize = 18.sp, color = TextMain, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(tr("Выбери исходный шрифт или загрузи свой файл TTF/OTF. Выбор сохранится после перезапуска."), color = TextMuted, fontSize = 13.sp)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(onClick = {
                                saveFontPath("")
                                fontStatus = tr("Используется исходный шрифт лаунчера")
                            }) { Text(tr("Стандартный")) }
                            Button(onClick = {
                                try {
                                    val dialog = FileDialog(null as Frame?, tr("Выбери файл шрифта"), FileDialog.LOAD)
                                    dialog.setFilenameFilter { _, name -> name.endsWith(".ttf", true) || name.endsWith(".otf", true) }
                                    dialog.isVisible = true
                                    val chosen = if (dialog.file != null && dialog.directory != null) File(dialog.directory, dialog.file) else null
                                    if (chosen != null && chosen.isFile) {
                                        // Validate that Java can read this font before persisting it.
                                        java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, chosen)
                                        saveFontPath(chosen.absolutePath)
                                        fontStatus = tr("Применён шрифт: {0}", chosen.name)
                                    }
                                } catch (e: Throwable) {
                                    fontStatus = tr("Не удалось загрузить шрифт. Выбери корректный TTF/OTF-файл.")
                                }
                            }) { Text(tr("Выбрать свой шрифт…")) }
                        }
                        if (selectedFontPath.isNotBlank()) {
                            Text(tr("Файл: {0}", File(selectedFontPath).name), color = TextMuted, fontSize = 12.sp)
                        }
                        if (fontStatus.isNotBlank()) {
                            Text(fontStatus, color = TextMuted, fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(20.dp))

                        Text(tr("Масштаб интерфейса"), fontSize = 18.sp, color = TextMain, fontWeight = FontWeight.SemiBold)
                        Text(
                            tr("{0}% — подходит, если при развёрнутом окне всё слишком мелкое", (uiScalePending * 100).toInt()),
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                        Slider(
                            value = uiScalePending,
                            onValueChange = { uiScalePending = it },
                            onValueChangeFinished = {
                                uiScale = uiScalePending
                                try { ThemePreferences.saveProperty("uiScale", uiScale.toString()) } catch (_: Exception) { }
                            },
                            valueRange = 0.8f..1.6f,
                            steps = 7,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                uiScalePending = 1.0f
                                uiScale = 1.0f
                                try { ThemePreferences.saveProperty("uiScale", "1.0") } catch (_: Exception) { }
                            }) { Text(tr("Сбросить масштаб")) }
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            tr("Размер карточек экземпляров"),
                            fontSize = 18.sp,
                            color = TextMain,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            tr("{0}% — меняет размер карточек в библиотеке", (cardScale * 100).toInt()),
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                        Slider(
                            value = cardScale,
                            onValueChange = { cardScale = it },
                            onValueChangeFinished = {
                                val props = ThemePreferences.load()
                                props.setProperty("instanceCardScale", cardScale.toString())
                                val settingsFile = File(System.getProperty("user.home"), ".material-client/settings.properties")
                                settingsFile.parentFile?.mkdirs()
                                settingsFile.outputStream().use { props.store(it, "Material Client settings") }
                            },
                            valueRange = 0.8f..1.2f,
                            steps = 3,
                            modifier = Modifier.fillMaxWidth()
                        )

                        }

                        if (animTab == "java") {
                        Text(
                            tr("Настройки лаунчера"),
                            fontSize = 18.sp,
                            color = TextMain,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            tr("Папка данных: {0}/.material-client", System.getProperty("user.home")),
                            color = TextMuted
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "Java",
                            color = TextMain,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.height(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = autoJava,
                                onCheckedChange = {
                                    autoJava = it
                                    javaSettingsStatus = try {
                                        GameSettings.saveAutoJava(it)
                                        if (it) tr("Нужная Java будет скачиваться автоматически.") else tr("Автоматическая загрузка Java выключена.")
                                    } catch (e: Exception) {
                                        tr("Не удалось сохранить: {0}", e.message ?: tr("ошибка"))
                                    }
                                }
                            )
                            Text(tr("Скачивать нужную Java автоматически"), color = TextMain, fontSize = 13.sp)
                        }

                        Text(
                            tr("Лаунчер сам выбирает Java под версию игры: 1.20.5 и новее — Java 21, 1.18–1.20.4 — Java 17, старше — Java 8 (Forge и OptiFine для старых версий работают только на Java 8). Если подходящей Java на компьютере нет, она скачивается у Mojang в папку .material-client/runtime."),
                            color = TextMuted,
                            fontSize = 12.sp
                        )

                        Spacer(Modifier.height(8.dp))

                        OutlinedTextField(
                            value = javaPath,
                            onValueChange = {
                                javaPath = it
                                javaSettingsStatus = ""
                            },
                            label = { Text(tr("Путь к javaw.exe (необязательно)")) },
                            placeholder = {
                                Text(tr("Пусто — Java выбирается автоматически"))
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(8.dp))

                        Button(
                            onClick = {
                                val javaFile = File(javaPath.trim())
                                if (javaPath.isBlank()) {
                                    javaSettingsStatus = try {
                                        JavaPreferences.saveJavaPath("")
                                        tr("Java будет выбираться автоматически.")
                                    } catch (e: Exception) {
                                        tr("Не удалось сохранить: {0}", e.message ?: tr("ошибка"))
                                    }
                                } else if (!javaFile.isFile ||
                                    !(javaFile.name.equals("javaw.exe", true) ||
                                            javaFile.name.equals("java.exe", true) ||
                                            javaFile.name.equals("java", true))
                                ) {
                                    javaSettingsStatus =
                                        tr("Файл не найден. Укажи полный путь к javaw.exe или оставь поле пустым.")
                                } else {
                                    try {
                                        JavaPreferences.saveJavaPath(javaFile.absolutePath)
                                        javaSettingsStatus = tr("Путь к Java сохранён.")
                                    } catch (e: Exception) {
                                        javaSettingsStatus =
                                            tr("Не удалось сохранить: {0}", e.message ?: tr("ошибка"))
                                    }
                                }
                            }
                        ) {
                            Text(tr("Сохранить Java"))
                        }

                        if (javaSettingsStatus.isNotBlank()) {
                            Text(
                                javaSettingsStatus,
                                color = if (I18n.isProblem(javaSettingsStatus)) MaterialTheme.colorScheme.error else TextMuted
                            )
                        }

                        Text(
                            tr("Если указанная Java не подходит версии игры, лаунчер подберёт или скачает подходящую сам."),
                            color = TextMuted,
                            fontSize = 12.sp
                        )

                        Spacer(Modifier.height(8.dp))

                        Button(
                            onClick = {
                                // Поиск обходит папки на диске, поэтому идёт в фоне и не подвешивает окно.
                                scope.launch {
                                    foundJavaReport = withContext(Dispatchers.IO) {
                                        val found = JavaInfo.findInstalled()
                                        if (found.isEmpty()) {
                                            tr("Установленных Java не найдено.")
                                        } else {
                                            found.joinToString("\n") { "Java ${JavaInfo.detectMajor(it) ?: "?"} — ${it.absolutePath}" }
                                        }
                                    }
                                }
                            }
                        ) {
                            Text(tr("Показать найденные Java"))
                        }

                        if (foundJavaReport.isNotBlank()) {
                            Text(
                                foundJavaReport,
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            tr("Память и JVM-аргументы"),
                            color = TextMain,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.height(8.dp))

                        OutlinedTextField(
                            value = globalMemoryText,
                            onValueChange = {
                                globalMemoryText = it
                                launchSettingsStatus = ""
                            },
                            label = { Text(tr("Память игры по умолчанию, МБ (пусто — автоматически)")) },
                            placeholder = { Text(tr("Например 4096")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            if (totalRamMb != null) {
                                tr(
                                    "Автоматически: {0} МБ для чистой игры и {1} МБ с модами (всего в компьютере {2} ГБ). Для отдельного экземпляра память можно задать в его меню (правая кнопка мыши → Настройки).",
                                    GameMemory.autoMb("Vanilla", totalRamMb), GameMemory.autoMb("Forge", totalRamMb), totalRamMb / 1024
                                )
                            } else {
                                tr(
                                    "Автоматически: {0} МБ для чистой игры и {1} МБ с модами. Для отдельного экземпляра память можно задать в его меню (правая кнопка мыши → Настройки).",
                                    GameMemory.autoMb("Vanilla", totalRamMb), GameMemory.autoMb("Forge", totalRamMb)
                                )
                            },
                            color = TextMuted,
                            fontSize = 12.sp
                        )

                        Spacer(Modifier.height(8.dp))

                        OutlinedTextField(
                            value = globalJvmArgsText,
                            onValueChange = {
                                globalJvmArgsText = it
                                launchSettingsStatus = ""
                            },
                            label = { Text(tr("Дополнительные JVM-аргументы для всех экземпляров")) },
                            placeholder = { Text("-XX:+UseG1GC -Dfile.encoding=UTF-8") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(8.dp))

                        Button(
                            onClick = {
                                val problem = GameMemory.validate(globalMemoryText) ?: JvmArgs.validate(globalJvmArgsText)
                                if (problem != null) {
                                    launchSettingsStatus = problem
                                } else {
                                    launchSettingsStatus = try {
                                        GameSettings.saveMemoryMb(GameMemory.parse(globalMemoryText))
                                        GameSettings.saveJvmArgs(globalJvmArgsText)
                                        tr("Параметры запуска сохранены.")
                                    } catch (e: Exception) {
                                        tr("Не удалось сохранить: {0}", e.message ?: tr("ошибка"))
                                    }
                                }
                            }
                        ) {
                            Text(tr("Сохранить параметры запуска"))
                        }

                        if (launchSettingsStatus.isNotBlank()) {
                            Text(
                                launchSettingsStatus,
                                color = if (I18n.isKey(launchSettingsStatus, "Параметры запуска сохранены.")) TextMuted else MaterialTheme.colorScheme.error
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        }

                        if (animTab == "about") {
                            Text("Material Client", fontSize = 18.sp, color = TextMain, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(6.dp))
                            Text(tr("Версия {0}", AppInfo.VERSION), color = TextMuted)
                            Spacer(Modifier.height(20.dp))
                            Text(tr("Обновления"), color = TextMain, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = autoUpdateCheck,
                                    onCheckedChange = {
                                        autoUpdateCheck = it
                                        try { GameSettings.saveAutoUpdateCheck(it) } catch (_: Exception) { }
                                    }
                                )
                                Text(tr("Проверять обновления при запуске"), color = TextMain, fontSize = 13.sp)
                            }
                            Spacer(Modifier.height(8.dp))
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { scope.launch { checkUpdates(manual = true) } },
                                enabled = !updateChecking
                            ) {
                                Text(if (updateChecking) tr("Проверяем…") else tr("Проверить обновления"))
                            }
                            if (updateStatus.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    updateStatus,
                                    color = if (I18n.isProblem(updateStatus)) MaterialTheme.colorScheme.error else TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        if (animTab == "network") {
                        Text(
                            tr("Сеть"),
                            color = TextMain,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.height(8.dp))

                        OutlinedTextField(
                            value = proxyText,
                            onValueChange = {
                                proxyText = it
                                proxyStatus = ""
                            },
                            label = { Text(tr("Прокси (необязательно)")) },
                            placeholder = { Text(tr("127.0.0.1:7890 или socks5://127.0.0.1:1080")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(8.dp))

                        Button(
                            onClick = {
                                val problem = Net.validateProxy(proxyText)
                                if (problem != null) {
                                    proxyStatus = problem
                                } else {
                                    try {
                                        Net.saveProxy(proxyText)
                                        Net.applyProxy(proxyText)
                                        proxyStatus = if (proxyText.isBlank()) {
                                            tr("Прокси не задан: используются системные настройки.")
                                        } else {
                                            tr("Прокси сохранён.")
                                        }
                                    } catch (e: Exception) {
                                        proxyStatus = tr("Не удалось сохранить: {0}", e.message ?: tr("ошибка"))
                                    }
                                }
                            }
                        ) {
                            Text(tr("Сохранить прокси"))
                        }

                        if (proxyStatus.isNotBlank()) {
                            Text(
                                proxyStatus,
                                color = if (I18n.isProblem(proxyStatus)) MaterialTheme.colorScheme.error else TextMuted
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        Button(
                            onClick = {
                                if (!networkChecking) {
                                    networkChecking = true
                                    networkReport = tr("Проверяем сайты…")
                                    scope.launch {
                                        networkReport = try {
                                            withContext(Dispatchers.IO) { Net.checkAll() }
                                        } catch (e: Exception) {
                                            tr("Не удалось выполнить проверку: {0}", e.message ?: tr("ошибка"))
                                        }
                                        networkChecking = false
                                    }
                                }
                            }
                        ) {
                            Text(if (networkChecking) tr("Проверяем…") else tr("Проверить сеть"))
                        }

                        if (networkReport.isNotBlank()) {
                            Text(
                                networkReport,
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }

                        Text(
                            tr("Если загрузчики не скачиваются (таймаут), нажми «Проверить сеть»: там видно, какие сайты недоступны. Тогда включи VPN для всей системы или укажи свой прокси. Слово direct отключает прокси."),
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                        }
                        }
                        }
                    }
                }



                if (animPage == "Экземпляры") {
                    // Быстрые фильтры по загрузчику.
                    var loaderFilter by remember { mutableStateOf("") }
                    val loaders = profiles.map { it.loader }.distinct()
                    val activeLoader = if (loaderFilter in loaders) loaderFilter else ""
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (listOf("") + loaders).forEach { loader ->
                            FilterChip(
                                selected = activeLoader == loader,
                                onClick = { loaderFilter = loader },
                                label = { Text(if (loader.isEmpty()) tr("Все") else loader) }
                            )
                        }
                    }
                    val sortedProfiles = InstanceSort.sort(
                        if (instanceQuery.isBlank()) profiles else profiles.filter {
                            it.name.contains(instanceQuery.trim(), ignoreCase = true) ||
                                it.version.contains(instanceQuery.trim(), ignoreCase = true) ||
                                it.loader.contains(instanceQuery.trim(), ignoreCase = true)
                        },
                        instanceSort
                    ).filter { activeLoader.isEmpty() || it.loader == activeLoader }
                    // Последняя запущенная сборка всегда первая и шире остальных.
                    val recent = sortedProfiles.filter { it.lastPlayed > 0 }.maxByOrNull { it.lastPlayed }
                    val shownProfiles = listOfNotNull(recent) + sortedProfiles.filter { it.name != recent?.name }
                    if (shownProfiles.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    if (profiles.isEmpty()) tr("Пока нет экземпляров") else tr("Ничего не найдено"),
                                    color = TextMain,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    if (profiles.isEmpty()) tr("Создай первый экземпляр, чтобы начать играть.") else tr("Попробуй изменить запрос."),
                                    color = TextMuted
                                )
                                if (profiles.isEmpty()) {
                                    Spacer(Modifier.height(16.dp))
                                    Button(modifier = Modifier.bouncy(1.04f, 0.94f), onClick = {
                                        newName = "Minecraft $newVersion"
                                        createError = null
                                        showCreateDialog = true
                                    }) {
                                        Icon(Icons.Default.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(tr("Создать экземпляр"))
                                    }
                                }
                            }
                        }
                    }
                    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = 132.dp * cardScale),
                        modifier = (if (shownProfiles.isEmpty()) Modifier.fillMaxWidth() else Modifier.weight(1f).fillMaxWidth()).smoothWheel(gridState),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 8.dp)
                    ) {
                        gridItems(
                            shownProfiles,
                            key = { it.name },
                            span = { GridItemSpan(if (it.name == recent?.name) 2 else 1) }
                        ) { profile ->
                            val selected = profile.name == selectedName
                            val cardHover = remember { MutableInteractionSource() }
                            val hovered by cardHover.collectIsHoveredAsState()
                            val cardScaleAnim by animateFloatAsState(if (hovered) 1.03f else 1f, tween(130), label = "cardScale")
                            val cardBg by animateColorAsState(if (selected) AccentSoft else SurfaceA.copy(alpha = PANEL_ALPHA), tween(180), label = "cardBg")
                            val cardBorder by animateColorAsState(if (selected) Accent else Color.White.copy(alpha = 0.07f), tween(180), label = "cardBorder")
                            val menuDensity = androidx.compose.ui.platform.LocalDensity.current
                            var cardBoxSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
                            Box(Modifier.animateItem().onSizeChanged { cardBoxSize = it }) {
                            Surface(
                                color = cardBg,
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    cardBorder
                                ),
                                modifier = Modifier.fillMaxWidth().height(140.dp)
                                    .graphicsLayer { scaleX = cardScaleAnim; scaleY = cardScaleAnim }
                                    .hoverable(cardHover)
                                    .pointerInput(profile.name) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                if (event.type == PointerEventType.Press && event.buttons == androidx.compose.ui.input.pointer.PointerButtons(2)) {
                                                    selectedName = profile.name
                                                    contextMenuProfile = profile
                                                }
                                            }
                                        }
                                    }
                                    .pointerInput(profile.name) {
                                        detectTapGestures(
                                            onPress = { selectedName = profile.name },
                                            onDoubleTap = {
                                                selectedName = profile.name
                                                startGame(profile)
                                            }
                                        )
                                    }
                            ) {
                                Column(
                                    Modifier.fillMaxSize().padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    InstanceIconBadge(profile, selected)
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        profile.name,
                                        color = TextMain,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        (if (profile.name == recent?.name) tr("Продолжить") + " · " else "") + "${profile.version} • ${profile.loader}",
                                        color = if (selected) Accent else TextMuted,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (profile.playTimeSec >= 60) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            tr("Играл: {0}", PlayTime.format(profile.playTimeSec)),
                                            color = TextMuted.copy(alpha = 0.8f),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (profile.pinned) {
                                Icon(
                                    Icons.Default.PushPin,
                                    contentDescription = null,
                                    tint = Accent,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp).size(14.dp)
                                )
                            }
                            if (gameRunning && runningInstance == profile.name) {
                                Surface(
                                    color = Accent,
                                    shape = RoundedCornerShape(50),
                                    // Плашка сидит на верхней границе карточки: сверху над иконкой свободно, текст не закрывается.
                                    modifier = Modifier.align(Alignment.TopCenter).offset(y = (-11).dp)
                                ) {
                                    Text(
                                        if (gameProcess != null) tr("Запущен") else tr("Запуск…"),
                                        color = Color(0xFF0B1F1B),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        // Шрифт добавляет лишнее место сверху, поэтому слегка поднимаем текст: он встаёт по центру плашки.
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp).offset(y = (-3).dp)
                                    )
                                }
                            }
                            // Меню открывается справа от карточки и не закрывает её; если справа нет места, окно само сдвинет его.
                            DropdownMenu(
                                expanded = contextMenuProfile?.name == profile.name,
                                onDismissRequest = { contextMenuProfile = null },
                                offset = DpOffset(
                                    with(menuDensity) { cardBoxSize.width.toDp() } + 8.dp,
                                    -with(menuDensity) { cardBoxSize.height.toDp() }
                                )
                            ) {
                                MenuRow(if (profile.pinned) tr("Открепить") else tr("Закрепить"), Icons.Default.PushPin) {
                                    profiles = profiles.map { if (it.name == profile.name) it.copy(pinned = !it.pinned) else it }
                                    ProfileStore.save(profiles)
                                    contextMenuProfile = null
                                }
                                MenuRow(tr("Открыть папку"), Icons.Default.Folder) {
                                    try {
                                        val folder = LauncherPaths.instanceDir(profile.name)
                                        folder.mkdirs()
                                        if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(folder)
                                    } catch (_: Exception) {
                                    }
                                    contextMenuProfile = null
                                }
                                MenuRow(tr("Моды"), Icons.Default.Extension) {
                                    modTargetInstance = profile.name
                                    installedModsStatus = ""
                                    currentPage = "Установленные моды"
                                    contextMenuProfile = null
                                }
                                MenuRow(tr("Журнал"), Icons.Default.Info) {
                                    logInstance = profile.name
                                    logSourceLabel = ""
                                    currentPage = "Журнал игры"
                                    contextMenuProfile = null
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 3.dp))
                                MenuRow(tr("Скриншоты"), Icons.Default.Image) { screenshotsTarget = profile; contextMenuProfile = null }
                                MenuRow(tr("Переименовать"), Icons.Default.Edit, enabled = !installing && !packImportBusy && !(gameRunning && runningInstance == profile.name)) {
                                    renameText = profile.name
                                    renameError = null
                                    renameTarget = profile
                                    contextMenuProfile = null
                                }
                                MenuRow(tr("Настройки"), Icons.Default.Settings) {
                                    settingsTarget = profile
                                    settingsMemoryText = if (profile.memoryMb > 0) profile.memoryMb.toString() else ""
                                    settingsJvmArgsText = profile.jvmArgs
                                    settingsError = null
                                    contextMenuProfile = null
                                }
                                MenuRow(tr("Значок…"), Icons.Default.Palette) { iconTarget = profile; contextMenuProfile = null }
                                MenuRow(tr("Миры и копии"), Icons.Default.Backup) { worldsTarget = profile; contextMenuProfile = null }
                                MenuRow(tr("Экспорт в .mrpack"), Icons.Default.Upload) { exportTarget = profile; contextMenuProfile = null }
                                MenuRow(tr("Дублировать"), Icons.Default.ContentCopy, enabled = !packImportBusy && !installing) {
                                    duplicateInstance(profile); contextMenuProfile = null
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 3.dp))
                                MenuRow(tr("Удалить"), Icons.Default.Delete, enabled = !installing && !packImportBusy && !(gameRunning && runningInstance == profile.name), danger = true) { deleteTarget = profile; contextMenuProfile = null }
                            }
                            }
                        }
                        // Последняя карточка сетки: быстрый способ создать экземпляр.
                        if (shownProfiles.isNotEmpty()) {
                            item(key = "add-card") {
                                Surface(
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.18f)),
                                    modifier = Modifier.fillMaxWidth().height(140.dp).bouncy(1.03f, 0.97f).clip(RoundedCornerShape(12.dp)).clickable {
                                        newName = "Minecraft $newVersion"
                                        createError = null
                                        showCreateDialog = true
                                    }
                                ) {
                                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                        Surface(
                                            color = Color.Transparent,
                                            shape = RoundedCornerShape(14.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.18f)),
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.Add, contentDescription = null, tint = TextMuted)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(tr("Создать"), color = TextMuted, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    // Сообщение об успешной установке: отдельная плашка над панелью, не сдвигает остальной интерфейс.
                    val toastText = installStatus.takeIf { !installing && it.isNotBlank() && !I18n.isProblem(it) }
                    var toastShown by remember { mutableStateOf("") }
                    LaunchedEffect(toastText) { if (toastText != null) toastShown = toastText }
                    val toastAlpha by animateFloatAsState(if (toastText != null) 1f else 0f, tween(250), label = "toast")
                    Box(Modifier.fillMaxWidth()) {
                    Surface(color = SurfaceA.copy(alpha = PANEL_ALPHA), border = androidx.compose.foundation.BorderStroke(1.dp, TextMain.copy(alpha = 0.10f)), shape = RoundedCornerShape(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    Modifier.weight(1f).widthIn(min = 0.dp).padding(vertical = 4.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                // Значок выбранного экземпляра слева, текст выровнен по левому краю.
                                selectedProfile?.let { InstanceIconBadge(it, selected = false, size = 56.dp, iconSize = 30.dp) }
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                                    Text(
                                        selectedProfile?.name ?: tr("Нет профиля"),
                                        color = TextMain,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        selectedProfile?.let {
                                            val played = if (it.playTimeSec >= 60) " · " + tr("Играл: {0}", PlayTime.format(it.playTimeSec)) else ""
                                            "${it.version} • ${it.loader}$played"
                                        } ?: "",
                                        color = Accent,
                                        fontSize = 13.sp,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    // Раньше статусы запуска и результат установки нигде не показывались,
                                    // и ошибки (нет Java, нет файлов, сбой установки) оставались невидимыми.
                                    val messages = listOfNotNull(
                                        installStatus.takeIf { !installing && it.isNotBlank() && I18n.isProblem(it) },
                                        gameStatus.takeIf { !I18n.isKey(it, "Игра не запущена") && it.isNotBlank() }
                                    )
                                    messages.forEach { message ->
                                        val isProblem = I18n.isProblem(message)
                                        Text(
                                            message,
                                            color = if (isProblem) MaterialTheme.colorScheme.error else TextMuted,
                                            fontSize = 11.sp,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (I18n.startsWithKey(gameStatus, "Ошибка: Minecraft завершился")) {
                                        TextButton(onClick = {
                                            logSourceLabel = ""
                                            currentPage = "Журнал игры"
                                        }) { Text(tr("Открыть журнал")) }
                                    }
                                }
                                }
    
                                val onInstallClick: () -> Unit = {
                                        if (installing) {
                                            installStatus = tr("Отмена загрузки...")
                                            MinecraftInstaller.requestCancel()
                                            installJob?.cancel(CancellationException(tr("Установка отменена пользователем")))
                                        } else {
                                        val profile = selectedProfile
    
                                        if (profile != null) {
                                            installing = true
                                            installStatus = tr("Подготовка к установке...")
                                            installFileName = ""
                                            installProgress = 0f
                                            installBytesRead = 0L
                                            installBytesTotal = -1L
                                            installCompletedFiles = 0
                                            installTotalFiles = 0
                                            status = tr("Устанавливаем Minecraft {0}", profile.version)
    
                                            installJob = scope.launch {
                                                try {
                                                    MinecraftInstaller.install(
                                                        profile.version,
                                                        onStatus = { message -> installStatus = message },
                                                        onProgress = { fileName, bytesRead, totalBytes, completed, total, overallProgress ->
                                                            installFileName = fileName
                                                            installBytesRead = bytesRead
                                                            installBytesTotal = totalBytes
                                                            // Concurrent callbacks may arrive out of order; never let the UI counter/progress move backwards.
                                                            installCompletedFiles = maxOf(installCompletedFiles, completed)
                                                            installTotalFiles = total
                                                            installProgress = maxOf(installProgress, overallProgress.coerceIn(0f, 1f))
                                                        }
                                                    )
    
                                                    if (MinecraftLauncher.supportedLoaders.none { it.equals(profile.loader, ignoreCase = true) }) {
                                                        error(tr("Загрузчик {0} не поддерживается. Базовые файлы Minecraft скачаны.", profile.loader))
                                                    }
                                                    LoaderInstaller.install(
                                                        profile.loader,
                                                        profile.version,
                                                        javaPath.trim(),
                                                        // Пока идёт установка загрузчика, не показываем устаревшее «Скачивается: <файл>».
                                                        onStatus = { message -> installFileName = ""; installStatus = message }
                                                    )
    
                                                    installStatus = if (profile.loader.equals("Vanilla", ignoreCase = true)) {
                                                        tr("Файлы Minecraft {0} установлены!", profile.version)
                                                    } else {
                                                        tr("Minecraft {0} + {1} установлены!", profile.version, profile.loader)
                                                    }
                                                    status = tr("Установка завершена")
                                                    gameStatus = tr("Версия {0} готова к запуску", profile.version)
                                                } catch (e: CancellationException) {
                                                    installStatus = tr("Установка отменена")
                                                    status = tr("Установка отменена")
                                                    throw e
                                                } catch (e: Exception) {
                                                    installStatus =
                                                        tr("Ошибка установки: {0}", e.message ?: tr("неизвестная ошибка"))
                                                    status = tr("Ошибка установки")
                                                } finally {
                                                    installing = false
                                                    installJob = null
                                                }
                                            }
                                        }
                                        }
                                    }
                                // Правая часть панели (аккаунт, установка, «Играть») не сжимается вместе с окном: уступает место название экземпляра слева.
                                Column(Modifier.widthIn(min = 340.dp, max = 480.dp)) {
                                Spacer(Modifier.height(6.dp))
    
                                if (animPage == "Экземпляры") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Лицо скина: клик открывает окно скина для выбранного аккаунта.
                                        Box(Modifier.size(42.dp).bouncy(1.1f, 0.92f)) {
                                            Surface(
                                                color = SurfaceB,
                                                shape = RoundedCornerShape(12.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.13f)),
                                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable { skinDialogOpen = true }
                                            ) {
                                                SkinFace(offlineUsername.trim(), skinRevision, Modifier.fillMaxSize().padding(3.dp))
                                            }
                                            Box(
                                                Modifier.align(Alignment.BottomEnd).size(16.dp).background(Accent, RoundedCornerShape(50)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null, tint = Color(0xFF10201C), modifier = Modifier.size(10.dp))
                                            }
                                        }
                                        Box {
                                            OutlinedButton(
                                                onClick = { accountMenuExpanded = true },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.widthIn(min = 110.dp, max = 160.dp).bouncy(1.03f, 0.96f)
                                            ) {
                                                Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(offlineUsername.ifBlank { tr("Игрок") }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Icon(Icons.Default.ArrowDropDown, contentDescription = tr("Выбрать аккаунт"))
                                            }
                                            DropdownMenu(
                                                expanded = accountMenuExpanded,
                                                onDismissRequest = { accountMenuExpanded = false }
                                            ) {
                                                offlineAccounts.forEach { account ->
                                                    DropdownMenuItem(
                                                        text = { Text(account) },
                                                        leadingIcon = { Icon(Icons.Default.AccountCircle, contentDescription = null) },
                                                        trailingIcon = if (account == offlineUsername) ({ Icon(Icons.Default.Check, contentDescription = null, tint = Accent) }) else null,
                                                        onClick = {
                                                            offlineUsername = account
                                                            OfflineAccountPreferences.saveUsername(account)
                                                            offlineAccounts = OfflineAccountPreferences.loadAccounts()
                                                            accountMenuExpanded = false
                                                            accountStatus = tr("Аккаунт {0} выбран", account)
                                                        }
                                                    )
                                                }
                                                HorizontalDivider()
                                                DropdownMenuItem(
                                                    text = { Text(tr("Добавить аккаунт…")) },
                                                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                                                    onClick = {
                                                        accountMenuExpanded = false
                                                        newOfflineUsername = ""
                                                        showAddOfflineAccountDialog = true
                                                    }
                                                )
                                            }
                                        }
                                        // Журнал игры: круглая кнопка слева от кнопки установки, того же размера и цвета, что «Играть».
                                        Box(
                                            Modifier
                                                .size(48.dp)
                                                .bouncy(1.08f, 0.9f)
                                                .background(Accent, RoundedCornerShape(24.dp))
                                                .clip(RoundedCornerShape(24.dp))
                                                .clickable {
                                                    selectedProfile?.let { logInstance = it.name }
                                                    currentPage = "Журнал игры"
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Info,
                                                contentDescription = tr("Журнал игры"),
                                                tint = if (Accent.luminance() > 0.45f) Color(0xFF10201C) else Color.White
                                            )
                                        }
                                        // Круглая кнопка установки и проверки файлов (по высоте как «Играть», стоит перед ней). Во время загрузки вокруг неё заполняется кольцо,
                                        // а сама кнопка превращается в «Отменить».
                                        val ringProgress by animateFloatAsState(installProgress, tween(250), label = "installRing")
                                        Box(Modifier.size(48.dp).bouncy(1.08f, 0.9f), contentAlignment = Alignment.Center) {
                                            if (installing) {
                                                WavyRing(if (installProgress > 0f) ringProgress else 0f, Accent, SurfaceB, Modifier.fillMaxSize())
                                            }
                                            Surface(
                                                color = SurfaceB,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.size(if (installing) 36.dp else 52.dp).bouncy(1.08f, 0.9f).clip(RoundedCornerShape(50)).clickable(
                                                    enabled = if (installing) true else (!gameRunning && selectedProfile != null),
                                                    onClick = onInstallClick
                                                )
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        if (installing) Icons.Default.Close else Icons.Default.Download,
                                                        contentDescription = if (installing) tr("Отменить загрузку") else tr("Установить / проверить файлы"),
                                                        tint = TextMain,
                                                        modifier = Modifier.size(26.dp)
                                                    )
                                                }
                                            }
                                        }
                                        val runningProcess = gameProcess
                                        if (runningProcess != null) {
                                            Button(
                                                onClick = {
                                                    gameStopRequested = true
                                                    gameStatus = tr("Закрываем Minecraft…")
                                                    runningProcess.destroy()
                                                    // Если игра не закрылась за 5 секунд, завершаем принудительно.
                                                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                                        if (!runningProcess.waitFor(5, java.util.concurrent.TimeUnit.SECONDS)) {
                                                            runningProcess.destroyForcibly()
                                                        }
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                                contentPadding = PaddingValues(horizontal = 12.dp),
                                                modifier = Modifier.weight(1f).height(48.dp).bouncy(1.03f, 0.95f)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text(tr("Закрыть"), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                        Button(
                                        enabled = !installing && !gameRunning && selectedProfile != null,
                                        onClick = {
                                            startGame(selectedProfile)
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp).bouncy(1.03f, 0.95f)
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = null
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (gameRunning) tr("Запуск…") else tr("Играть"), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                        }
                                        }
                                    }
    
                                }
    
                                Spacer(Modifier.height(4.dp))
                                }
                            }
    
                            if (showAddOfflineAccountDialog) {
                                val dialogAnim = rememberDialogAnim()
                                AlertDialog(
                                    modifier = Modifier.dialogPop(dialogAnim),
                                    onDismissRequest = { dialogAnim.close { showAddOfflineAccountDialog = false } },
                                    title = { Text(tr("Добавить офлайн-аккаунт")) },
                                    text = {
                                        Column {
                                            Text(tr("Укажи игровой ник (3–16 символов: латиница, цифры и _)."), color = TextMuted)
                                            Spacer(Modifier.height(10.dp))
                                            OutlinedTextField(
                                                value = newOfflineUsername,
                                                onValueChange = { newOfflineUsername = it; accountStatus = "" },
                                                label = { Text(tr("Ник игрока")) },
                                                singleLine = true,
                                                isError = newOfflineUsername.isNotBlank() && OfflineAccountPreferences.validateUsername(newOfflineUsername) != null
                                            )
                                            if (accountStatus.isNotBlank()) {
                                                Spacer(Modifier.height(6.dp))
                                                Text(accountStatus, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                            }
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            val name = newOfflineUsername.trim()
                                            val problem = OfflineAccountPreferences.validateUsername(name)
                                            when {
                                                problem != null -> accountStatus = problem
                                                offlineAccounts.any { it.equals(name, ignoreCase = true) } -> accountStatus = tr("Такой аккаунт уже добавлен")
                                                else -> {
                                                    OfflineAccountPreferences.saveUsername(name)
                                                    offlineUsername = name
                                                    offlineAccounts = OfflineAccountPreferences.loadAccounts()
                                                    accountStatus = tr("Аккаунт {0} добавлен", name)
                                                    dialogAnim.close { showAddOfflineAccountDialog = false }
                                                }
                                            }
                                        }) { Text(tr("Добавить")) }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { dialogAnim.close { showAddOfflineAccountDialog = false } }) { Text(tr("Отмена")) }
                                    }
                                )
                            }
    
                            if (skinDialogOpen) {
                                SkinDialog(
                                    nick = offlineUsername.trim(),
                                    instances = profiles,
                                    onChanged = { skinRevision++ },
                                    onDismiss = { skinDialogOpen = false }
                                )
                            }
                            renameTarget?.let { target ->
                                val renameProblem = renameError
                                val dialogAnim = rememberDialogAnim()
                                AlertDialog(
                                    modifier = Modifier.dialogPop(dialogAnim),
                                    onDismissRequest = { if (!renameBusy) dialogAnim.close { renameTarget = null } },
                                    title = { Text(tr("Переименовать экземпляр")) },
                                    text = {
                                        Column {
                                            OutlinedTextField(
                                                value = renameText,
                                                onValueChange = { renameText = it; renameError = null },
                                                singleLine = true,
                                                enabled = !renameBusy,
                                                label = { Text(tr("Название")) },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            if (renameProblem != null) {
                                                Text(renameProblem, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                                            }
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(enabled = !renameBusy && renameText.isNotBlank(), onClick = { renameInstance(target) }) { Text(tr("Переименовать")) }
                                    },
                                    dismissButton = {
                                        TextButton(enabled = !renameBusy, onClick = { dialogAnim.close { renameTarget = null } }) { Text(tr("Отмена")) }
                                    }
                                )
                            }
                            iconTarget?.let { target ->
                                IconPickerDialog(
                                    profile = target,
                                    onDismiss = { iconTarget = null },
                                    onSave = { updated ->
                                        profiles = profiles.map { if (it.name == updated.name) updated else it }
                                        ProfileStore.save(profiles)
                                        iconTarget = null
                                    }
                                )
                            }
                            screenshotsTarget?.let { target ->
                                ScreenshotsDialog(target, onDismiss = { screenshotsTarget = null })
                            }
                            worldsTarget?.let { target ->
                                WorldsDialog(target, running = gameRunning && runningInstance == target.name, onDismiss = { worldsTarget = null })
                            }
                            exportTarget?.let { target ->
                                ExportPackDialog(target, onDismiss = { exportTarget = null })
                            }
    
                            if (settingsTarget != null) {
                                val dialogAnim = rememberDialogAnim()
                                AlertDialog(
                                    modifier = Modifier.dialogPop(dialogAnim),
                                    onDismissRequest = { dialogAnim.close { settingsTarget = null } },
                                    title = { Text(tr("Настройки экземпляра")) },
                                    text = {
                                        // Прокрутка нужна: с блоком «На диске» окно может не поместиться при крупном масштабе.
                                        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(
                                                "${settingsTarget?.name ?: ""} • ${settingsTarget?.version ?: ""} • ${settingsTarget?.loader ?: ""}",
                                                color = TextMuted,
                                                fontSize = 12.sp
                                            )
                                            OutlinedTextField(
                                                value = settingsMemoryText,
                                                onValueChange = { settingsMemoryText = it; settingsError = null },
                                                label = { Text(tr("Память, МБ (пусто — как в общих настройках)")) },
                                                placeholder = { Text(tr("Например 4096")) },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Text(
                                                tr("Сейчас игра получит {0} МБ.", GameMemory.effectiveMb(GameMemory.parse(settingsMemoryText), settingsTarget?.loader ?: "Vanilla")),
                                                color = TextMuted,
                                                fontSize = 11.sp
                                            )
                                            OutlinedTextField(
                                                value = settingsJvmArgsText,
                                                onValueChange = { settingsJvmArgsText = it; settingsError = null },
                                                label = { Text(tr("Дополнительные JVM-аргументы")) },
                                                placeholder = { Text("-XX:+UseG1GC") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Text(
                                                tr("Они добавляются к общим аргументам из настроек лаунчера. Собственный -Xmx переопределяет поле памяти."),
                                                color = TextMuted,
                                                fontSize = 11.sp
                                            )
                                            settingsError?.let {
                                                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                            }
                                            val storageTarget = settingsTarget
                                            if (storageTarget != null) {
                                                Spacer(Modifier.height(4.dp))
                                                InstanceStorageSection(storageTarget, gameRunning && runningInstance == storageTarget.name, TextMuted, TextMain)
                                            }
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            val target = settingsTarget
                                            if (target != null) {
                                                val problem = GameMemory.validate(settingsMemoryText) ?: JvmArgs.validate(settingsJvmArgsText)
                                                if (problem != null) {
                                                    settingsError = problem
                                                } else {
                                                    profiles = profiles.map {
                                                        if (it.name == target.name) {
                                                            it.copy(
                                                                memoryMb = GameMemory.parse(settingsMemoryText),
                                                                jvmArgs = settingsJvmArgsText.trim()
                                                            )
                                                        } else it
                                                    }
                                                    ProfileStore.save(profiles)
                                                    dialogAnim.close { settingsTarget = null }
                                                }
                                            }
                                        }) { Text(tr("Сохранить")) }
                                    },
                                    dismissButton = { TextButton(onClick = { dialogAnim.close { settingsTarget = null } }) { Text(tr("Отмена")) } }
                                )
                            }
    
                            if (deleteTarget != null) {
                                val dialogAnim = rememberDialogAnim()
                                AlertDialog(
                                    modifier = Modifier.dialogPop(dialogAnim),
                                    onDismissRequest = { dialogAnim.close { deleteTarget = null } },
                                    title = { Text(tr("Удалить экземпляр?")) },
                                    text = { Text(tr("{0} — {1}", deleteTarget?.name ?: "", tr("Экземпляр будет удалён из списка, а его файлы переедут в папку deleted-instances."))) },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            val target = deleteTarget
                                            if (target != null) {
                                                profiles = profiles.filterNot { it.name == target.name }
                                                ProfileStore.save(profiles)
                                                val busy = gameRunning && runningInstance == target.name
                                                if (busy || !InstanceTrash.moveAway(target.name, profiles)) {
                                                    packImportStatus = tr("Ошибка: файлы сборки заняты и остались в папке instances.")
                                                }
                                                if (selectedName == target.name) selectedName = profiles.firstOrNull()?.name.orEmpty()
                                                if (modTargetInstance == target.name) modTargetInstance = profiles.firstOrNull()?.name.orEmpty()
                                                if (logInstance == target.name) logInstance = profiles.firstOrNull()?.name.orEmpty()
                                            }
                                            dialogAnim.close { deleteTarget = null }
                                        }) { Text(tr("Удалить")) }
                                    },
                                    dismissButton = { TextButton(onClick = { dialogAnim.close { deleteTarget = null } }) { Text(tr("Отмена")) } }
                                )
                            }
    
                            if (showModpacks) {
                                ModpackBrowser(onDismiss = { showModpacks = false }) { version ->
                                    showModpacks = false
                                    currentPage = "Экземпляры"
        if (packImportBusy || installing) {
            packImportStatus = tr("Ошибка: дождись конца текущей операции и выбери сборку снова.")
            return@ModpackBrowser
        }
                                    packImportStatus = tr("Скачиваем сборку…")
                                    importFrom(temporary = true) { downloadPack(version) }
                                }
                            }
                            if (showCreateDialog) {
                                val dialogAnim = rememberDialogAnim()
                                AlertDialog(
                                    modifier = Modifier.dialogPop(dialogAnim),
                                    onDismissRequest = {
                                        dialogAnim.close { showCreateDialog = false }
                                    },
                                    title = {
                                        Text(tr("Создать экземпляр"))
                                    },
                                    text = {
                                        val visibleVersions = versions.filter { version ->
                                            version.type == "release" ||
                                                (showSnapshots && version.type == "snapshot") ||
                                                (showAlphaBeta && version.type in setOf("old_alpha", "old_beta"))
                                        }
                                        // Окно длинное: на небольшом экране содержимое прокручивается, а кнопки остаются на месте.
                                        Column(
                                            modifier = Modifier.verticalScroll(rememberScrollState()),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            ExposedDropdownMenuBox(
                                                expanded = versionMenuExpanded,
                                                onExpandedChange = { versionMenuExpanded = it }
                                            ) {
                                                OutlinedTextField(
                                                    value = newVersion,
                                                    onValueChange = {},
                                                    readOnly = true,
                                                    label = { Text(tr("Версия Minecraft")) },
                                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = versionMenuExpanded) },
                                                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                                                    singleLine = true
                                                )
                                                ExposedDropdownMenu(
                                                    expanded = versionMenuExpanded,
                                                    onDismissRequest = { versionMenuExpanded = false }
                                                ) {
                                                    visibleVersions.forEach { version ->
                                                        DropdownMenuItem(
                                                            text = {
                                                                Column {
                                                                    Text(version.id)
                                                                    Text(
                                                                        when (version.type) {
                                                                            "snapshot" -> tr("Снапшот")
                                                                            "old_alpha" -> tr("Альфа")
                                                                            "old_beta" -> tr("Бета")
                                                                            else -> tr("Релиз")
                                                                        },
                                                                        fontSize = 11.sp,
                                                                        color = TextMuted
                                                                    )
                                                                }
                                                            },
                                                            onClick = {
                                                                newVersion = version.id
                                                                newName = "Minecraft ${version.id}"
                                                                versionMenuExpanded = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                            Text(tr("Загрузчик модов"), color = TextMain, fontWeight = FontWeight.SemiBold)
                                            val loaderOptions = listOf(
                                                Triple("Vanilla", "minecraft.net", Color(0xFF8C98A8)),
                                                Triple("Fabric", "fabricmc.net", Color(0xFFE8B84A)),
                                                Triple("Forge", "files.minecraftforge.net", Color(0xFF8B70E8)),
                                                Triple("Quilt", "quiltmc.org", Color(0xFFE58BB8)),
                                                Triple("NeoForge", "neoforged.net", Color(0xFF72B7E5))
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                loaderOptions.chunked(2).forEach { rowOptions ->
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        rowOptions.forEach { option ->
                                                            val selected = newLoader == option.first
                                                            Surface(
                                                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable {
                                                                    newLoader = option.first
                                                                    if (option.first != "Vanilla") installOptiFine = false
                                                                },
                                                                shape = RoundedCornerShape(12.dp),
                                                                color = if (selected) Accent.copy(alpha = 0.18f) else SurfaceB,
                                                                border = androidx.compose.foundation.BorderStroke(
                                                                    if (selected) 1.5.dp else 1.dp,
                                                                    if (selected) Accent else SurfaceB
                                                                )
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                                ) {
                                                                    LoaderLogo(option.second, option.first, option.third, 30.dp)
                                                                    Text(option.first, color = TextMain, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                                                                }
                                                            }
                                                        }
                                                        if (rowOptions.size == 1) Spacer(Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = SurfaceB,
                                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                                    installOptiFine = !installOptiFine
                                                    if (installOptiFine) newLoader = "Vanilla"
                                                }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    LoaderLogo("optifine.net", "OptiFine", Color(0xFF4D8C58), 34.dp)
                                                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                                        Text("OptiFine", color = TextMain, fontWeight = FontWeight.Medium)
                                                        Text(tr("оптимизация графики и шейдеры"), color = TextMuted, fontSize = 11.sp)
                                                    }
                                                    Checkbox(checked = installOptiFine, onCheckedChange = {
                                                        installOptiFine = it
                                                        if (it) newLoader = "Vanilla"
                                                    })
                                                }
                                            }
                                            Text(
                                                tr("Выбор загрузчика будет установлен после создания экземпляра. OptiFine поддерживается только для совместимых версий Minecraft."),
                                                color = TextMuted,
                                                fontSize = 11.sp
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Checkbox(checked = showSnapshots, onCheckedChange = { showSnapshots = it })
                                                Text(tr("Показывать снапшоты"), color = TextMain, fontSize = 13.sp)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Checkbox(checked = showAlphaBeta, onCheckedChange = { showAlphaBeta = it })
                                                Text(tr("Показывать альфа- и бета-версии"), color = TextMain, fontSize = 13.sp)
                                            }
                                            OutlinedTextField(
                                                value = newName,
                                                onValueChange = { newName = it; createError = null },
                                                label = { Text(tr("Название экземпляра")) },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Text(
                                                tr("Название автоматически подставляется по выбранной версии, его можно изменить."),
                                                color = TextMuted,
                                                fontSize = 11.sp
                                            )
                                            createError?.let {
                                                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                            }
                                            HorizontalDivider()
                                            Text(
                                                tr("Уже есть готовая сборка с Modrinth? Импортируй её файлом .mrpack."),
                                                color = TextMuted,
                                                fontSize = 11.sp
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    dialogAnim.close { showCreateDialog = false }
                                                    importPack()
                                                },
                                                enabled = !packImportBusy && !installing,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Default.Download, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text(tr("Импорт сборки .mrpack…"))
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    dialogAnim.close { showCreateDialog = false }
                                                    showModpacks = true
                                                },
                                                enabled = !packImportBusy && !installing,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(tr("Сборки с Modrinth"))
                                            }
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(
                                            onClick = {
                                                val version = newVersion.trim()
                                                val name = newName.trim().ifBlank { "Minecraft $version" }
    
                                                if (version.isEmpty()) {
                                                    createError = tr("Выбери версию Minecraft")
                                                } else if (profiles.any {
                                                        it.name.equals(name, ignoreCase = true) ||
                                                            LauncherPaths.instanceDirName(it.name).equals(LauncherPaths.instanceDirName(name), ignoreCase = true)
                                                    }) {
                                                    createError = tr("Экземпляр с таким названием уже существует")
                                                } else {
                                                    val savedLoader = if (installOptiFine) "OptiFine" else newLoader
                                                    val created = Instance(name, version, savedLoader)
                                                    profiles = profiles + created
                                                    selectedName = created.name
                                                    if (modTargetInstance.isBlank()) modTargetInstance = created.name
                                                    if (logInstance.isBlank()) logInstance = created.name
                                                    ProfileStore.save(profiles)
                                                    status = tr("Профиль сохранён")
                                                    newName = ""
                                                    newLoader = "Vanilla"
                                                    installOptiFine = false
                                                    createError = null
                                                    dialogAnim.close { showCreateDialog = false }
                                                }
                                            }
                                        ) {
                                            Text(tr("Создать"))
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(
                                            onClick = {
                                                dialogAnim.close { showCreateDialog = false }
                                            }
                                        ) {
                                            Text(tr("Отмена"))
                                        }
                                    }
                                )
                            }
                        }
                    if (toastAlpha > 0.01f) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (-54 + (1f - toastAlpha) * 16).dp)
                                .graphicsLayer { alpha = toastAlpha },
                            color = SurfaceB,
                            shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Accent.copy(alpha = 0.5f)),
                            shadowElevation = 6.dp
                        ) {
                            Row(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(toastShown, fontSize = 13.sp, color = TextMain)
                            }
                        }
                    }
                    }
                }
            }
            }
        }
        // Снег рисуется поверх содержимого, но под кнопками окна.
        SnowOverlay(snow, if (AppBg.luminance() < 0.5f) Color.White else Accent)
        // Кнопки окна лежат поверх содержимого, поэтому контент начинается прямо от верхнего края.
        // Шапка не масштабируется вместе с интерфейсом: кнопки окна всегда одного размера.
        CompositionLocalProvider(LocalDensity provides baseDensity) {
            AppTitleBar(TextMain, Accent)
        }
        }
        }
    }
}

private fun applyWindowsTitleBarTheme() {
    if (!System.getProperty("os.name", "").startsWith("Windows", ignoreCase = true)) return
    try {
        // Find the native Compose/AWT window after it has been created.
        val target = java.awt.Window.getWindows().firstOrNull {
            it.isDisplayable && it.isShowing && it.name != null
        } ?: java.awt.Window.getWindows().firstOrNull { it.isDisplayable && it.isShowing }
            ?: return
        val hwnd = com.sun.jna.Pointer(com.sun.jna.Native.getComponentID(target))
        val api = com.sun.jna.Native.load("dwmapi", DwmWindowApi::class.java)
        val enabled = com.sun.jna.ptr.IntByReference(1)
        // 20 is DWMWA_USE_IMMERSIVE_DARK_MODE on current Windows 10/11;
        // 19 is the attribute index used by older Windows 10 builds.
        val currentResult = api.DwmSetWindowAttribute(hwnd, 20, enabled, 4)
        if (currentResult != 0) api.DwmSetWindowAttribute(hwnd, 19, enabled, 4)
    } catch (_: Throwable) {
        // Unsupported Windows versions simply keep their default system title bar.
    }
}

// JNA создаёт прокси только для доступного интерфейса, поэтому он не private.
internal interface DwmWindowApi : com.sun.jna.Library {
    fun DwmSetWindowAttribute(
        hwnd: com.sun.jna.Pointer,
        attribute: Int,
        value: com.sun.jna.ptr.IntByReference,
        valueSize: Int
    ): Int
}

/** Язык интерфейса как состояние Compose: tr() читает его при отрисовке, поэтому экран обновляется сразу после смены. */
internal class ComposeLanguageStore(initial: String) : LanguageStore {
    private var state by mutableStateOf(initial)

    override var language: String
        get() = state
        set(value) {
            state = value
        }
}

/** По умолчанию своя шапка. Системную рамку Windows можно вернуть переменной MC_FRAME=system. */
val CUSTOM_FRAME: Boolean = System.getenv("MC_FRAME") != "system"

fun main() {
    // Рендер по умолчанию выбирает сама библиотека. Для проверки можно задать MC_RENDER=OPENGL или SOFTWARE_FAST.
    if (System.getProperty("skiko.renderApi") == null) {
        System.getenv("MC_RENDER")?.takeIf { it.isNotBlank() }?.let { System.setProperty("skiko.renderApi", it) }
    }
    // Плавное растягивание окна на Windows (Direct3D): картинка перерисовывается синхронно с размером окна,
    // поэтому нет белых и чёрных полос и дёрганья. Работает начиная с Compose 1.13, нужно задать до показа окна.
    // Если вдруг что-то пойдёт не так, отключить можно переменной MC_LIVE_RESIZE=off, без пересборки.
    if (System.getProperty("skiko.rendering.windows.direct3DSynchronousLiveResize") == null &&
        System.getenv("MC_LIVE_RESIZE")?.lowercase() != "off"
    ) {
        System.setProperty("skiko.rendering.windows.direct3DSynchronousLiveResize", "true")
    }
    appMain()
}

fun appMain() = androidx.compose.ui.window.application {
    // Язык нужно установить до первой отрисовки, чтобы окно сразу открылось на сохранённом языке.
    remember { I18n.store = ComposeLanguageStore(GameSettings.language) }
    // Прокси и системные сетевые настройки нужно применить до первого сетевого запроса.
    remember { Net.init() }
    val windowState = androidx.compose.ui.window.rememberWindowState(
        size = androidx.compose.ui.unit.DpSize(1200.dp, 800.dp)
    )
    androidx.compose.ui.window.Window(
        onCloseRequest = ::exitApplication,
        title = "Material Client",
        state = windowState,
        // Собственная шапка вместо системной (см. TitleBar.kt); углы скругляются областью окна Windows.
        undecorated = CUSTOM_FRAME && !JbrTitle.supported
    ) {
        SideEffect {
            try {
                Thread.currentThread().contextClassLoader.getResourceAsStream("icon.png")?.use {
                    window.iconImage = javax.imageio.ImageIO.read(it)
                }
            } catch (_: Exception) {
                // Иконка окна необязательна.
            }
            window.minimumSize = java.awt.Dimension(1000, 650)
            // Пока окно растягивается, незаполненная область должна быть тёмной, а не белой.
            try {
                val dark = java.awt.Color(0x10, 0x13, 0x18)
                window.background = dark
                window.contentPane.background = dark
                window.rootPane.background = dark
            } catch (_: Exception) { }
            // Без системной рамки развёрнутое окно не должно перекрывать панель задач.
            if (CUSTOM_FRAME && !JbrTitle.supported) try {
                window.maximizedBounds = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
            } catch (_: Exception) { }
        }
        LaunchedEffect(Unit) {
            // Let Compose/AWT create the native window before calling the Windows API.
            kotlinx.coroutines.delay(350)
            applyWindowsTitleBarTheme()
        }
        CompositionLocalProvider(LocalAppWindow provides (if (CUSTOM_FRAME) AppWindowControls(this, windowState, ::exitApplication) else null)) {
            val maximized = windowState.placement == androidx.compose.ui.window.WindowPlacement.Maximized
            // Углы скруглены, пока окно не развёрнуто на весь экран.
            val windowShape = RoundedCornerShape(if (maximized || JbrTitle.supported) 0.dp else 8.dp)
            LaunchedEffect(Unit) {
                if (!CUSTOM_FRAME) return@LaunchedEffect
                if (JbrTitle.supported) {
                    JbrTitle.install(window)
                    return@LaunchedEffect
                }
                kotlinx.coroutines.delay(350)
                applyRoundedCorners(window)
            }
            Box(Modifier.fillMaxSize()) {
                MemoryTrim()
                App()
                if (CUSTOM_FRAME && !maximized && !JbrTitle.supported) ResizeHandles(window)
                if (CUSTOM_FRAME && !JbrTitle.supported) WindowOutline(windowShape)
            }
        }
    }
}
