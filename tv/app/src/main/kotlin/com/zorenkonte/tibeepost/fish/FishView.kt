package com.zorenkonte.tibeepost.fish

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class FishView(context: Context, private val onEmpty: () -> Unit) : View(context) {

    private class Bubble(var x: Float, var y: Float, val radius: Float, val phase: Float, val life: Float, var age: Float = 0f)
    private class Drop(var x: Float, var y: Float, var vx: Float, var vy: Float, val life: Float, var age: Float = 0f)

    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val bubbles = ArrayList<Bubble>()
    private val drops = ArrayList<Drop>()
    private val random = Random(SystemClock.uptimeMillis())

    private var fish: FishMotion? = null
    private var splashed = false
    private var breath = 0f
    private var last = 0L
    private var owed = 0f

    private var roomAt = 0f
    private var roomWidth = 0f
    private var markX = 0f
    private var markWidth = 0f
    private var markUntil = 0L

    val isIdle get() = last == 0L

    fun enter(motion: FishMotion, x: Float, tankWidth: Float) {
        fish = motion
        roomAt = x
        roomWidth = tankWidth
        splashed = false
        splash(motion.x)
        wake()
    }

    fun mark(x: Float, tankWidth: Float, millis: Long) {
        markX = x
        markWidth = tankWidth
        markUntil = SystemClock.uptimeMillis() + millis
        wake()
    }

    fun unmark() {
        markUntil = 0L
        invalidate()
    }

    private fun wake() {
        if (last == 0L) last = SystemClock.uptimeMillis()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        val passed = min(0.25f, (now - last) / 1000f)
        last = now
        advance(passed)
        val marking = now < markUntil
        if (marking) drawMarker(canvas, now)
        canvas.save()
        val scale = roomWidth * width / FishMotion.ROOM
        canvas.translate(roomAt * width - roomWidth * width / 2, height - roomWidth * width)
        canvas.scale(scale, scale)
        for (b in bubbles) {
            val fade = min(1f, min(b.age * 6, (b.life - b.age) * 2))
            circle(canvas, b.x + sin(b.age * 2.2f + b.phase) * 4, b.y, b.radius, fade)
        }
        for (d in drops) dot(canvas, d.x, d.y, 1.2f + 3.4f * (1 - d.age / d.life))
        fish?.let { drawFish(canvas, it) }
        canvas.restore()
        if (fish != null || marking || bubbles.isNotEmpty() || drops.isNotEmpty()) {
            postInvalidateOnAnimation()
        } else {
            last = 0L
            post(onEmpty)
        }
    }

    private fun advance(passed: Float) {
        fish?.let { motion ->
            owed += passed
            while (owed >= FishMotion.STEP_S) {
                motion.step()
                owed -= FishMotion.STEP_S
            }
            if (!splashed && motion.hasLeft()) {
                splashed = true
                splash(motion.x)
            }
            breath -= passed
            if (breath <= 0 && motion.state != FishMotion.State.GONE) {
                breath = 0.12f + random.nextFloat() * 0.75f
                val back = 10 + random.nextFloat() * 130
                addBubble(motion.bodyX(back), motion.bodyY(back))
            }
            if (motion.state == FishMotion.State.GONE) fish = null
        }
        bubbles.removeAll { b ->
            b.age += passed
            b.y -= (60 + b.radius * 3) * passed
            b.age > b.life || b.y < b.radius
        }
        drops.removeAll { d ->
            d.age += passed
            d.vy += 900 * passed
            d.x += d.vx * passed
            d.y += d.vy * passed
            d.age > d.life
        }
    }

    private fun addBubble(x: Float, y: Float) {
        if (bubbles.size >= 40) return
        bubbles += Bubble(x, y, 4 + random.nextFloat() * 5, random.nextFloat() * 6.28f, 1.6f + random.nextFloat() * 1.6f)
    }

    private fun splash(x: Float) {
        repeat(26) {
            drops += Drop(
                x + (random.nextFloat() - 0.5f) * 44,
                FishMotion.ROOM,
                (random.nextFloat() - 0.5f) * 330,
                -(120 + random.nextFloat() * 330),
                0.5f + random.nextFloat() * 0.6f,
            )
        }
    }

    private fun drawFish(canvas: Canvas, motion: FishMotion) {
        for (shadow in listOf(true, false)) {
            for (i in GLYPHS.indices.reversed()) {
                val glyph = GLYPHS[i]
                val ahead = max(0f, glyph.back - 8)
                val behind = glyph.back + 8
                var angle = atan2(motion.bodyY(ahead) - motion.bodyY(behind), motion.bodyX(ahead) - motion.bodyX(behind))
                val beat = motion.tailBeat - i * 0.75f
                val side = sin(beat) * i * 0.8f
                angle += cos(beat) * i * 0.03f
                val x = motion.bodyX(glyph.back) - sin(angle) * side
                val y = motion.bodyY(glyph.back) + cos(angle) * side
                drawGlyph(canvas, glyph, x, y, angle, shadow)
            }
        }
    }

    private fun drawGlyph(canvas: Canvas, glyph: Glyph, cx: Float, cy: Float, angle: Float, shadow: Boolean) {
        val co = cos(angle) * glyph.size
        val si = sin(angle) * glyph.size
        path.rewind()
        for (line in glyph.strokes) {
            for (k in line.indices step 2) {
                val px = cx + line[k] * co - line[k + 1] * si
                val py = cy + line[k] * si + line[k + 1] * co
                if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
        }
        ink.strokeCap = if (shadow) Paint.Cap.ROUND else Paint.Cap.BUTT
        ink.color = if (shadow) SHADOW else FISH
        ink.strokeWidth = glyph.weight + (if (shadow) 7f else 0f)
        canvas.drawPath(path, ink)
    }

    private fun circle(canvas: Canvas, x: Float, y: Float, radius: Float, fade: Float) {
        ink.color = SHADOW
        ink.alpha = (Color.alpha(SHADOW) * fade).toInt()
        ink.strokeWidth = 7f
        canvas.drawCircle(x, y, radius, ink)
        ink.color = BUBBLE
        ink.alpha = (255 * fade).toInt()
        ink.strokeWidth = 3.2f
        canvas.drawCircle(x, y, radius, ink)
    }

    private fun dot(canvas: Canvas, x: Float, y: Float, radius: Float) {
        ink.style = Paint.Style.FILL
        ink.color = FISH
        canvas.drawCircle(x, y, radius, ink)
        ink.style = Paint.Style.STROKE
    }

    private fun drawMarker(canvas: Canvas, now: Long) {
        val unit = width / 1280f
        val x = markX * width
        val tip = height - (26 + 8 * (1 + sin(now / 1000f * 5))) * unit
        path.rewind()
        path.moveTo(x, tip - 110 * unit)
        path.lineTo(x, tip)
        path.moveTo(x - 34 * unit, tip - 38 * unit)
        path.lineTo(x, tip)
        path.lineTo(x + 34 * unit, tip - 38 * unit)
        path.moveTo(x - markWidth * width / 2 + 5 * unit, height - 8 * unit)
        path.lineTo(x + markWidth * width / 2 - 5 * unit, height - 8 * unit)
        ink.strokeCap = Paint.Cap.ROUND
        ink.color = SHADOW
        ink.strokeWidth = 20 * unit
        canvas.drawPath(path, ink)
        ink.color = MARKER
        ink.strokeWidth = 10 * unit
        canvas.drawPath(path, ink)
    }

    private class Glyph(val back: Float, val size: Float, val weight: Float, vararg val strokes: FloatArray)

    private companion object {
        val FISH = Color.rgb(0, 176, 255)
        val BUBBLE = Color.rgb(0, 144, 255)
        val MARKER = Color.rgb(255, 150, 0)
        val SHADOW = Color.argb(110, 0, 10, 30)

        val RIGHT = floatArrayOf(-0.5f, -0.33f, 0.5f, 0f, -0.5f, 0.33f)
        val LEFT = floatArrayOf(0.5f, -0.33f, -0.5f, 0f, 0.5f, 0.33f)
        val SCALE_ARC = floatArrayOf(
            0.17f, -0.5f, 0.04f, -0.35f, -0.05f, -0.18f, -0.08f, 0f, -0.05f, 0.18f, 0.04f, 0.35f, 0.17f, 0.5f,
        )
        val STAR = Array(3) {
            val a = (PI / 2 + it * PI / 3).toFloat()
            floatArrayOf(-cos(a) / 2, -sin(a) / 2, cos(a) / 2, sin(a) / 2)
        }

        val GLYPHS = arrayOf(
            Glyph(11f, 23f, 10f, RIGHT),
            Glyph(31f, 16f, 7.4f, *STAR),
            Glyph(51f, 40f, 15f, SCALE_ARC),
            Glyph(74f, 40f, 15f, SCALE_ARC),
            Glyph(97f, 39f, 15f, SCALE_ARC),
            Glyph(118f, 22f, 9.6f, LEFT),
            Glyph(138f, 23f, 9.6f, RIGHT),
        )
    }
}
