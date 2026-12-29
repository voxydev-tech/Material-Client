package dev.materialclient

import java.io.File
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.BasicFileAttributes

/** Порядок экземпляров в библиотеке. */
internal object InstanceSort {
    const val ADDED = "added"
    const val RECENT = "recent"
    const val NAME = "name"
    const val VERSION = "version"

    val all = listOf(ADDED, RECENT, NAME, VERSION)

    fun normalize(mode: String?): String = if (mode in all) mode!! else ADDED

    private fun versionKey(version: String): List<Int> =
        Regex("\\d+").findAll(version).map { it.value.toIntOrNull() ?: 0 }.toList()

    private fun compareVersions(a: String, b: String): Int {
        val x = versionKey(a)
        val y = versionKey(b)
        for (i in 0 until maxOf(x.size, y.size)) {
            val p = x.getOrElse(i) { 0 }
            val q = y.getOrElse(i) { 0 }
            if (p != q) return p.compareTo(q)
        }
        return 0
    }

    /** Возвращает новый список; одинаковые по ключу экземпляры идут по названию, порядок создания сохраняется при ADDED. */
    fun sort(list: List<Instance>, mode: String): List<Instance> {
        val byName = Comparator<Instance> { a, b -> a.name.compareTo(b.name, ignoreCase = true) }
        val sorted = when (normalize(mode)) {
            RECENT -> list.sortedWith(compareByDescending<Instance> { it.lastPlayed }.then(byName))
            NAME -> list.sortedWith(byName)
            VERSION -> list.sortedWith(Comparator<Instance> { a, b -> compareVersions(b.version, a.version) }.then(byName))
            else -> list
        }
        // Закреплённые идут первыми, внутри групп порядок выбранной сортировки сохраняется.
        return sorted.filter { it.pinned } + sorted.filter { !it.pinned }
    }
}

/** Копирование экземпляра вместе со всеми его файлами (миры, моды, настройки). */
internal object InstanceCopy {
    /** Папки верхнего уровня, которые не копируются: это журналы, а не данные экземпляра. */
    private val skippedFolders = setOf("logs", "crash-reports")

    /** Файлы, которые не копируются: блокировки миров и недокачанное. */
    private fun skippedFile(name: String) = name == "session.lock" || name.endsWith(".part")

    /**
     * Копирует папку [source] в папку нового экземпляра [newName] и возвращает запись о нём.
     * При ошибке недокопированная папка удаляется, чтобы не оставлять половину экземпляра.
     */
    fun copy(source: Instance, newName: String, onProgress: (Int) -> Unit = {}): Instance {
        require(newName.isNotBlank()) { tr("Укажи название экземпляра") }
        val from = LauncherPaths.instanceDir(source.name).toPath()
        val to = LauncherPaths.instanceDir(newName).toPath()
        require(!Files.exists(to) || Files.list(to).use { !it.findAny().isPresent }) { tr("Папка нового экземпляра уже существует.") }
        val created = !Files.exists(to)
        Files.createDirectories(to)
        var count = 0
        try {
            if (Files.isDirectory(from)) {
                Files.walkFileTree(from, object : SimpleFileVisitor<Path>() {
                    override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                        if (dir != from && dir.parent == from && dir.fileName.toString() in skippedFolders) return FileVisitResult.SKIP_SUBTREE
                        Files.createDirectories(to.resolve(from.relativize(dir).toString()))
                        return FileVisitResult.CONTINUE
                    }

                    override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                        // Символические ссылки и служебные файлы пропускаем.
                        if (attrs.isRegularFile && !skippedFile(file.fileName.toString())) {
                            Files.copy(file, to.resolve(from.relativize(file).toString()), StandardCopyOption.COPY_ATTRIBUTES)
                            count++
                            if (count % 25 == 0) onProgress(count)
                        }
                        return FileVisitResult.CONTINUE
                    }

                    override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult = throw exc
                })
            }
            onProgress(count)
        } catch (e: Exception) {
            if (created) to.toFile().deleteRecursively() else to.toFile().listFiles()?.forEach { it.deleteRecursively() }
            throw e
        }
        return source.copy(name = newName, lastPlayed = 0L, playTimeSec = 0L, pinned = false)
    }
}


/** Переименование экземпляра: переносит папку игры и копии миров под новое имя. */
internal object InstanceRename {
    /** Текст ошибки для нового названия или null, если оно подходит. */
    fun validate(newName: String, current: Instance, all: List<Instance>): String? {
        val name = newName.trim()
        if (name.isEmpty()) return tr("Укажи название экземпляра")
        val clash = all.any {
            it.name != current.name &&
                (it.name.equals(name, ignoreCase = true) ||
                    LauncherPaths.instanceDirName(it.name).equals(LauncherPaths.instanceDirName(name), ignoreCase = true))
        }
        return if (clash) tr("Экземпляр с таким названием уже существует") else null
    }

    /**
     * Возвращает запись с новым названием. Если папку не удалось перенести, всё откатывается назад,
     * а ошибка начинается с «Не удалось переименовать».
     */
    fun rename(source: Instance, newName: String): Instance {
        val name = newName.trim()
        if (name == source.name) return source
        val pairs = listOf(
            LauncherPaths.instanceDir(source.name) to LauncherPaths.instanceDir(name),
            WorldBackups.backupsDir(source.name) to WorldBackups.backupsDir(name)
        )
        val done = mutableListOf<Pair<File, File>>()
        try {
            for ((from, to) in pairs) if (move(from, to)) done += from to to
        } catch (e: Exception) {
            for ((from, to) in done.asReversed()) runCatching { move(to, from) }
            throw IOException(tr("Не удалось переименовать: {0}", e.message ?: e.javaClass.simpleName))
        }
        return source.copy(name = name)
    }

    /** Переносит папку; true, если что-то перенесено. Смена только регистра букв идёт через временное имя. */
    private fun move(from: File, to: File): Boolean {
        if (from.name == to.name || !from.exists()) return false
        if (from.name.equals(to.name, ignoreCase = true)) {
            val tmp = File(from.parentFile, from.name + ".rename-tmp")
            Files.move(from.toPath(), tmp.toPath())
            Files.move(tmp.toPath(), to.toPath())
            return true
        }
        if (to.exists()) throw IOException(tr("папка «{0}» уже существует", to.name))
        to.parentFile?.mkdirs()
        Files.move(from.toPath(), to.toPath())
        return true
    }
}

/** Папка удалённого экземпляра не стирается, а уезжает в deleted-instances: иначе новая сборка с тем же названием получила бы старые миры и моды. */
internal object InstanceTrash {
    fun moveAway(name: String, remaining: List<Instance>): Boolean {
        val from = LauncherPaths.instanceDir(name)
        // Эту же папку может использовать другой экземпляр из списка.
        if (!from.isDirectory || remaining.any { LauncherPaths.instanceDirName(it.name).equals(from.name, ignoreCase = true) }) return true
        return try {
            val trash = File(LauncherPaths.root, "deleted-instances").apply { mkdirs() }
            Files.move(from.toPath(), File(trash, "${from.name}_${System.currentTimeMillis()}").toPath())
            true
        } catch (_: Exception) {
            false
        }
    }
}
