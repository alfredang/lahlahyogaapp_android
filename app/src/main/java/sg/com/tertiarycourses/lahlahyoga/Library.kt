package sg.com.tertiarycourses.lahlahyoga

import android.content.Context
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class Level(val title: String, val pips: Int) { BEGINNER("Beginner", 1), INTERMEDIATE("Intermediate", 2), ADVANCED("Advanced", 3) }

/** The body's relationship to the ground, with the pose that pictures it in the filter row. */
enum class Stance(val title: String, val example: String) {
    STANDING("Standing", "warrior2"), SEATED("Seated", "butterfly"), SUPINE("Supine", "bridge"), PRONE("Prone", "cobra"),
    KNEELING("Kneeling", "cat"), BALANCING("Balancing", "tree"), INVERSION("Inversion", "downdog"),
    RESTORATIVE("Restorative", "child"),
}

class Pose(
    val id: String, val name: String, val sanskrit: String, val stance: Stance, val level: Level,
    val benefits: List<String>, val steps: List<String>, val hold: Int, val motion: Motion,
)

/** [seconds] includes the way into the pose. */
class FlowStep(val pose: Pose, val seconds: Int, val otherSide: Boolean) {
    val title = if (otherSide) "${pose.name}, other side" else pose.name
}

class Flow(val id: String, val name: String, val subtitle: String, val level: Level, val steps: List<FlowStep>,
           /** The whole flow as one movement, step for step (checked by the unit tests). */
           val motion: FlowMotion) {
    val totalSeconds = steps.sumOf { it.seconds }
    val minutes = (totalSeconds / 60.0).roundToInt()
}

/** Poses and flows from assets/library.json (exported from the iOS app) with their demos from motions.json. */
class Library(libraryJson: String, motionsJson: String) {
    val poses: List<Pose>
    val flows: List<Flow>
    private val byId: Map<String, Pose>

    init {
        val root = JSONObject(libraryJson)
        val content = Motions(motionsJson)
        val motions = content.demos.associateBy { it.id }
        val movements = content.flows.associateBy { it.id }
        poses = root.getJSONArray("poses").objects().map { o ->
            Pose(
                o.getString("id"), o.getString("name"), o.getString("sanskrit"),
                Stance.valueOf(o.getString("stance").uppercase()), Level.valueOf(o.getString("difficulty").uppercase()),
                o.getJSONArray("benefits").strings(), o.getJSONArray("steps").strings(), o.getInt("defaultHold"),
                motions.getValue(o.getString("id")),
            )
        }
        byId = poses.associateBy { it.id }
        flows = root.getJSONArray("sequences").objects().map { o ->
            Flow(o.getString("id"), o.getString("name"), o.getString("subtitle"), Level.valueOf(o.getString("level").uppercase()),
                o.getJSONArray("steps").objects().map { FlowStep(pose(it.getString("poseID")), it.getInt("seconds"), it.getBoolean("otherSide")) },
                movements.getValue(o.getString("id")))
        }
    }

    fun pose(id: String) = byId.getValue(id)

    companion object {
        @Volatile private var shared: Library? = null

        fun get(context: Context): Library = shared ?: synchronized(this) {
            shared ?: Library(context.asset("library.json"), context.asset("motions.json")).also { shared = it }
        }

        private fun Context.asset(name: String) = assets.open(name).bufferedReader().use { it.readText() }
    }
}

/** The state of a guided session. Time is added from outside, so it can be tested without waiting. */
data class Session(
    val flow: Flow, val index: Int = 0, val elapsed: Double = 0.0, val running: Boolean = true, val finished: Boolean = false,
) {
    val step get() = flow.steps[index]
    val next get() = flow.steps.getOrNull(index + 1)
    val remaining get() = max(0, ceil(step.seconds - elapsed).toInt())
    val progress get() = min(1.0, elapsed / step.seconds)

    /** The figure now. The flow is one movement, so each step starts from the pose before it. */
    val movement get() = flow.motion.steps[index]
    val frame get() = movement.frame(elapsed, step.seconds.toDouble())
    /** Seconds in the finished pose; negative while still moving into it. */
    val held get() = elapsed - movement.entryTime

    fun advance(seconds: Double): Session {
        if (!running || finished || seconds <= 0) return this
        var s = copy(elapsed = elapsed + seconds)
        while (!s.finished && s.elapsed >= s.step.seconds) {
            val extra = s.elapsed - s.step.seconds
            s = s.skip()
            if (!s.finished) s = s.copy(elapsed = extra)
        }
        return s
    }

    fun skip() = when {
        finished -> this
        next != null -> copy(index = index + 1, elapsed = 0.0)
        else -> copy(elapsed = step.seconds.toDouble(), finished = true)
    }

    /** Back to the start of this pose, or to the pose before when it has only just begun. */
    fun back() = copy(index = if (elapsed < 3 && index > 0) index - 1 else index, elapsed = 0.0)
}

fun formatTime(seconds: Int) = if (seconds >= 60) "%d:%02d".format(seconds / 60, seconds % 60) else "${seconds}s"
