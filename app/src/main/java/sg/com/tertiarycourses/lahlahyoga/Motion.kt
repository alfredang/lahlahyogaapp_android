package sg.com.tertiarycourses.lahlahyoga

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.IEEErem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The yoga demos and flows: a jointed figure moving through key poses. Mirrors Motion.swift in the iOS app, and
 * reads the same motions.json (written by the iOS repo's scripts/motion/build_motions.py).
 *
 * One key of a movement: the figure travels into it along a sampled curve, then may rest there.
 */
class MotionKey(
    val cue: String,
    val move: Double,                    // seconds to get here from the key before
    val hold: Double,                    // seconds of rest
    val order: DrawOrder,
    private val end: DoubleArray,        // the figure once it is here
    private val n: Int,                  // samples on the way
    private val path: Array<DoubleArray?>,   // per channel, when it changes on the way; one extra sample at each end
) {
    enum class DrawOrder { SIDE, FRONT, TWIST, OPEN }

    val figure = FigurePose(end)

    /** The figure on its way here, at [p] from 0 to 1. */
    fun figure(p: Double): FigurePose {
        if (n <= 0 || p >= 1) return figure
        val x = max(0.0, p) * n
        val i = min(x.toInt(), n - 1)
        val f = x - i
        val c = end.copyOf()
        for (channel in path.indices) {
            val v = path[channel] ?: continue
            // Catmull-Rom through the samples: no corners in the movement.
            val a = v[i]; val b = v[i + 1]; val d = v[i + 2]; val e = v[i + 3]
            c[channel] = b + 0.5 * f * (d - a + f * (2 * a - 5 * b + 4 * d - e + f * (3 * (b - d) + e - a)))
        }
        return FigurePose(c)
    }

    companion object {
        fun parse(o: JSONObject): MotionKey {
            val path = arrayOfNulls<DoubleArray>(FigurePose.CHANNELS)
            val columns = o.getJSONObject("path")
            for (k in columns.keys()) path[k.toInt()] = columns.doubles(k)
            return MotionKey(o.getString("cue"), o.getDouble("move"), o.getDouble("hold"),
                DrawOrder.valueOf(o.getString("order").uppercase()), o.doubles("end"), o.getInt("n"), path)
        }
    }
}

/** What the figure stands on, and how much of it is in the picture. */
class Stage(
    val box: DoubleArray,                // minX, minY, maxX, maxY in figure units
    val wall: Double?,                   // x of a wall, when one is used
)

/** One yoga demo. */
class Motion(
    val id: String,
    val stage: Stage,
    val sides: Boolean,                  // practised on both sides
    val feel: List<FeelZone>,
    val keys: List<MotionKey>,
) {
    /** Seconds for the key poses to play once, without the way back. */
    val entryTime = keys.sumOf { it.move + it.hold }
    val loopTime = entryTime + keys.sumOf { it.move } / RETURN_SPEED

    /** The time at which key [index] is reached. */
    fun timeOfKey(index: Int) = keys.take(index).sumOf { it.move + it.hold } + keys[index].move

    /** The figure at [time]. A loop goes back the way it came; otherwise the last pose is held, breathing. */
    fun frame(time: Double, loops: Boolean = true): MotionFrame {
        var t = max(0.0, time)
        if (loops) t %= loopTime
        if (!loops || t < entryTime) return MotionFrame.play(keys, t, if (loops) entryTime else Double.POSITIVE_INFINITY)
        t = (t - entryTime) * RETURN_SPEED
        for (key in keys.asReversed()) {
            if (t < key.move) return MotionFrame(key.figure(1 - t / key.move), 0, key.order)
            t -= key.move
        }
        return still(0)
    }

    fun still(index: Int) = MotionFrame(keys[index].figure, index, keys[index].order)
    val finalFrame get() = still(keys.lastIndex)

    companion object {
        /** The way back retraces the way in, a little quicker. */
        const val RETURN_SPEED = 1.35
        const val BREATH_TIME = 5.0
    }
}

/** A whole flow as one unbroken movement. Each step starts from where the step before it ended. */
class FlowMotion(val id: String, val stage: Stage, val steps: List<Step>) {
    class Step(
        val pose: String,
        val other: Boolean,              // on the other side of the body
        val stage: Stage,                // around the finished pose, for its picture
        val keys: List<MotionKey>,
    ) {
        /** Seconds to move into the pose. */
        val entryTime = keys.sumOf { it.move } + keys.dropLast(1).sumOf { it.hold }
        val finalFrame get() = MotionFrame(keys.last().figure, keys.lastIndex, keys.last().order)

        /** The figure [time] seconds into a step that lasts [length] seconds. */
        fun frame(time: Double, length: Double) = MotionFrame.play(keys, max(0.0, time), length)
    }

    /** Ends in the figure it starts with, so a preview can go round without a break. */
    val seamless = steps.first().keys.first().figure.c.zip(steps.last().finalFrame.pose.c).all { (a, b) -> abs(a - b) < 1 }

    /** The flow without the long holds, for previews. */
    val previewTime = steps.sumOf { it.entryTime + PREVIEW_HOLD }

    fun preview(time: Double): MotionFrame {
        var t = max(0.0, time) % previewTime
        for (step in steps) {
            val length = step.entryTime + PREVIEW_HOLD
            if (t < length) return step.frame(t, length)
            t -= length
        }
        return steps[0].finalFrame
    }

    companion object { const val PREVIEW_HOLD = 1.1 }
}

/** The content of motions.json. */
class Motions(json: String) {
    val demos: List<Motion>
    val flows: List<FlowMotion>

    init {
        fun JSONObject.wall() = if (isNull("wall")) null else getDouble("wall")
        fun JSONObject.keyList() = getJSONArray("keys").objects().map(MotionKey::parse)
        val root = JSONObject(json)
        demos = root.getJSONArray("demos").objects().map { o ->
            Motion(o.getString("id"), Stage(o.doubles("box"), o.wall()), o.getBoolean("sides"),
                o.getJSONArray("feel").strings().map { FeelZone.valueOf(it.uppercase()) }, o.keyList())
        }
        flows = root.getJSONArray("flows").objects().map { o ->
            FlowMotion(o.getString("id"), Stage(o.doubles("box"), o.wall()), o.getJSONArray("steps").objects().map {
                FlowMotion.Step(it.getString("pose"), it.getBoolean("other"), Stage(it.doubles("box"), o.wall()), it.keyList())
            })
        }
    }
}

/** [index] is the key being shown or moved into; [moving] runs 0…1 on the way into [key]. */
class MotionFrame(
    val pose: FigurePose, val index: Int, val order: MotionKey.DrawOrder, val moving: Double? = null, val key: MotionKey? = null,
) {
    companion object {
        /** Plays keys once and holds the last one, breathing, until [length]. */
        fun play(keys: List<MotionKey>, time: Double, length: Double): MotionFrame {
            var t = time
            var start = 0.0
            for (i in keys.indices) {
                val key = keys[i]
                if (t < key.move) {
                    val p = t / key.move
                    return MotionFrame(key.figure(p), i, if (p < 0.5 && i > 0) keys[i - 1].order else key.order, p, key)
                }
                t -= key.move
                start += key.move
                val last = i == keys.lastIndex
                if (t < key.hold || last) return MotionFrame(key.figure.breathing(t, if (last) length - start else key.hold), i, key.order)
                t -= key.hold
                start += key.hold
            }
            return MotionFrame(keys[0].figure, 0, keys[0].order)
        }
    }
}

/** Where a pose is felt; drawn as a warm glow on the figure. */
enum class FeelZone(val title: String) {
    QUADS("Thighs"), HAMSTRINGS("Hamstrings"), CALVES("Calves"), GLUTES("Glutes"), HIPS("Hips"), CORE("Core"),
    CHEST("Chest"), SHOULDERS("Shoulders"), SIDE("Side body"), CALM("Whole body"), INNER_THIGH("Inner thighs"),
    LOWER_BACK("Lower back"), UPPER_BACK("Upper back"),
}

data class Pt(val x: Double, val y: Double) {
    operator fun plus(o: Pt) = Pt(x + o.x, y + o.y)
    operator fun minus(o: Pt) = Pt(x - o.x, y - o.y)
    operator fun times(k: Double) = Pt(x * k, y * k)
    val length get() = hypot(x, y)
}

fun direction(degrees: Double) = Pt(sin(degrees * PI / 180), cos(degrees * PI / 180))
fun across(degrees: Double) = Pt(cos(degrees * PI / 180), -sin(degrees * PI / 180))

/**
 * The figure's controls, as the row of numbers in motions.json (`CH` in the iOS repo's motion_engine.py). Angles are
 * degrees from "up", clockwise. `n` is the limb near the viewer, `f` the far one.
 */
class FigurePose(val c: DoubleArray) {
    val p get() = Pt(c[0], c[1])         // centre of the hips
    val s1 get() = c[2]                  // lower and upper spine angles
    val s2 get() = c[3]
    val sl get() = c[4]                  // spine length factor (breath, leaning towards the viewer)
    val h get() = c[5]                   // head angle
    val yaw get() = c[6]                 // 1 looks right, 0 at the viewer, -1 left
    val hipTurn get() = c[7]             // how far hips and shoulders face the viewer
    val chestTurn get() = c[8]
    val hn get() = Pt(c[9], c[10])
    val hf get() = Pt(c[11], c[12])
    val en get() = c[13]
    val ef get() = c[14]
    val gn get() = c[15]                 // hand angles
    val gf get() = c[16]
    val an get() = Pt(c[17], c[18])
    val af get() = Pt(c[19], c[20])
    val kn get() = c[21]
    val kf get() = c[22]
    val fn get() = c[23]                 // foot angles
    val ff get() = c[24]
    val fl get() = c[25]                 // foot length factor
    val tilt get() = c[26]               // 0 seen from the side, 1 from above
    val wall get() = c[27]               // how visible the wall is

    /** The chest rises and falls; the breath fades in after arriving and out before leaving. */
    fun breathing(t: Double, rest: Double): FigurePose {
        if (rest <= 1.5) return this
        val strength = min(1.0, min(t / 1.2, max(0.0, rest - t) / 1.2))
        val breath = sin(t * 2 * PI / Motion.BREATH_TIME) * strength
        val q = c.copyOf()
        q[4] *= 1 + 0.02 * breath
        q[5] -= 1.2 * breath * yaw
        return FigurePose(q)
    }

    companion object {
        const val CHANNELS = 28
        private val ANGLES = setOf(2, 3, 5, 15, 16, 23, 24)

        /** Part of the way from one figure to another, for jumps the user asks for. */
        fun mix(a: FigurePose, b: FigurePose, p: Double): FigurePose {
            val e = p * p * (3 - 2 * p)
            return FigurePose(DoubleArray(CHANNELS) { i ->
                val d = b.c[i] - a.c[i]
                a.c[i] + (if (i in ANGLES) d.IEEErem(360.0) else d) * e
            })
        }
    }
}

/** Solved joint positions, in figure units (y up). */
class Skeleton(q: FigurePose) {
    class Limb(val root: Pt, val joint: Pt, val end: Pt, val tip: Pt)

    val pelvis = q.p
    val mid = pelvis + direction(q.s1) * (24.0 * q.sl)
    val chest = mid + direction(q.s2) * (26.0 * q.sl)
    val head = chest + direction(q.h) * 19.0
    private val hips = across(q.s1) * (8.0 * q.hipTurn)
    private val shoulders = across(q.s2) * (15.0 * q.chestTurn)
    val legN = limb(pelvis + hips, q.an, THIGH, SHIN, q.kn, q.fn, 12.0 * q.fl)
    val legF = limb(pelvis - hips, q.af, THIGH, SHIN, q.kf, q.ff, 12.0 * q.fl)
    val armN = limb(chest + shoulders, q.hn, UPPER_ARM, FOREARM, q.en, q.gn, 7.0)
    val armF = limb(chest - shoulders, q.hf, UPPER_ARM, FOREARM, q.ef, q.gf, 7.0)

    /** Two-bone IK: where the knee or elbow goes so the limb reaches [target]. */
    private fun limb(a: Pt, target: Pt, l1: Double, l2: Double, bend: Double, tipAngle: Double, tipLength: Double): Limb {
        val v = target - a
        val dist = max(v.length, 0.001)
        val u = v * (1 / dist)
        val r = min(max(dist, abs(l1 - l2) + 0.01), l1 + l2)
        // Blend towards the straight split as the bend points at the viewer, so nothing jumps.
        val bent = (l1 * l1 - l2 * l2 + r * r) / (2 * r)
        val straight = r * l1 / (l1 + l2)
        val height = sqrt(max(l1 * l1 - bent * bent, 0.0)) * bend
        val along = straight + (bent - straight) * min(1.0, abs(bend))
        val end = a + u * r
        return Limb(a, Pt(a.x + u.x * along - u.y * height, a.y + u.y * along + u.x * height), end,
            end + direction(tipAngle) * tipLength)
    }

    companion object {
        const val HEAD_RADIUS = 10.5
        const val THIGH = 42.0
        const val SHIN = 41.0
        const val UPPER_ARM = 28.0
        const val FOREARM = 27.0
    }
}

fun JSONArray.objects() = List(length()) { getJSONObject(it) }
fun JSONArray.strings() = List(length()) { getString(it) }
fun JSONObject.doubles(key: String) = getJSONArray(key).let { a -> DoubleArray(a.length()) { a.getDouble(it) } }
