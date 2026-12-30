package com.zorenkonte.tibeepost.fish

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

class FishMotion private constructor(private var random: CountedRandom) {
    enum class State { RISING, SWIMMING, HOMING, DIVING, GONE }

    var state = State.RISING
        private set
    var x = 0f
        private set
    var y = 0f
        private set
    var heading = 0f
        private set
    var time = 0f
        private set

    var tailBeat = 0f
        private set

    private var stay = 0f
    private var homeX = 0f
    private var homeLean = 0f
    private var speed = 0f
    private var turn = 0f
    private var spin = 1
    private var bend = 90f
    private var hold = 0f
    private var nearEdge = false
    private var weave = 0f
    private var wave = 0f
    private val trailX = FloatArray(TRAIL)
    private val trailY = FloatArray(TRAIL)

    constructor(visit: FishVisit, seed: Long) : this(CountedRandom(seed)) {
        x = (visit.across + 0.5f) * ROOM
        y = ROOM + 4
        heading = -HALF_PI + visit.lean.coerceIn(-FishVisit.MAX_LEAN, FishVisit.MAX_LEAN)
        speed = LEAP
        stay = visit.staySeconds
        homeX = random.between(110f, 370f)
        val off = ROOM / 2 - homeX
        homeLean = off.sign * min(0.2f, (abs(off) + 27) / 460)
        for (i in 0 until TRAIL) {
            trailX[i] = x - cos(heading) * i * STEP
            trailY[i] = y - sin(heading) * i * STEP
        }
    }

    private fun copy() = FishMotion(random.copy()).also {
        it.state = state
        it.x = x
        it.y = y
        it.heading = heading
        it.time = time
        it.tailBeat = tailBeat
        it.stay = stay
        it.homeX = homeX
        it.homeLean = homeLean
        it.speed = speed
        it.turn = turn
        it.spin = spin
        it.bend = bend
        it.hold = hold
        it.nearEdge = nearEdge
        it.weave = weave
        it.wave = wave
        trailX.copyInto(it.trailX)
        trailY.copyInto(it.trailY)
    }

    data class Exit(val inSeconds: Float, val lean: Float, val across: Float)

    fun exit(): Exit {
        val ahead = copy()
        while (!ahead.hasLeft() && ahead.time - time < MAX_LOOKAHEAD_S) ahead.step()
        return Exit(ahead.time - time, wrap(HALF_PI - ahead.heading), ahead.x / ROOM - 0.5f)
    }

    fun hasLeft() = state == State.GONE || (state == State.DIVING && y > ROOM)

    fun goHome() {
        stay = 0f
    }

    fun step() {
        val dt = STEP_S
        time += dt
        when (state) {
            State.RISING -> {
                speed += (CRUISE - speed) * min(1f, dt * 1.6f)
                turn = 0f
                if (y < ROOM - RISE) change(State.SWIMMING)
            }
            State.SWIMMING -> swim(dt)
            State.HOMING -> {
                val gateX = homeX - tan(homeLean) * GATE
                seek(gateX, ROOM - GATE, CRUISE * 1.15f, dt)
                if (hypot(gateX - x, ROOM - GATE - y) < 40) change(State.DIVING)
            }
            State.DIVING -> {
                if (y < ROOM) seek(homeX, ROOM + 20, LEAP, dt) else turn = 0f
                if (trailY[TRAIL - 1] > ROOM + 30) change(State.GONE)
            }
            State.GONE -> return
        }

        heading = wrap(heading + turn * dt)
        val sway = if (state != State.SWIMMING) 0f else if (bend < 60) WEAVE * 0.45f else WEAVE
        weave += (sway - weave) * min(1f, dt * 7)
        wave = (wave + dt * speed * TWO_PI / WAVE) % TWO_PI
        val course = heading + weave * sin(wave)
        x += cos(course) * speed * dt
        y += sin(course) * speed * dt
        tailBeat += dt * (6 + speed * 0.03f)
        drag()
    }

    private fun change(next: State) {
        state = next
        hold = 0f
    }

    private fun swim(dt: Float) {
        val outwards = (x < EDGE && cos(heading) < 0) || (x > ROOM - EDGE && cos(heading) > 0) ||
            (y < EDGE && sin(heading) < 0) || (y > ROOM - EDGE && sin(heading) > 0)
        hold -= dt
        if (outwards) {
            if (!nearEdge) {
                spin = inward()
                bend = random.between(37f, 48f)
            }
            hold = random.between(0.05f, 0.25f)
        } else if (hold < 0) {
            nextBend()
        }
        nearEdge = outwards
        val want = CRUISE + 110 * sin(time * 8.3f) + 75 * sin(time * 2.1f + 1)
        speed += (want - speed) * min(1f, dt * 7)
        val room = min(min(x, ROOM - x), min(y, ROOM - y))
        val radius = if (outwards && room < 74) 31f else bend
        turn += (spin * speed / radius - turn) * min(1f, dt * (if (outwards) 16 else 11))
        if (time > stay) change(State.HOMING)
    }

    private fun nextBend() {
        val pick = random.next()
        val farOut = abs(x - ROOM / 2) > ROOM * 0.3f || abs(y - ROOM / 2) > ROOM * 0.2f
        if (farOut) spin = inward() else if (random.next() < 0.65f) spin = -spin
        when {
            pick < 0.5f -> {
                bend = random.between(260f, 700f)
                hold = random.between(0.35f, 0.9f)
            }
            pick < 0.75f -> {
                bend = random.between(75f, 130f)
                hold = random.between(0.3f, 0.7f)
            }
            else -> {
                bend = random.between(37f, 48f)
                hold = random.between(0.3f, 0.75f)
            }
        }
    }

    private fun inward() = if (wrap(atan2(ROOM / 2 - y, ROOM / 2 - x) - heading) < 0) -1 else 1

    private fun seek(toX: Float, toY: Float, fast: Float, dt: Float) {
        val off = wrap(atan2(toY - y, toX - x) - heading)
        speed += (250 + (fast - 250) * max(0f, cos(off)) - speed) * min(1f, dt * 5)
        val limit = speed / 34
        turn += ((off * 9).coerceIn(-limit, limit) - turn) * min(1f, dt * 14)
    }

    private fun drag() {
        trailX[0] = x
        trailY[0] = y
        for (i in 1 until TRAIL) {
            val dx = trailX[i] - trailX[i - 1]
            val dy = trailY[i] - trailY[i - 1]
            val length = hypot(dx, dy)
            if (length <= STEP) continue
            trailX[i] = trailX[i - 1] + dx / length * STEP
            trailY[i] = trailY[i - 1] + dy / length * STEP
        }
    }

    fun bodyX(back: Float) = along(trailX, back)
    fun bodyY(back: Float) = along(trailY, back)

    private fun along(trail: FloatArray, back: Float): Float {
        val at = (back / STEP).coerceIn(0f, TRAIL - 1.001f)
        val i = at.toInt()
        return trail[i] + (trail[i + 1] - trail[i]) * (at - i)
    }

    private class CountedRandom(private val seed: Long, private var used: Int = 0) {
        private val source = Random(seed).also { source -> repeat(used) { source.nextFloat() } }
        fun next(): Float {
            used++
            return source.nextFloat()
        }
        fun between(low: Float, high: Float) = low + (high - low) * next()
        fun copy() = CountedRandom(seed, used)
    }

    companion object {
        const val STEP_S = 1 / 120f
        const val LENGTH = 154f
        const val ROOM = 480f
        private const val TRAIL = 82
        private const val STEP = 2f
        private const val CRUISE = 345f
        private const val LEAP = 520f
        private const val RISE = 230f
        private const val EDGE = 116f
        private const val GATE = 210f
        private const val WEAVE = 0.42f
        private const val WAVE = 185f
        private const val MAX_LOOKAHEAD_S = 700f
        private const val HALF_PI = (PI / 2).toFloat()
        private const val TWO_PI = (PI * 2).toFloat()

        fun wrap(angle: Float): Float {
            var a = angle
            while (a > PI) a -= TWO_PI
            while (a < -PI) a += TWO_PI
            return a
        }
    }
}
