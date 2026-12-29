package dev.materialclient

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toComposeImageBitmap
import java.awt.Image
import java.awt.image.BufferedImage

/** Хранит уменьшенные картинки, чтобы не скачивать и не распаковывать их заново при каждой прокрутке. */
internal object ImageCache {
    private const val LIMIT = 48

    // Самые давно не нужные картинки удаляются первыми.
    private val items = object : LinkedHashMap<String, ImageBitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?) = size > LIMIT
    }

    /** [maxSide] — самая длинная сторона картинки после уменьшения, в пикселях. */
    fun get(key: String, maxSide: Int, load: () -> BufferedImage?): ImageBitmap? {
        val fullKey = "$maxSide|$key"
        synchronized(items) { items[fullKey] }?.let { return it }
        val result = shrink(load() ?: return null, maxSide).toComposeImageBitmap()
        synchronized(items) { items[fullKey] = result }
        return result
    }

    private fun shrink(source: BufferedImage, maxSide: Int): BufferedImage {
        val longest = maxOf(source.width, source.height)
        if (longest <= maxSide) return source
        val w = (source.width * maxSide / longest).coerceAtLeast(1)
        val h = (source.height * maxSide / longest).coerceAtLeast(1)
        val out = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics()
        g.drawImage(source.getScaledInstance(w, h, Image.SCALE_SMOOTH), 0, 0, null)
        g.dispose()
        return out
    }
}

/** Читает картинку. ImageIO не знает WebP (в нём многие значки Modrinth), поэтому тогда помогает Skia. */
internal fun readImage(stream: java.io.InputStream): BufferedImage? {
    val bytes = stream.readBytes()
    return javax.imageio.ImageIO.read(bytes.inputStream())
        ?: org.jetbrains.skia.Image.makeFromEncoded(bytes).toComposeImageBitmap().toAwtImage()
}
