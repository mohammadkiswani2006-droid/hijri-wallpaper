package app.hijriwallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** Draws one wallpaper: a gradient, an Islamic-art pattern, and the Hijri date on top. */
class Artist(private val w: Float, private val h: Float, private val design: Design) {

    private class Palette(top: String, bottom: String, accent: String) {
        val top = Color.parseColor(top)
        val bottom = Color.parseColor(bottom)
        val accent = Color.parseColor(accent)
    }

    private val palette = PALETTES[design.palette]
    private val random = Random(design.seed * 7919)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeWidth = w * 0.0035f
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)

    fun draw(date: Hijri): Bitmap {
        val bitmap = Bitmap.createBitmap(w.toInt(), h.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val sky = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h, palette.top, palette.bottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, sky)
        when (design.pattern) {
            0 -> starGrid(canvas)
            1 -> mosque(canvas)
            2 -> rosette(canvas)
            3 -> dunes(canvas)
            4 -> hexagons(canvas)
            else -> arches(canvas)
        }
        shadeBehindText(canvas)
        drawDate(canvas, date)
        return bitmap
    }

    // region patterns

    /** Eight-pointed stars on a square grid, joined by crosses. */
    private fun starGrid(canvas: Canvas) {
        val cell = w / (3 + random.nextInt(3))
        val outer = cell / 2
        // The ratio at which an 8-point star is two overlapping squares.
        val inner = outer * INNER_OCTAGRAM
        var row = 0
        var y = 0f
        while (y < h + cell) {
            var x = 0f
            while (x < w + cell) {
                val star = star(x, y, outer, inner, 8, 0.0)
                fill.color = tint(palette.accent, 14 + random.nextInt(34))
                canvas.drawPath(star, fill)
                stroke.color = tint(palette.accent, 120)
                canvas.drawPath(star, stroke)
                stroke.color = tint(palette.accent, 60)
                canvas.drawPath(star(x, y, outer * 0.5f, inner * 0.5f, 8, PI / 8), stroke)
                x += cell
            }
            row++
            y = row * cell
        }
    }

    /** A mosque skyline under a crescent. */
    private fun mosque(canvas: Canvas) {
        nightSky(canvas)
        val far = blend(palette.bottom, Color.BLACK, 0.30f)
        val near = blend(palette.bottom, Color.BLACK, 0.62f)
        skyline(canvas, h * 0.80f, w * 0.13f, far, random.nextFloat() * w * 0.2f)

        val base = h * 0.87f
        val cx = w * (0.38f + random.nextFloat() * 0.24f)
        fill.color = near
        canvas.drawRect(0f, base, w, h, fill)
        dome(canvas, cx, base, w * 0.20f)
        dome(canvas, cx - w * 0.27f, base, w * 0.10f)
        dome(canvas, cx + w * 0.27f, base, w * 0.10f)
        minaret(canvas, cx - w * 0.41f, base, w * 0.052f, h * 0.23f)
        minaret(canvas, cx + w * 0.41f, base, w * 0.052f, h * 0.23f)

        fill.color = tint(palette.accent, 200)
        for (i in -3..3) {
            canvas.drawPath(archPath(cx + i * w * 0.11f, base + h * 0.055f, w * 0.022f, h * 0.032f), fill)
        }
    }

    /** Nested rotating stars spreading from behind the date. */
    private fun rosette(canvas: Canvas) {
        val points = intArrayOf(8, 10, 12, 16)[random.nextInt(4)]
        val cx = w / 2
        val cy = h * TEXT_CENTER
        val step = w * 0.11f
        val rings = (hypot(w / 2, h * (1 - TEXT_CENTER)) / step).toInt() + 1
        for (i in rings downTo 2) {
            val radius = i * step
            val path = star(cx, cy, radius * 1.12f, radius * 0.86f, points, if (i % 2 == 0) 0.0 else PI / points)
            fill.color = tint(palette.accent, 10)
            canvas.drawPath(path, fill)
            stroke.color = tint(palette.accent, (190 - i * 9).coerceAtLeast(50))
            canvas.drawPath(path, stroke)
        }
        fill.color = tint(palette.accent, 170)
        for (i in 3..rings step 2) {
            for (k in 0 until points) {
                val a = 2 * PI * k / points
                canvas.drawCircle(
                    cx + (cos(a) * i * step).toFloat(),
                    cy + (sin(a) * i * step).toFloat(),
                    w * 0.006f,
                    fill,
                )
            }
        }
    }

    /** Desert ridges under a night sky. */
    private fun dunes(canvas: Canvas) {
        nightSky(canvas)
        val layers = 5
        for (i in 0 until layers) {
            val depth = i / (layers - 1f)
            val base = h * (0.60f + 0.09f * i)
            val amplitude = h * (0.025f + 0.012f * random.nextFloat())
            val phase = random.nextFloat() * 2 * PI
            val waves = 0.7 + random.nextFloat() * 0.8
            val path = Path().apply { moveTo(0f, h) }
            var x = 0f
            while (x <= w + 8f) {
                val t = x / w * 2 * PI * waves + phase
                path.lineTo(x, base + amplitude * (sin(t) + 0.35 * sin(2.1 * t + 1)).toFloat())
                x += 8f
            }
            path.lineTo(w + 8f, h)
            path.close()
            fill.color = blend(blend(palette.accent, palette.bottom, 0.55f), Color.BLACK, 0.15f + 0.6f * depth)
            canvas.drawPath(path, fill)
        }
    }

    /** Six-pointed stars set in a honeycomb. */
    private fun hexagons(canvas: Canvas) {
        val radius = w / (5 + random.nextInt(3))
        val dx = radius * sqrt(3f)
        val dy = radius * 1.5f
        var row = 0
        while (row * dy < h + radius) {
            var x = if (row % 2 == 0) 0f else dx / 2
            val y = row * dy
            while (x < w + dx) {
                val hexagon = polygon(x, y, radius, 6, PI / 6)
                fill.color = tint(palette.accent, random.nextInt(40))
                canvas.drawPath(hexagon, fill)
                stroke.color = tint(palette.accent, 70)
                canvas.drawPath(hexagon, stroke)
                stroke.color = tint(palette.accent, 130)
                canvas.drawPath(star(x, y, radius * 0.86f, radius * 0.5f, 6, PI / 6), stroke)
                x += dx
            }
            row++
        }
    }

    /** Mihrab-like arches, one inside the other, with hanging lanterns. */
    private fun arches(canvas: Canvas) {
        val count = 6 + random.nextInt(3)
        for (i in 0 until count) {
            val t = i / count.toFloat()
            val path = archPath(w / 2, h * 1.02f, w * (0.62f - 0.40f * t), h * (0.98f - 0.34f * t))
            fill.color = tint(Color.BLACK, 22)
            canvas.drawPath(path, fill)
            stroke.color = tint(palette.accent, 70 + (110 * t).toInt())
            canvas.drawPath(path, stroke)
        }
        for (side in intArrayOf(-1, 1)) {
            lantern(canvas, w / 2 + side * w * 0.36f, h * (0.13f + random.nextFloat() * 0.07f), w * 0.045f)
        }
    }

    // endregion
    // region pieces

    private fun nightSky(canvas: Canvas) {
        repeat(90) {
            fill.color = tint(Color.WHITE, 50 + random.nextInt(150))
            canvas.drawCircle(
                random.nextFloat() * w,
                random.nextFloat() * h * 0.62f,
                w * (0.0008f + random.nextFloat() * 0.0022f),
                fill,
            )
        }
        val r = w * (0.07f + random.nextFloat() * 0.035f)
        val x = w * (if (random.nextBoolean()) 0.22f else 0.78f)
        val y = h * (0.15f + random.nextFloat() * 0.05f)
        val moon = Path().apply { addCircle(x, y, r, Path.Direction.CW) }
        val bite = Path().apply { addCircle(x + r * 0.42f, y - r * 0.12f, r * 0.84f, Path.Direction.CW) }
        moon.op(bite, Path.Op.DIFFERENCE)
        fill.color = palette.accent
        canvas.drawPath(moon, fill)
    }

    private fun skyline(canvas: Canvas, base: Float, unit: Float, color: Int, offset: Float) {
        fill.color = color
        canvas.drawRect(0f, base, w, h, fill)
        var x = -offset
        while (x < w + unit) {
            dome(canvas, x, base, unit * (0.35f + random.nextFloat() * 0.3f))
            x += unit * 1.3f
        }
    }

    private fun dome(canvas: Canvas, cx: Float, base: Float, r: Float) {
        val path = Path().apply {
            moveTo(cx - r, base + 1)
            lineTo(cx - r, base - r * 0.35f)
            cubicTo(cx - r * 1.15f, base - r * 1.05f, cx - r * 0.35f, base - r * 1.25f, cx, base - r * 1.65f)
            cubicTo(cx + r * 0.35f, base - r * 1.25f, cx + r * 1.15f, base - r * 1.05f, cx + r, base - r * 0.35f)
            lineTo(cx + r, base + 1)
            close()
        }
        canvas.drawPath(path, fill)
        canvas.drawRect(cx - r * 0.025f, base - r * 1.95f, cx + r * 0.025f, base - r * 1.6f, fill)
    }

    private fun minaret(canvas: Canvas, cx: Float, base: Float, width: Float, height: Float) {
        val half = width / 2
        canvas.drawRect(cx - half, base - height, cx + half, base + 1, fill)
        canvas.drawRect(cx - width * 0.85f, base - height * 0.70f, cx + width * 0.85f, base - height * 0.67f, fill)
        canvas.drawRect(cx - width * 0.85f, base - height, cx + width * 0.85f, base - height * 0.97f, fill)
        dome(canvas, cx, base - height, half * 1.1f)
    }

    private fun lantern(canvas: Canvas, cx: Float, top: Float, r: Float) {
        stroke.color = tint(palette.accent, 170)
        canvas.drawLine(cx, 0f, cx, top, stroke)
        fill.shader = RadialGradient(
            cx, top + r * 1.6f, r * 4, tint(palette.accent, 110), tint(palette.accent, 0), Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(cx, top + r * 1.6f, r * 4, fill)
        fill.shader = null
        val body = Path().apply {
            moveTo(cx, top)
            lineTo(cx + r, top + r)
            lineTo(cx + r * 0.7f, top + r * 2.6f)
            lineTo(cx - r * 0.7f, top + r * 2.6f)
            lineTo(cx - r, top + r)
            close()
        }
        fill.color = tint(palette.accent, 215)
        canvas.drawPath(body, fill)
    }

    /** A pointed arch standing on [base]. */
    private fun archPath(cx: Float, base: Float, half: Float, height: Float) = Path().apply {
        val shoulder = base - height + half * 1.25f
        moveTo(cx - half, base)
        lineTo(cx - half, shoulder)
        quadTo(cx - half * 0.92f, base - height + half * 0.42f, cx, base - height)
        quadTo(cx + half * 0.92f, base - height + half * 0.42f, cx + half, shoulder)
        lineTo(cx + half, base)
        close()
    }

    private fun polygon(cx: Float, cy: Float, r: Float, sides: Int, rotation: Double) =
        star(cx, cy, r, r, sides, rotation, corners = sides)

    private fun star(
        cx: Float, cy: Float, outer: Float, inner: Float, points: Int, rotation: Double,
        corners: Int = points * 2,
    ) = Path().apply {
        for (i in 0 until corners) {
            val r = if (i % 2 == 0) outer else inner
            val a = rotation + 2 * PI * i / corners
            val x = cx + (cos(a) * r).toFloat()
            val y = cy + (sin(a) * r).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    // endregion
    // region date

    private fun shadeBehindText(canvas: Canvas) {
        val shade = blend(palette.top, Color.BLACK, 0.55f)
        val paint = Paint().apply {
            shader = RadialGradient(
                w / 2, h * TEXT_CENTER, w * 0.62f,
                intArrayOf(tint(shade, 235), tint(shade, 190), tint(shade, 0)),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w, h, paint)
    }

    private fun drawDate(canvas: Canvas, date: Hijri) {
        val cy = h * TEXT_CENTER
        line(canvas, date.weekday, cy - w * 0.235f, 0.062f, tint(Color.WHITE, 225))
        line(canvas, Hijri.arabicDigits(date.day.toString()), cy + w * 0.035f, 0.27f, palette.accent)
        line(canvas, date.monthName, cy + w * 0.185f, 0.105f, Color.WHITE)
        line(canvas, Hijri.arabicDigits(date.year.toString()) + " هـ", cy + w * 0.285f, 0.062f, tint(Color.WHITE, 225))
        line(canvas, date.gregorian, cy + w * 0.365f, 0.036f, tint(Color.WHITE, 170))
    }

    private fun line(canvas: Canvas, text: String, baseline: Float, size: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("serif", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = w * size
            this.color = color
        }
        canvas.drawText(text, w / 2, baseline, paint)
    }

    // endregion

    private fun tint(color: Int, alpha: Int) =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

    private fun blend(from: Int, to: Int, amount: Float): Int {
        fun mix(a: Int, b: Int) = (a + (b - a) * amount).toInt()
        return Color.rgb(
            mix(Color.red(from), Color.red(to)),
            mix(Color.green(from), Color.green(to)),
            mix(Color.blue(from), Color.blue(to)),
        )
    }

    private companion object {
        /** Height of the date, as a share of the screen: below the lock-screen clock. */
        const val TEXT_CENTER = 0.40f
        const val INNER_OCTAGRAM = 0.7654f

        val PALETTES = listOf(
            Palette("#0B1E3F", "#27507A", "#F2CE7E"),
            Palette("#0C3B35", "#1F7A63", "#F4DFA4"),
            Palette("#3A0F2B", "#8C2F4F", "#FFC59B"),
            Palette("#1D1440", "#54379A", "#D9C2FF"),
            Palette("#3B1C0E", "#A3532A", "#FFD79A"),
            Palette("#07303F", "#15808C", "#BDF0E4"),
            Palette("#20242E", "#566074", "#E9D3A6"),
            Palette("#123017", "#4F7D2E", "#F0E59A"),
            Palette("#3D0E12", "#9C2B2B", "#FFD08A"),
            Palette("#101C4C", "#3D5FC4", "#FFD9E1"),
            Palette("#2B1233", "#9A4478", "#FFE0A8"),
        ).also { check(it.size == Design.PALETTES) }
    }
}
