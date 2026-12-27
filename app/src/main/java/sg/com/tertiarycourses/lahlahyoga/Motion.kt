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
 * The yoga demos: a jointed figure moving through a few key poses. Mirrors Motion.swift in the iOS app, and
 * reads the same motions.json (written by the iOS repo's scripts/motion/build_motions.py).
 */
class Motion(
    val id: String,
    val box: DoubleArray,        // minX, minY, maxX, maxY of the whole demo, in figure units
    val top: Boolean,            // seen from above
    val wall: Double?,
    val order: DrawOrder,
    val sides: Boolean,          // practised on both sides
    val feel: List<FeelZone>,
    val keys: List<MotionKey>,
) {
    enum class DrawOrder { SIDE, FRONT, TWIST, OPEN }

    /** Seconds for the key poses to play once, without the way back. */
    val entryTime = keys.withIndex().sumOf { (i, k) -> (if (i == 0) 0.0 else k.move) + k.hold }
    val loopTime = entryTime + RESET_TIME

    /** The time at which key [index] is reached. */
    fun timeOfKey(index: Int): Double {
        var t = 0.0
        keys.forEachIndexed { i, key ->
            if (i > 0) t += key.move
            if (i == index) return t
            t += key.hold
        }
        return 0.0
    }

    /** The figure at [time]. A loop returns to the start; otherwise the last pose is held, breathing. */
    fun frame(time: Double, loops: Boolean = true): MotionFrame {
        var t = max(0.0, time)
        if (loops) t %= loopTime
        for (i in keys.indices) {
            val key = keys[i]
            if (i > 0) {
                if (t < key.move) {
                    val p = t / key.move
                    return MotionFrame(FigurePose.mix(keys[i - 1].figure, key.figure, p, !top), i, p)
                }
                t -= key.move
            }
            val last = i == keys.lastIndex
            if (t < key.hold || (last && !loops)) {
                val pose = if (!last) key.figure
                else key.figure.copy(sl = key.figure.sl * (1 + 0.02 * sin(t * 2 * PI / BREATH_TIME) * min(1.0, t / 0.6)))
                return MotionFrame(pose, i, null)
            }
            t -= key.hold
        }
        return MotionFrame(FigurePose.mix(keys.last().figure, keys[0].figure, min(1.0, t / RESET_TIME), !top), 0, null)
    }

    fun still(index: Int) = MotionFrame(keys[index].figure, index, null)
    val finalFrame get() = still(keys.lastIndex)

    companion object {
        const val RESET_TIME = 1.3
        const val BREATH_TIME = 5.0

        fun parse(json: String): List<Motion> = JSONArray(json).objects().map { o ->
            Motion(
                id = o.getString("id"), box = o.doubles("box"), top = o.getBoolean("top"),
                wall = if (o.isNull("wall")) null else o.getDouble("wall"),
                order = DrawOrder.valueOf(o.getString("order").uppercase()), sides = o.getBoolean("sides"),
                feel = o.getJSONArray("feel").strings().map { FeelZone.valueOf(it.uppercase()) },
                keys = o.getJSONArray("keys").objects().map {
                    MotionKey(it.getString("cue"), it.getDouble("move"), it.getDouble("hold"), FigurePose.parse(it))
                },
            )
        }
    }
}

class MotionKey(val cue: String, val move: Double, val hold: Double, val figure: FigurePose)

/** [moving] runs 0…1 while the figure moves into key [index]. */
class MotionFrame(val pose: FigurePose, val index: Int, val moving: Double?)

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
 * The figure's controls: hips, spine and head angles, and targets for hands and feet. Angles are degrees from
 * "up", clockwise. `n` is the limb near the viewer, `f` the far one.
 */
data class FigurePose(
    val p: Pt, val s1: Double, val s2: Double, val sl: Double, val h: Double, val yaw: Double,
    val hipTurn: Double, val chestTurn: Double,
    val hn: Pt, val hf: Pt, val en: Double, val ef: Double, val gn: Double, val gf: Double,
    val an: Pt, val af: Pt, val kn: Double, val kf: Double, val fn: Double, val ff: Double, val fl: Double,
    val arcN: Double, val arcF: Double,   // how far each hand swings out on the way here, round the shoulder
) {
    companion object {
        fun parse(o: JSONObject): FigurePose {
            fun pt(k: String) = o.doubles(k).let { Pt(it[0], it[1]) }
            val s = o.doubles("s"); val t = o.doubles("t")
            return FigurePose(
                pt("p"), s[0], s[1], o.getDouble("sl"), o.getDouble("h"), o.getDouble("yaw"), t[0], t[1],
                pt("hn"), pt("hf"), o.getDouble("en"), o.getDouble("ef"), o.getDouble("gn"), o.getDouble("gf"),
                pt("an"), pt("af"), o.getDouble("kn"), o.getDouble("kf"), o.getDouble("fn"), o.getDouble("ff"),
                o.getDouble("fl"), o.doubles("arc")[0], o.doubles("arc")[1],
            )
        }

        fun mix(a: FigurePose, b: FigurePose, time: Double, steps: Boolean): FigurePose {
            val e = time * time * time * (time * (time * 6 - 15) + 10)
            fun v(x: Double, y: Double) = x + (y - x) * e
            fun pt(x: Pt, y: Pt) = Pt(v(x.x, y.x), v(x.y, y.y))
            fun angle(x: Double, y: Double) = x + (y - x).IEEErem(360.0) * e
            // A foot that travels along the floor is lifted a little, like a real step.
            fun foot(x: Pt, y: Pt): Pt {
                val r = pt(x, y)
                return if (steps && x.y < 14 && y.y < 14) r.copy(y = r.y + min(9.0, abs(y.x - x.x) * 0.16) * sin(PI * e)) else r
            }
            fun hand(x: Pt, y: Pt, arc: Double) = pt(x, y).let { it.copy(x = it.x + arc * sin(PI * e)) }
            return FigurePose(
                pt(a.p, b.p), angle(a.s1, b.s1), angle(a.s2, b.s2), v(a.sl, b.sl), angle(a.h, b.h), v(a.yaw, b.yaw),
                v(a.hipTurn, b.hipTurn), v(a.chestTurn, b.chestTurn),
                hand(a.hn, b.hn, b.arcN), hand(a.hf, b.hf, b.arcF), v(a.en, b.en), v(a.ef, b.ef), angle(a.gn, b.gn), angle(a.gf, b.gf),
                foot(a.an, b.an), foot(a.af, b.af), v(a.kn, b.kn), v(a.kf, b.kf), angle(a.fn, b.fn), angle(a.ff, b.ff),
                v(a.fl, b.fl), b.arcN, b.arcF,
            )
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
