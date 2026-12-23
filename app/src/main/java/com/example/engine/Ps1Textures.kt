package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates crisp low-resolution procedural retro PS1 textures uploaded with GL_NEAREST
 * for authentic pixel-filtered 32-bit horror atmosphere (zero external image downloads).
 */
class Ps1Textures {
    var wallpaperEstudio = 0
    var wallpaperHall = 0
    var wallpaperHija = 0
    var floorWood = 0
    var ceilingPlaster = 0
    var darkWood = 0
    var crtLiveScreen = 0
    var doorPanel = 0
    var breakerBox = 0
    var hallwayRug = 0
    var bedQuilt = 0
    var windowMoon = 0
    var shadowWall = 0
    var shadowArms = 0
    var painting = 0
    var bookshelf = 0
    var plushAndPajama = 0
    var whiteEmissive = 0

    fun createAll() {
        wallpaperEstudio = upload(makeWallpaper(64, Color.rgb(46, 52, 62), Color.rgb(34, 38, 48), Color.rgb(58, 63, 74), 101))
        wallpaperHall = upload(makeWallpaper(64, Color.rgb(66, 62, 52), Color.rgb(48, 45, 38), Color.rgb(78, 72, 56), 202))
        wallpaperHija = upload(makeWallpaper(64, Color.rgb(62, 56, 74), Color.rgb(48, 44, 58), Color.rgb(92, 82, 108), 303))
        floorWood = upload(makeWoodFloor(64, 404))
        ceilingPlaster = upload(makePlaster(64, Color.rgb(44, 44, 50), 505))
        darkWood = upload(makeSolidGrain(64, Color.rgb(68, 46, 32), Color.rgb(46, 30, 20), 606))
        crtLiveScreen = upload(makeCrtScreen(64))
        doorPanel = upload(makeDoor(64))
        breakerBox = upload(makeBreakerBox(64))
        hallwayRug = upload(makeRug(64))
        bedQuilt = upload(makeQuilt(64))
        windowMoon = upload(makeWindowMoon(64))
        shadowWall = upload(makeShadowSilhouette(96), alphaBlend = true)
        shadowArms = upload(makeShadowArms(64), alphaBlend = true)
        painting = upload(makePainting(64))
        bookshelf = upload(makeBookshelf(64))
        plushAndPajama = upload(makeSoftFabric(32, Color.rgb(198, 138, 152), Color.rgb(156, 98, 114)))
        whiteEmissive = upload(makeSolid(8, Color.WHITE))
    }

    private fun upload(bitmap: Bitmap, alphaBlend: Boolean = false): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        val wrap = if (alphaBlend) GLES20.GL_CLAMP_TO_EDGE else GLES20.GL_REPEAT
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        bitmap.recycle()
        return ids[0]
    }

    private fun makeSolid(size: Int, color: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        return bmp
    }

    private fun makeWallpaper(size: Int, base: Int, stripe: Int, motif: Int, seed: Int): Bitmap {
        val rng = Random(seed)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val n = rng.nextInt(-8, 9)
                var c = if ((x / 8) % 2 == 0) base else stripe
                // subtle diamond motif
                val mx = (x % 16) - 8
                val my = (y % 16) - 8
                if (abs(mx) + abs(my) == 4) c = motif
                // subtle bottom grime
                val grime = if (y > size - 10) (y - (size - 10)) * 2 else 0
                bmp.setPixel(x, y, shiftColor(c, n - grime))
            }
        }
        return bmp
    }

    private fun makeWoodFloor(size: Int, seed: Int): Bitmap {
        val rng = Random(seed)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (y in 0 until size) {
            val plank = y / 16
            val seamY = y % 16 == 0
            val offset = (plank * 23) % size
            for (x in 0 until size) {
                val seamX = (x + offset) % 32 == 0
                if (seamY || seamX) {
                    bmp.setPixel(x, y, Color.rgb(20, 14, 10))
                } else {
                    val grain = (sin((x + plank * 17) * 0.28 + sin(y * 0.5)) * 8).toInt()
                    val n = rng.nextInt(-5, 6) + (plank % 2) * 5
                    bmp.setPixel(x, y, Color.rgb(
                        (76 + grain + n).coerceIn(22, 140),
                        (52 + grain / 2 + n).coerceIn(16, 105),
                        (34 + grain / 3 + n).coerceIn(12, 80)
                    ))
                }
            }
        }
        return bmp
    }

    private fun makePlaster(size: Int, base: Int, seed: Int): Bitmap {
        val rng = Random(seed)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val panel = x % 32 == 0 || y % 32 == 0
                val n = rng.nextInt(-7, 8)
                bmp.setPixel(x, y, shiftColor(base, if (panel) -14 else n))
            }
        }
        return bmp
    }

    private fun makeSolidGrain(size: Int, a: Int, b: Int, seed: Int): Bitmap {
        val rng = Random(seed)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val wave = sin(x * 0.22 + y * 0.05)
                val base = if (wave > 0) a else b
                bmp.setPixel(x, y, shiftColor(base, rng.nextInt(-6, 7)))
            }
        }
        return bmp
    }

    private fun makeCrtScreen(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(18, 56, 72))
        // Live header bar
        p.color = Color.rgb(230, 57, 70)
        c.drawRect(6f, 6f, 24f, 14f, p)
        // Simulated webcam frame
        p.color = Color.rgb(34, 96, 118)
        c.drawRect(6f, 17f, 44f, 52f, p)
        // Silhouette of Teru at desk
        p.color = Color.rgb(16, 26, 36)
        c.drawCircle(25f, 31f, 7f, p)
        c.drawRect(15f, 38f, 35f, 52f, p)
        // Chat lines on right
        p.color = Color.rgb(140, 224, 248)
        for (i in 0..5) {
            val w = 10f + (i % 3) * 3f
            c.drawRect(47f, 10f + i * 7f, 47f + w, 13f + i * 7f, p)
        }
        // Subtle scanlines
        p.color = Color.argb(65, 0, 0, 0)
        var y = 0f
        while (y < size) {
            c.drawLine(0f, y, size.toFloat(), y, p)
            y += 2f
        }
        return bmp
    }

    private fun makeDoor(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        c.drawColor(Color.rgb(88, 60, 42))
        p.color = Color.rgb(64, 42, 28)
        c.drawRect(8f, 6f, 56f, 28f, p)
        c.drawRect(8f, 34f, 56f, 58f, p)
        p.color = Color.rgb(110, 78, 56)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2f
        c.drawRect(9f, 7f, 55f, 27f, p)
        c.drawRect(9f, 35f, 55f, 57f, p)
        // Brass knob
        p.style = Paint.Style.FILL
        p.color = Color.rgb(212, 174, 92)
        c.drawCircle(52f, 32f, 3.5f, p)
        return bmp
    }

    private fun makeBreakerBox(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        c.drawColor(Color.rgb(68, 76, 84))
        p.color = Color.rgb(42, 48, 54)
        c.drawRect(6f, 6f, 58f, 58f, p)
        // Switches
        for (i in 0..3) {
            p.color = if (i % 2 == 0) Color.rgb(180, 62, 54) else Color.rgb(160, 168, 172)
            c.drawRect(14f, 12f + i * 10f, 38f, 18f + i * 10f, p)
        }
        // Lightning icon bar
        p.color = Color.rgb(255, 198, 72)
        c.drawRect(44f, 14f, 52f, 48f, p)
        return bmp
    }

    private fun makeRug(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        c.drawColor(Color.rgb(86, 30, 36))
        p.color = Color.rgb(128, 78, 52)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4f
        c.drawRect(6f, 6f, 58f, 58f, p)
        p.color = Color.rgb(58, 22, 26)
        p.style = Paint.Style.FILL
        c.drawRect(18f, 18f, 46f, 46f, p)
        return bmp
    }

    private fun makeQuilt(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        c.drawColor(Color.rgb(112, 128, 168))
        p.color = Color.rgb(148, 118, 154)
        for (y in 0 until 4) {
            for (x in 0 until 4) {
                if ((x + y) % 2 == 0) {
                    c.drawRect(x * 16f, y * 16f, (x + 1) * 16f, (y + 1) * 16f, p)
                }
            }
        }
        return bmp
    }

    private fun makeWindowMoon(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        c.drawColor(Color.rgb(28, 44, 78))
        // Moon glow
        p.color = Color.rgb(148, 182, 232)
        c.drawCircle(40f, 20f, 11f, p)
        // Blinds/slats
        p.color = Color.rgb(20, 24, 34)
        var y = 0f
        while (y < size) {
            c.drawRect(0f, y, size.toFloat(), y + 3f, p)
            y += 9f
        }
        // Cross frame
        c.drawRect(30f, 0f, 34f, 64f, p)
        c.drawRect(0f, 30f, 64f, 34f, p)
        return bmp
    }

    private fun makeShadowSilhouette(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.TRANSPARENT)
        val rng = Random(999)
        val c = Canvas(bmp)
        val p = Paint()
        // Outer eerie ragged aura
        p.color = Color.argb(145, 8, 6, 14)
        c.drawOval(26f, 6f, 70f, 34f, p)
        c.drawRect(22f, 26f, 74f, 94f, p)
        // Core pitch-black elongated silhouette
        p.color = Color.argb(242, 4, 3, 8)
        c.drawOval(34f, 10f, 62f, 32f, p)
        c.drawRect(30f, 28f, 66f, 94f, p)
        // Ragged drip edges
        for (i in 0..45) {
            val sx = rng.nextInt(18, 78).toFloat()
            val sy = rng.nextInt(18, 92).toFloat()
            val w = rng.nextInt(2, 7).toFloat()
            val h = rng.nextInt(8, 22).toFloat()
            c.drawRect(sx, sy, sx + w, (sy + h).coerceAtMost(95f), p)
        }
        // Subtle flickering pale pinprick eyes (PG-13 spooky!)
        p.color = Color.argb(245, 225, 238, 255)
        c.drawCircle(42f, 21f, 2.2f, p)
        c.drawCircle(54f, 21f, 2.2f, p)
        p.color = Color.argb(110, 230, 57, 70)
        c.drawCircle(42f, 21f, 4.2f, p)
        c.drawCircle(54f, 21f, 4.2f, p)
        return bmp
    }

    private fun makeShadowArms(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.TRANSPARENT)
        val c = Canvas(bmp)
        val p = Paint()
        p.color = Color.argb(200, 6, 4, 10)
        c.drawRect(6f, 22f, 58f, 38f, p)
        // Long clawed shadow fingers
        c.drawRect(0f, 18f, 12f, 23f, p)
        c.drawRect(0f, 27f, 12f, 31f, p)
        c.drawRect(0f, 36f, 12f, 41f, p)
        return bmp
    }

    private fun makePainting(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        c.drawColor(Color.rgb(58, 42, 30))
        p.color = Color.rgb(34, 38, 52)
        c.drawRect(8f, 8f, 56f, 56f, p)
        // Spooky stylized tree/house silhouette
        p.color = Color.rgb(92, 98, 118)
        c.drawCircle(42f, 22f, 7f, p)
        p.color = Color.rgb(16, 18, 26)
        c.drawRect(14f, 40f, 50f, 56f, p)
        c.drawRect(22f, 26f, 28f, 48f, p)
        return bmp
    }

    private fun makeBookshelf(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        val rng = Random(707)
        c.drawColor(Color.rgb(36, 24, 18))
        for (row in 0..3) {
            val y = row * 16f
            p.color = Color.rgb(74, 52, 36)
            c.drawRect(0f, y + 13f, 64f, y + 16f, p)
            var x = 2f
            while (x < 60f) {
                val bw = rng.nextInt(4, 8).toFloat()
                val bh = rng.nextInt(9, 13).toFloat()
                p.color = Color.rgb(rng.nextInt(55, 135), rng.nextInt(40, 105), rng.nextInt(40, 115))
                c.drawRect(x, y + 13f - bh, x + bw - 1f, y + 13f, p)
                x += bw
            }
        }
        return bmp
    }

    private fun makeSoftFabric(size: Int, a: Int, b: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (y in 0 until size) {
            for (x in 0 until size) {
                bmp.setPixel(x, y, if ((x / 4 + y / 4) % 2 == 0) a else b)
            }
        }
        return bmp
    }

    private fun shiftColor(c: Int, delta: Int): Int = Color.rgb(
        (Color.red(c) + delta).coerceIn(0, 255),
        (Color.green(c) + delta).coerceIn(0, 255),
        (Color.blue(c) + delta).coerceIn(0, 255)
    )
}
