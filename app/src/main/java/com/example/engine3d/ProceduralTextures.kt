package com.example.engine3d

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.random.Random

/**
 * Generates crisp, high-contrast procedural textures directly on Android Canvas
 * and uploads them with mipmaps for artifact-free 3D rendering offline.
 */
class ProceduralTextures {

    var whiteTex = 0; private set
    var woodFloorTex = 0; private set
    var wallpaperTex = 0; private set
    var oakFurnitureTex = 0; private set
    var quiltTex = 0; private set
    var rugTex = 0; private set
    var doorTex = 0; private set
    var posterSpaceTex = 0; private set
    var drawingTex = 0; private set
    var clockFaceTex = 0; private set
    var lampShadeTex = 0; private set
    var monsterHideTex = 0; private set
    var pajamaTex = 0; private set
    var curtainTex = 0; private set
    var hallwayFloorTex = 0; private set
    var ceilingTex = 0; private set
    var bookShelfTex = 0; private set
    var windowGlassTex = 0; private set

    private val allIds = mutableListOf<Int>()

    fun generateAll() {
        whiteTex = uploadSolid(Color.WHITE)
        woodFloorTex = upload(createWoodPlanks(512, 512, Color.rgb(108, 72, 48), Color.rgb(74, 48, 32), 11))
        hallwayFloorTex = upload(createWoodPlanks(256, 256, Color.rgb(66, 46, 36), Color.rgb(42, 28, 22), 23))
        oakFurnitureTex = upload(createWoodPlanks(256, 256, Color.rgb(138, 92, 56), Color.rgb(98, 62, 36), 37))
        wallpaperTex = upload(createWallpaper(512, 512))
        ceilingTex = upload(createCeiling(256, 256))
        quiltTex = upload(createQuilt(512, 512))
        rugTex = upload(createRug(512, 512))
        doorTex = upload(createDoor(256, 512))
        posterSpaceTex = upload(createSpacePoster(256, 320))
        drawingTex = upload(createKidsDrawing(256, 320))
        clockFaceTex = upload(createClockFace(256, 256))
        lampShadeTex = upload(createLampShade(256, 128))
        monsterHideTex = upload(createMonsterHide(256, 256))
        pajamaTex = upload(createPajama(256, 256))
        curtainTex = upload(createCurtain(256, 512))
        bookShelfTex = upload(createBookRows(256, 256))
        windowGlassTex = upload(createWindowExterior(256, 256))
    }

    fun release() {
        if (allIds.isNotEmpty()) {
            GLES20.glDeleteTextures(allIds.size, allIds.toIntArray(), 0)
            allIds.clear()
        }
    }

    private fun uploadSolid(color: Int): Int {
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        return upload(bmp, repeat = false)
    }

    private fun upload(bitmap: Bitmap, repeat: Boolean = true): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bitmap.recycle()
        allIds.add(id)
        return id
    }

    private fun createWoodPlanks(w: Int, h: Int, base: Int, dark: Int, seed: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(seed)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val planks = 6
        val ph = h.toFloat() / planks
        for (i in 0 until planks) {
            val top = i * ph
            val tint = rng.nextInt(-12, 13)
            val r = (Color.red(base) + tint).coerceIn(20, 235)
            val g = (Color.green(base) + tint).coerceIn(15, 225)
            val b = (Color.blue(base) + tint).coerceIn(10, 210)
            p.shader = LinearGradient(0f, top, 0f, top + ph, Color.rgb(r, g, b), dark, Shader.TileMode.CLAMP)
            c.drawRect(0f, top, w.toFloat(), top + ph, p)
            p.shader = null
            // Wood grain streaks
            p.color = Color.argb(42, 32, 18, 10)
            p.strokeWidth = 2f
            for (s in 0..8) {
                val sy = top + rng.nextFloat() * ph
                c.drawLine(0f, sy, w.toFloat(), sy + rng.nextFloat() * 4f - 2f, p)
            }
            // Plank seam
            p.color = Color.argb(180, 22, 14, 10)
            p.strokeWidth = 3f
            c.drawLine(0f, top, w.toFloat(), top, p)
            val jointX = ((i * 173 + 90) % w).toFloat()
            c.drawLine(jointX, top, jointX, top + ph, p)
        }
        return bmp
    }

    private fun createWallpaper(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Upper vintage slate-blue striped wallpaper + lower warm wood wainscoting
        p.color = Color.rgb(92, 108, 134)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        val stripeW = w / 16f
        for (i in 0 until 16) {
            if (i % 2 == 0) {
                p.color = Color.argb(38, 175, 195, 220)
                c.drawRect(i * stripeW, 0f, (i + 1) * stripeW, h * 0.68f, p)
            }
        }
        // Subtle star pattern dots
        p.color = Color.argb(26, 255, 232, 180)
        val rng = Random(7)
        for (i in 0..90) {
            c.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h * 0.66f, rng.nextFloat() * 3.5f + 1.5f, p)
        }
        // Chair rail
        p.color = Color.rgb(112, 82, 60)
        c.drawRect(0f, h * 0.66f, w.toFloat(), h * 0.70f, p)
        // Lower wainscoting wood panels
        p.color = Color.rgb(86, 62, 46)
        c.drawRect(0f, h * 0.70f, w.toFloat(), h.toFloat(), p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f
        p.color = Color.rgb(58, 40, 30)
        for (i in 0..3) {
            val left = i * (w / 4f) + 14f
            c.drawRect(left, h * 0.74f, left + (w / 4f) - 28f, h * 0.94f, p)
        }
        // Subtle bottom AO vignette
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, h * 0.85f, 0f, h.toFloat(), Color.TRANSPARENT, Color.argb(120, 0, 0, 0), Shader.TileMode.CLAMP)
        c.drawRect(0f, h * 0.85f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    private fun createCeiling(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        p.color = Color.rgb(168, 166, 172)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        val rng = Random(3)
        for (i in 0..400) {
            p.color = Color.argb(14, 100, 100, 115)
            c.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h, rng.nextFloat() * 4f + 1f, p)
        }
        return bmp
    }

    private fun createQuilt(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(42, 68, 118)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        // Patchwork quilt squares
        val cell = w / 6f
        for (r in 0..5) {
            for (col in 0..5) {
                p.color = when ((r + col) % 3) {
                    0 -> Color.rgb(50, 82, 138)
                    1 -> Color.rgb(38, 60, 106)
                    else -> Color.rgb(66, 98, 152)
                }
                c.drawRect(col * cell + 3f, r * cell + 3f, (col + 1) * cell - 3f, (r + 1) * cell - 3f, p)
                // Little golden stars/moons on alternate squares
                if ((r * 3 + col) % 4 == 0) {
                    p.color = Color.rgb(245, 206, 112)
                    c.drawCircle((col + 0.5f) * cell, (r + 0.5f) * cell, 11f, p)
                    if (r % 2 == 0) {
                        p.color = Color.rgb(50, 82, 138)
                        c.drawCircle((col + 0.5f) * cell + 6f, (r + 0.5f) * cell - 3f, 9f, p)
                    }
                }
            }
        }
        // Stitched lines
        p.color = Color.argb(90, 210, 224, 250)
        p.strokeWidth = 2f
        for (i in 0..6) {
            c.drawLine(0f, i * cell, w.toFloat(), i * cell, p)
            c.drawLine(i * cell, 0f, i * cell, h.toFloat(), p)
        }
        return bmp
    }

    private fun createRug(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(122, 54, 48))
        // Ornate woven border rings
        p.style = Paint.Style.STROKE
        p.color = Color.rgb(214, 178, 114)
        p.strokeWidth = 18f
        c.drawRect(26f, 26f, w - 26f, h - 26f, p)
        p.color = Color.rgb(48, 66, 98)
        p.strokeWidth = 12f
        c.drawRect(56f, 56f, w - 56f, h - 56f, p)
        // Center diamond medallion
        p.style = Paint.Style.FILL
        p.color = Color.rgb(56, 78, 116)
        val path = android.graphics.Path().apply {
            moveTo(w / 2f, h * 0.2f)
            lineTo(w * 0.8f, h / 2f)
            lineTo(w / 2f, h * 0.8f)
            lineTo(w * 0.2f, h / 2f)
            close()
        }
        c.drawPath(path, p)
        p.color = Color.rgb(214, 178, 114)
        c.drawCircle(w / 2f, h / 2f, w * 0.11f, p)
        p.color = Color.rgb(122, 54, 48)
        c.drawCircle(w / 2f, h / 2f, w * 0.06f, p)
        return bmp
    }

    private fun createDoor(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, w.toFloat(), 0f, Color.rgb(92, 60, 38), Color.rgb(66, 42, 26), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        // Classic 4 recessed panels
        val panels = listOf(
            RectF(32f, 44f, w - 32f, h * 0.42f),
            RectF(32f, h * 0.48f, w - 32f, h - 46f),
        )
        for (r in panels) {
            p.style = Paint.Style.FILL
            p.color = Color.rgb(56, 36, 22)
            c.drawRoundRect(r, 8f, 8f, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 6f
            p.color = Color.rgb(112, 74, 48)
            c.drawRoundRect(r, 8f, 8f, p)
            val inner = RectF(r.left + 16f, r.top + 16f, r.right - 16f, r.bottom - 16f)
            p.strokeWidth = 3f
            p.color = Color.rgb(38, 24, 14)
            c.drawRoundRect(inner, 4f, 4f, p)
        }
        return bmp
    }

    private fun createSpacePoster(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(20, 28, 62), Color.rgb(42, 24, 78), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        val rng = Random(9)
        p.color = Color.rgb(255, 244, 210)
        for (i in 0..45) {
            c.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h, rng.nextFloat() * 2.5f + 0.8f, p)
        }
        // Saturn planet
        p.color = Color.rgb(238, 178, 86)
        c.drawCircle(w * 0.52f, h * 0.44f, 52f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 10f
        p.color = Color.argb(190, 255, 224, 160)
        c.drawOval(RectF(w * 0.14f, h * 0.36f, w * 0.90f, h * 0.52f), p)
        // Little moon
        p.style = Paint.Style.FILL
        p.color = Color.rgb(176, 198, 232)
        c.drawCircle(w * 0.28f, h * 0.22f, 18f, p)
        // Border frame
        p.style = Paint.Style.STROKE
        p.strokeWidth = 16f
        p.color = Color.rgb(86, 56, 36)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    private fun createKidsDrawing(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(232, 222, 198))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Child's crayon drawing of Luis + friendly shadow + lamp
        p.style = Paint.Style.STROKE
        p.strokeWidth = 7f
        p.color = Color.rgb(48, 82, 152)
        c.drawCircle(w * 0.34f, h * 0.38f, 26f, p)
        c.drawLine(w * 0.34f, h * 0.46f, w * 0.34f, h * 0.68f, p)
        c.drawLine(w * 0.22f, h * 0.54f, w * 0.46f, h * 0.54f, p)
        // Warm sun/lamp
        p.style = Paint.Style.FILL
        p.color = Color.rgb(245, 178, 60)
        c.drawCircle(w * 0.72f, h * 0.28f, 28f, p)
        // Dark cute shadow wave
        p.color = Color.rgb(34, 42, 62)
        c.drawRoundRect(RectF(w * 0.58f, h * 0.48f, w * 0.84f, h * 0.80f), 28f, 28f, p)
        p.color = Color.rgb(122, 224, 255)
        c.drawCircle(w * 0.66f, h * 0.58f, 6f, p)
        c.drawCircle(w * 0.76f, h * 0.58f, 6f, p)
        return bmp
    }

    private fun createClockFace(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(232, 224, 206))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = w / 2f; val cy = h / 2f; val r = w * 0.44f
        p.style = Paint.Style.STROKE
        p.color = Color.rgb(72, 48, 32)
        p.strokeWidth = 14f
        c.drawCircle(cx, cy, r, p)
        p.strokeWidth = 6f
        p.color = Color.rgb(34, 34, 42)
        for (i in 0 until 12) {
            val a = i * Math.PI / 6.0
            val x1 = cx + (Math.cos(a) * r * 0.76).toFloat()
            val y1 = cy + (Math.sin(a) * r * 0.76).toFloat()
            val x2 = cx + (Math.cos(a) * r * 0.90).toFloat()
            val y2 = cy + (Math.sin(a) * r * 0.90).toFloat()
            c.drawLine(x1, y1, x2, y2, p)
        }
        p.style = Paint.Style.FILL
        c.drawCircle(cx, cy, 8f, p)
        return bmp
    }

    private fun createLampShade(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(255, 228, 174), Color.rgb(230, 170, 88), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        // Subtle pleated ribs
        for (i in 0 until 16) {
            val x = i * (w / 16f)
            p.color = Color.argb(45, 160, 100, 32)
            p.strokeWidth = 3f
            c.drawLine(x, 0f, x, h.toFloat(), p)
        }
        p.color = Color.rgb(156, 104, 48)
        c.drawRect(0f, 0f, w.toFloat(), 6f, p)
        c.drawRect(0f, h - 6f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    private fun createMonsterHide(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(26, 22, 32))
        val rng = Random(99)
        for (i in 0..160) {
            val x = rng.nextFloat() * w
            val y = rng.nextFloat() * h
            val r = rng.nextFloat() * 20f + 6f
            p.shader = RadialGradient(x, y, r, Color.argb(70, 58, 36, 48), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawCircle(x, y, r, p)
        }
        return bmp
    }

    private fun createPajama(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        c.drawColor(Color.rgb(112, 162, 206))
        p.color = Color.rgb(184, 214, 240)
        for (i in 0 until 8) {
            c.drawRect(i * (w / 8f), 0f, i * (w / 8f) + w / 18f, h.toFloat(), p)
        }
        return bmp
    }

    private fun createCurtain(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        for (i in 0 until 8) {
            val x0 = i * (w / 8f)
            val x1 = (i + 1) * (w / 8f)
            p.shader = LinearGradient(x0, 0f, x1, 0f, Color.rgb(52, 70, 108), Color.rgb(86, 112, 158), Shader.TileMode.CLAMP)
            c.drawRect(x0, 0f, x1, h.toFloat(), p)
        }
        return bmp
    }

    private fun createBookRows(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(44, 30, 22))
        val p = Paint()
        val colors = intArrayOf(
            Color.rgb(164, 58, 52),
            Color.rgb(56, 98, 146),
            Color.rgb(66, 124, 86),
            Color.rgb(198, 148, 56),
            Color.rgb(122, 68, 136),
        )
        val rng = Random(12)
        var x = 8f
        while (x < w - 16f) {
            val bw = rng.nextFloat() * 18f + 16f
            val bh = h * (0.68f + rng.nextFloat() * 0.24f)
            p.color = colors[rng.nextInt(colors.size)]
            c.drawRect(x, h - bh, x + bw - 2f, h.toFloat(), p)
            p.color = Color.argb(90, 255, 240, 210)
            c.drawRect(x + 2f, h - bh + 16f, x + bw - 4f, h - bh + 22f, p)
            x += bw
        }
        return bmp
    }

    private fun createWindowExterior(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Bare winter tree silhouette + distant stars overlay
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(34, 48, 86), Color.rgb(18, 24, 46), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        // Glowing moon
        p.color = Color.rgb(245, 248, 255)
        c.drawCircle(w * 0.72f, h * 0.26f, 28f, p)
        // Stars
        val rng = Random(5)
        p.color = Color.rgb(228, 238, 255)
        for (i in 0..32) {
            c.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h * 0.6f, rng.nextFloat() * 2f + 0.8f, p)
        }
        // Distant roofline & eerie branches
        p.color = Color.rgb(12, 16, 28)
        c.drawRect(0f, h * 0.74f, w.toFloat(), h.toFloat(), p)
        p.strokeWidth = 7f
        p.style = Paint.Style.STROKE
        c.drawLine(w * 0.22f, h.toFloat(), w * 0.28f, h * 0.34f, p)
        c.drawLine(w * 0.26f, h * 0.56f, w * 0.52f, h * 0.36f, p)
        c.drawLine(w * 0.27f, h * 0.44f, w * 0.08f, h * 0.24f, p)
        return bmp
    }
}
