/*
 * SPDX-FileCopyrightText: bitDroid
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.driftvane

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Bundle
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * bitDroid easter egg (tap the bitDroid version in About phone a few times).
 *
 * A big switch: tap or flick it, or drag the bit across with your finger. It ticks under your
 * finger and clicks when it lands. Hold it to start "Bit Flip": bits fall toward the switch and
 * you flip it to match each one (1 = on, 0 = off) before it lands. Three misses and it's over.
 */
class DriftVaneEggActivity : Activity() {
    private lateinit var view: BitEggView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        view = BitEggView(this)
        setContentView(view)
    }

    override fun onResume() {
        super.onResume()
        view.running = true
        view.postInvalidateOnAnimation()
    }

    override fun onPause() {
        view.running = false
        view.save()
        super.onPause()
    }
}

private class BitEggView(context: Context) : View(context) {
    var running = false
    private val prefs = context.getSharedPreferences("bitdroid_egg", Context.MODE_PRIVATE)
    private var best = prefs.getInt("best", 0)
    private var flips = prefs.getInt("flips", 0)

    private val ink = Color.rgb(11, 10, 16)
    private val lilac = Color.rgb(234, 221, 255)
    private val teal = Color.rgb(158, 240, 230)
    private val plum = Color.rgb(255, 184, 210)

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    // ---- the switch
    private var on = true
    private var knob = 1f            // 0 = off (left), 1 = on (right), drawn position
    private var knobVel = 0f
    private var dragging = false
    private var lastSide = true
    private val pill = RectF()
    private var pulse = 0f           // flash after a click

    // ---- touch
    private var downX = 0f
    private var downY = 0f
    private var downT = 0L
    private var moved = false
    private var downKnob = 0f
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val holdMs = 650L

    // ---- game
    private var playing = false
    private var over = false
    private var score = 0
    private var lives = 3
    private var speed = 0f
    private var spawnIn = 0f
    private var shake = 0f
    private data class Bit(var x: Float, var y: Float, val one: Boolean, var dead: Boolean = false)
    private val bits = ArrayList<Bit>()
    private data class Spark(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Int)
    private val sparks = ArrayList<Spark>()

    private var lastFrame = 0L
    private var t = 0f

    init {
        isHapticFeedbackEnabled = true
    }

    fun save() {
        prefs.edit().putInt("best", best).putInt("flips", flips).apply()
    }

    private fun tick(type: Int) {
        performHapticFeedback(type, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
    }

    // ------------------------------------------------------------------ layout
    private fun layoutPill() {
        val w = width.toFloat()
        val h = height.toFloat()
        val pw = w * (if (playing) 0.5f else 0.66f)
        val ph = pw / 2f
        val cy = if (playing) h * 0.80f else h * 0.46f
        pill.set(w / 2 - pw / 2, cy - ph / 2, w / 2 + pw / 2, cy + ph / 2)
    }

    // ------------------------------------------------------------------ state changes
    private fun setOn(v: Boolean, fromUser: Boolean = true) {
        if (v == on) return
        on = v
        flips++
        pulse = 1f
        if (fromUser) tick(HapticFeedbackConstants.CONFIRM)
    }

    private fun startGame() {
        playing = true
        over = false
        score = 0
        lives = 3
        speed = height * 0.22f
        spawnIn = 0.6f
        bits.clear()
        sparks.clear()
        tick(HapticFeedbackConstants.LONG_PRESS)
    }

    private fun endGame() {
        over = true
        if (score > best) best = score
        save()
        tick(HapticFeedbackConstants.REJECT)
    }

    private fun burst(x: Float, y: Float, color: Int, n: Int = 18) {
        repeat(n) {
            val a = Random.nextFloat() * 6.283f
            val s = (0.3f + Random.nextFloat()) * width * 0.6f
            sparks += Spark(x, y, kotlin.math.cos(a) * s, sin(a) * s, 1f, color)
        }
    }

    // ------------------------------------------------------------------ touch
    override fun onTouchEvent(e: MotionEvent): Boolean {
        layoutPill()
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.x; downY = e.y; downT = SystemClock.uptimeMillis(); moved = false
                downKnob = knob
                if (over) return true
                dragging = !playing && pill.contains(e.x, e.y)
                lastSide = knob > 0.5f
                if (playing) {
                    // in the game a tap anywhere flips the switch right away
                    setOn(!on)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (abs(e.x - downX) > slop || abs(e.y - downY) > slop) moved = true
                if (dragging && moved) {
                    val travel = pill.width() - pill.height()
                    knob = (downKnob + (e.x - downX) / travel).coerceIn(0f, 1f)
                    knobVel = 0f
                    val side = knob > 0.5f
                    if (side != lastSide) { lastSide = side; tick(HapticFeedbackConstants.SEGMENT_TICK) }
                }
            }
            MotionEvent.ACTION_UP -> {
                if (over) {
                    if (SystemClock.uptimeMillis() - downT > 250) { playing = false; over = false } else startGame()
                    return true
                }
                if (playing) return true
                if (dragging && moved) {
                    // let go: snap to the nearest side (or follow a flick)
                    val target = knob > 0.5f
                    if (target != on) setOn(target) else tick(HapticFeedbackConstants.CLOCK_TICK)
                } else if (!moved && SystemClock.uptimeMillis() - downT < holdMs) {
                    setOn(!on)
                }
                dragging = false
            }
            MotionEvent.ACTION_CANCEL -> dragging = false
        }
        return true
    }

    // ------------------------------------------------------------------ frame
    override fun onDraw(c: Canvas) {
        val now = SystemClock.uptimeMillis()
        val dt = if (lastFrame == 0L) 0.016f else min(0.05f, (now - lastFrame) / 1000f)
        lastFrame = now
        t += dt
        layoutPill()
        val w = width.toFloat()
        val h = height.toFloat()

        // hold to play (toy mode, finger still down on the switch, not moved)
        if (!playing && dragging && !moved && now - downT > holdMs) {
            dragging = false
            startGame()
            layoutPill()
        }

        // knob spring toward its side
        if (!dragging) {
            val target = if (on) 1f else 0f
            knobVel += (target - knob) * 340f * dt
            knobVel *= max(0f, 1f - 18f * dt)
            knob += knobVel * dt
        }
        pulse = max(0f, pulse - dt * 2.5f)
        shake = max(0f, shake - dt * 3f)

        // background: ink + slow glows that brighten when the switch is on
        c.drawColor(ink)
        val k = knob.coerceIn(0f, 1f)
        drawGlow(c, w * (0.2f + 0.04f * sin(t * 0.5f)), h * 0.12f, w * 1.1f, Color.argb((90 + 70 * k).toInt(), 91, 63, 200))
        drawGlow(c, w * (0.85f - 0.04f * sin(t * 0.4f)), h * 0.9f, w * 1.0f, Color.argb((110 + 40 * (1 - k)).toInt(), 15, 92, 99))
        drawGlow(c, w * 0.8f, h * 0.42f, w * 0.7f, Color.argb(80, 90, 35, 70))

        if (playing) drawGame(c, dt, w, h)

        // the switch
        val sx = if (shake > 0f) sin(t * 90f) * shake * w * 0.02f else 0f
        c.save()
        c.translate(sx, 0f)
        val r = pill.height() / 2
        // fill when on
        fill.color = lilac
        fill.alpha = (40 * k + 120 * pulse).toInt().coerceIn(0, 255)
        c.drawRoundRect(pill, r, r, fill)
        stroke.color = Color.WHITE
        stroke.strokeWidth = pill.height() * 0.11f
        c.drawRoundRect(pill, r, r, stroke)
        val kx = pill.left + r + (pill.width() - 2 * r) * k
        val kr = r * 0.62f * (1f + 0.06f * pulse)
        drawGlow(c, kx, pill.centerY(), kr * 3f, Color.argb((120 + 100 * pulse).toInt().coerceIn(0, 255), 201, 184, 255))
        fill.color = Color.WHITE
        fill.alpha = 255
        c.drawCircle(kx, pill.centerY(), kr, fill)
        // 0 / 1 on the knob
        text.textSize = kr * 0.9f
        text.color = Color.rgb(33, 0, 93)
        c.drawText(if (k > 0.5f) "1" else "0", kx, pill.centerY() + text.textSize * 0.36f, text)
        c.restore()

        if (!playing) {
            text.color = Color.WHITE
            text.textSize = w * 0.11f
            c.drawText("bitDroid", w / 2, pill.bottom + w * 0.24f, text)
            text.textSize = w * 0.036f
            text.color = Color.argb(150, 255, 255, 255)
            c.drawText("flick it · drag it · hold it to play", w / 2, pill.bottom + w * 0.33f, text)
            c.drawText("$flips flips" + if (best > 0) " · best Bit Flip $best" else "", w / 2, h - w * 0.12f, text)
        }

        if (running) postInvalidateOnAnimation()
    }

    private fun drawGlow(c: Canvas, x: Float, y: Float, r: Float, color: Int) {
        if (r <= 0f) return
        glowPaint.shader = RadialGradient(x, y, r, color, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r, glowPaint)
    }

    private fun drawGame(c: Canvas, dt: Float, w: Float, h: Float) {
        val br = w * 0.07f
        if (!over) {
            speed += h * 0.012f * dt
            spawnIn -= dt
            if (spawnIn <= 0f) {
                spawnIn = max(0.45f, 1.25f - score * 0.03f)
                bits += Bit(w * (0.25f + Random.nextFloat() * 0.5f), -br, Random.nextBoolean())
            }
        }
        val line = pill.top - br * 0.6f
        val bi = bits.iterator()
        while (bi.hasNext()) {
            val b = bi.next()
            if (!over) b.y += speed * dt
            // ease toward the middle as it gets close, so it lands on the switch
            b.x += (w / 2 - b.x) * min(1f, dt * 2.2f * (b.y / line).coerceIn(0f, 1f))
            if (!b.dead && b.y >= line) {
                b.dead = true
                if (b.one == on) {
                    score++
                    tick(HapticFeedbackConstants.CONFIRM)
                    burst(b.x, b.y, if (b.one) lilac else teal)
                } else {
                    lives--
                    shake = 1f
                    tick(HapticFeedbackConstants.REJECT)
                    burst(b.x, b.y, plum, 10)
                    if (lives <= 0) endGame()
                }
            }
            if (b.dead) { bi.remove(); continue }
            // the bit: filled lilac "1" or outlined teal "0"
            if (b.one) {
                fill.color = lilac; c.drawCircle(b.x, b.y, br, fill)
                text.color = Color.rgb(33, 0, 93)
            } else {
                stroke.color = teal; stroke.strokeWidth = br * 0.22f; c.drawCircle(b.x, b.y, br, stroke)
                text.color = teal
            }
            text.textSize = br * 1.1f
            c.drawText(if (b.one) "1" else "0", b.x, b.y + text.textSize * 0.36f, text)
        }
        // sparks
        val si = sparks.iterator()
        while (si.hasNext()) {
            val s = si.next()
            s.x += s.vx * dt; s.y += s.vy * dt; s.vy += h * 0.8f * dt; s.life -= dt * 1.6f
            if (s.life <= 0f) { si.remove(); continue }
            fill.color = s.color; fill.alpha = (255 * s.life).toInt().coerceIn(0, 255)
            c.drawCircle(s.x, s.y, w * 0.008f * (0.5f + s.life), fill)
        }
        fill.alpha = 255
        // score + lives
        text.color = Color.WHITE
        text.textSize = w * 0.16f
        c.drawText("$score", w / 2, h * 0.16f, text)
        text.textSize = w * 0.035f
        text.color = Color.argb(160, 255, 255, 255)
        c.drawText("match the bit · tap anywhere to flip", w / 2, h * 0.16f + w * 0.07f, text)
        for (i in 0 until 3) {
            fill.color = if (i < lives) plum else Color.argb(50, 255, 255, 255)
            c.drawCircle(w / 2 + (i - 1) * w * 0.05f, h * 0.16f + w * 0.12f, w * 0.012f, fill)
        }
        if (over) {
            fill.color = Color.argb(170, 0, 0, 0)
            c.drawRect(0f, 0f, w, h, fill)
            text.color = Color.WHITE
            text.textSize = w * 0.09f
            c.drawText("Game over", w / 2, h * 0.42f, text)
            text.textSize = w * 0.05f
            c.drawText("$score bits · best $best", w / 2, h * 0.42f + w * 0.1f, text)
            text.textSize = w * 0.038f
            text.color = Color.argb(170, 255, 255, 255)
            c.drawText("tap to play again · hold to go back", w / 2, h * 0.42f + w * 0.2f, text)
        }
    }
}
