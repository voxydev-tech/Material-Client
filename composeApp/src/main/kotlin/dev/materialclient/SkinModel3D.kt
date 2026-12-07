package dev.materialclient

import java.awt.image.BufferedImage
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Буферы одного кадра программного 3D-рендера: цвет, глубина и «какой пиксель скина под курсором». */
internal class SkinFrame(val w: Int, val h: Int) {
    val argb = IntArray(w * h)
    val z = FloatArray(w * h)        // 1/глубина ближайшей непрозрачной точки
    val pickBase = IntArray(w * h)   // индекс пикселя скина (v*64+u) основного слоя
    val pickOv = IntArray(w * h)     // то же для второго слоя (включая прозрачные пиксели)
    val ovZ = FloatArray(w * h)

    fun clear(bg: Int) {
        argb.fill(bg)
        z.fill(0f)
        ovZ.fill(0f)
        pickBase.fill(-1)
        pickOv.fill(-1)
    }
}

/**
 * Простой программный растеризатор модели игрока: 6 частей тела × 2 слоя (основной и «шляпа/куртка/рукава/штаны»).
 * Без OpenGL и внешних библиотек, чтобы рисовать прямо на модели и знать, в какой пиксель скина попал курсор.
 */
internal object Skin3D {
    private const val CAM_DIST = 80f
    private const val BG = 0xFF2B2E35.toInt()
    private const val EMPTY_BASE = 0xFF2A2A2A.toInt()

    /** Центр, размеры, UV основного и второго слоя, на сколько раздувается второй слой. */
    private class Part(
        val cx: Float, val cy: Float, val cz: Float,
        val w: Int, val h: Int, val d: Int,
        val u: Int, val v: Int, val ou: Int, val ov: Int, val inflate: Float
    )

    private val parts = listOf(
        Part(0f, 28f, 0f, 8, 8, 8, 0, 0, 32, 0, 0.5f),      // голова
        Part(0f, 18f, 0f, 8, 12, 4, 16, 16, 16, 32, 0.25f), // тело
        Part(-6f, 18f, 0f, 4, 12, 4, 40, 16, 40, 32, 0.25f), // правая рука (слева от зрителя)
        Part(6f, 18f, 0f, 4, 12, 4, 32, 48, 48, 48, 0.25f), // левая рука
        Part(-2f, 6f, 0f, 4, 12, 4, 0, 16, 0, 32, 0.25f),   // правая нога
        Part(2f, 6f, 0f, 4, 12, 4, 16, 48, 0, 48, 0.25f)    // левая нога
    )

    private val normals = arrayOf(
        floatArrayOf(0f, 0f, 1f), floatArrayOf(0f, 0f, -1f), floatArrayOf(-1f, 0f, 0f),
        floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 1f, 0f), floatArrayOf(0f, -1f, 0f)
    )
    private val cornerS = floatArrayOf(0f, 1f, 1f, 0f)
    private val cornerT = floatArrayOf(0f, 0f, 1f, 1f)

    private class Cam(val cy: Float, val sy: Float, val cp: Float, val sp: Float, val focal: Float, val cxs: Float, val cys: Float)

    fun render(f: SkinFrame, tex: IntArray, yaw: Float, pitch: Float, zoom: Float, overlay: Boolean) {
        f.clear(BG)
        val cam = Cam(cos(yaw), sin(yaw), cos(pitch), sin(pitch), 1.8f * f.h * zoom, f.w / 2f, f.h / 2f)
        for (p in parts) drawBox(f, tex, cam, p, false)
        if (overlay) for (p in parts) drawBox(f, tex, cam, p, true)
    }

    private fun drawBox(f: SkinFrame, tex: IntArray, cam: Cam, p: Part, second: Boolean) {
        val e = if (second) p.inflate else 0f
        val hx = p.w / 2f + e
        val hy = p.h / 2f + e
        val hz = p.d / 2f + e
        val u = if (second) p.ou else p.u
        val v = if (second) p.ov else p.v
        val w = p.w; val h = p.h; val d = p.d
        val faces = arrayOf(
            floatArrayOf(-hx, hy, hz, hx, hy, hz, hx, -hy, hz, -hx, -hy, hz),         // спереди
            floatArrayOf(hx, hy, -hz, -hx, hy, -hz, -hx, -hy, -hz, hx, -hy, -hz),     // сзади
            floatArrayOf(-hx, hy, -hz, -hx, hy, hz, -hx, -hy, hz, -hx, -hy, -hz),     // правая сторона персонажа
            floatArrayOf(hx, hy, hz, hx, hy, -hz, hx, -hy, -hz, hx, -hy, hz),         // левая сторона
            floatArrayOf(-hx, hy, -hz, hx, hy, -hz, hx, hy, hz, -hx, hy, hz),         // верх
            floatArrayOf(-hx, -hy, hz, hx, -hy, hz, hx, -hy, -hz, -hx, -hy, -hz)      // низ
        )
        val rects = arrayOf(
            intArrayOf(u + d, v + d, w, h),
            intArrayOf(u + 2 * d + w, v + d, w, h),
            intArrayOf(u, v + d, d, h),
            intArrayOf(u + d + w, v + d, d, h),
            intArrayOf(u + d, v, w, d),
            intArrayOf(u + d + w, v, w, d)
        )
        val vx = FloatArray(4); val vy = FloatArray(4); val vz = FloatArray(4)
        val sx = FloatArray(4); val sy = FloatArray(4); val iz = FloatArray(4)
        val ss = FloatArray(4); val tt = FloatArray(4)
        for (fi in 0 until 6) {
            val c = faces[fi]
            var mx = 0f; var my = 0f; var mz = 0f
            for (k in 0 until 4) {
                val x = c[k * 3] + p.cx
                val y = c[k * 3 + 1] + p.cy - 16f
                val z = c[k * 3 + 2] + p.cz
                val x1 = x * cam.cy + z * cam.sy
                val z1 = -x * cam.sy + z * cam.cy
                val y2 = y * cam.cp - z1 * cam.sp
                val z2 = y * cam.sp + z1 * cam.cp
                vx[k] = x1; vy[k] = y2; vz[k] = z2
                mx += x1; my += y2; mz += z2
            }
            mx /= 4f; my /= 4f; mz /= 4f
            val n = normals[fi]
            val nx1 = n[0] * cam.cy + n[2] * cam.sy
            val nz1 = -n[0] * cam.sy + n[2] * cam.cy
            val ny2 = n[1] * cam.cp - nz1 * cam.sp
            val nz2 = n[1] * cam.sp + nz1 * cam.cp
            // Обратная сторона грани не видна.
            if (nx1 * (-mx) + ny2 * (-my) + nz2 * (CAM_DIST - mz) <= 0f) continue
            for (k in 0 until 4) {
                val depth = CAM_DIST - vz[k]
                val inv = 1f / depth
                iz[k] = inv
                sx[k] = cam.cxs + cam.focal * vx[k] * inv
                sy[k] = cam.cys - cam.focal * vy[k] * inv
                ss[k] = cornerS[k] * inv
                tt[k] = cornerT[k] * inv
            }
            val light = max(0f, nx1 * -0.35f + ny2 * 0.55f + nz2 * 0.76f)
            val shade = 0.55f + 0.45f * light
            val r = rects[fi]
            tri(f, tex, sx, sy, iz, ss, tt, 0, 1, 2, r, shade, second)
            tri(f, tex, sx, sy, iz, ss, tt, 0, 2, 3, r, shade, second)
        }
    }

    private fun tri(
        f: SkinFrame, tex: IntArray,
        sx: FloatArray, sy: FloatArray, iz: FloatArray, ss: FloatArray, tt: FloatArray,
        a: Int, b: Int, c: Int, r: IntArray, shade: Float, second: Boolean
    ) {
        val x0 = sx[a]; val y0 = sy[a]; val x1 = sx[b]; val y1 = sy[b]; val x2 = sx[c]; val y2 = sy[c]
        val area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0)
        if (abs(area) < 1e-6f) return
        val minX = max(0, floor(min(x0, min(x1, x2))).toInt())
        val maxX = min(f.w - 1, floor(max(x0, max(x1, x2))).toInt() + 1)
        val minY = max(0, floor(min(y0, min(y1, y2))).toInt())
        val maxY = min(f.h - 1, floor(max(y0, max(y1, y2))).toInt() + 1)
        val eps = -1e-4f
        for (py in minY..maxY) {
            val fy = py + 0.5f
            for (px in minX..maxX) {
                val fx = px + 0.5f
                val w0 = ((x1 - fx) * (y2 - fy) - (x2 - fx) * (y1 - fy)) / area
                val w1 = ((x2 - fx) * (y0 - fy) - (x0 - fx) * (y2 - fy)) / area
                val w2 = 1f - w0 - w1
                if (w0 < eps || w1 < eps || w2 < eps) continue
                val z = w0 * iz[a] + w1 * iz[b] + w2 * iz[c]
                val i = py * f.w + px
                if (second) {
                    if (z <= f.ovZ[i] && z <= f.z[i]) continue
                } else if (z <= f.z[i]) continue
                val s = (w0 * ss[a] + w1 * ss[b] + w2 * ss[c]) / z
                val t = (w0 * tt[a] + w1 * tt[b] + w2 * tt[c]) / z
                val tu = r[0] + (s * r[2]).toInt().coerceIn(0, r[2] - 1)
                val tv = r[1] + (t * r[3]).toInt().coerceIn(0, r[3] - 1)
                val texel = tex[tv * 64 + tu]
                val idx = tv * 64 + tu
                if (second) {
                    if (z > f.ovZ[i]) { f.ovZ[i] = z; f.pickOv[i] = idx }
                    if ((texel ushr 24) > 0 && z > f.z[i]) {
                        f.z[i] = z
                        f.argb[i] = shadeColor(texel, shade)
                    }
                } else {
                    f.z[i] = z
                    f.pickBase[i] = idx
                    f.argb[i] = shadeColor(if ((texel ushr 24) > 0) texel else EMPTY_BASE, shade)
                }
            }
        }
    }

    private fun shadeColor(c: Int, k: Float): Int {
        val r = (((c shr 16) and 255) * k).toInt().coerceIn(0, 255)
        val g = (((c shr 8) and 255) * k).toInt().coerceIn(0, 255)
        val b = ((c and 255) * k).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    /** Индекс пикселя скина (v*64+u) под точкой кадра или -1. */
    fun pick(f: SkinFrame, x: Int, y: Int, overlay: Boolean): Int {
        if (x !in 0 until f.w || y !in 0 until f.h) return -1
        return pickAt(f, y * f.w + x, overlay)
    }

    private fun pickAt(f: SkinFrame, i: Int, overlay: Boolean): Int {
        if (!overlay) return f.pickBase[i]
        val o = f.pickOv[i]
        // Второй слой, спрятанный за другой частью тела, выбрать нельзя.
        return if (o >= 0 && f.ovZ[i] >= f.z[i] - 1e-7f) o else -1
    }

    /** Готовая картинка кадра; пиксель скина [highlight] подсвечивается. */
    fun toImage(f: SkinFrame, highlight: Int, overlay: Boolean): BufferedImage {
        val out = f.argb.copyOf()
        if (highlight >= 0) {
            for (i in out.indices) {
                if (pickAt(f, i, overlay) != highlight) continue
                val c = out[i]
                val r = ((c shr 16) and 255) + (255 - ((c shr 16) and 255)) * 45 / 100
                val g = ((c shr 8) and 255) + (255 - ((c shr 8) and 255)) * 45 / 100
                val b = (c and 255) + (255 - (c and 255)) * 45 / 100
                out[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        val img = BufferedImage(f.w, f.h, BufferedImage.TYPE_INT_ARGB)
        img.setRGB(0, 0, f.w, f.h, out, 0, f.w)
        return img
    }

    /** Расстояние между двумя точками кадра — для плавной линии при быстром движении мыши. */
    fun dist(ax: Float, ay: Float, bx: Float, by: Float): Float = hypot(bx - ax, by - ay)
}
