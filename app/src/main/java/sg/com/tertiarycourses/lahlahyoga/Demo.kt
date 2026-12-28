package sg.com.tertiarycourses.lahlahyoga

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DoubleState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** True when the user turned animations off in the phone's accessibility settings. */
fun Context.reducesMotion() = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/**
 * Runs [onFrame] with the seconds since the last call, while the screen is visible: at every frame the screen shows,
 * or no more often than [every] seconds.
 */
@Composable
fun OnFrame(active: Boolean = true, every: Double = 0.0, onFrame: (Double) -> Unit) {
    LaunchedEffect(active) {
        var last = 0L
        while (active) withFrameNanos { now ->
            if (last == 0L) last = now
            val passed = (now - last) / 1e9
            if (passed > 0 && passed >= every) {
                // After a pause (app in the background) carry on from where it was.
                onFrame(min(passed, 0.5))
                last = now
            }
        }
    }
}

/** One shared running clock for all the looping figures on a screen. */
@Composable
fun rememberNow(): DoubleState {
    val now = remember { mutableDoubleStateOf(1.0) }
    val still = LocalContext.current.reducesMotion()
    OnFrame(active = !still, every = 1.0 / 65) { now.doubleValue += it }
    return now
}

/** Carries the figure over from where it was when the user jumps to another moment. */
@Stable
class Glide {
    private var from by mutableStateOf<FigurePose?>(null)
    private var time by mutableDoubleStateOf(0.0)
    val active get() = from != null

    fun start(pose: FigurePose) { from = pose; time = 0.0 }
    fun advance(seconds: Double) { if (from != null) { time += seconds; if (time >= SECONDS) from = null } }
    fun apply(frame: MotionFrame): MotionFrame {
        val pose = from ?: return frame
        return MotionFrame(FigurePose.mix(pose, frame.pose, min(1.0, time / SECONDS)), frame.index, frame.order)
    }

    companion object { const val SECONDS = 0.9 }
}

/** Playback position of a demo: play, pause, slow motion and jumping to a step. */
@Stable
class DemoClock(private val motion: Motion, private val still: Boolean) {
    var playing by mutableStateOf(!still)
    var slow by mutableStateOf(false)
    private var time by mutableDoubleStateOf(if (still) motion.timeOfKey(motion.keys.lastIndex) else 0.0)
    private val glide = Glide()

    val moving get() = playing || glide.active
    val index get() = motion.frame(time).index
    val frame get() = glide.apply(motion.frame(time))

    fun advance(seconds: Double) {
        if (playing) time += if (slow) seconds / 2 else seconds
        glide.advance(seconds)
    }

    fun restart() { time = 0.0; playing = true }

    /** Moves the figure to one of its steps and stops there to be looked at. */
    fun show(step: Int) {
        if (!still) glide.start(frame.pose)
        playing = false
        time = max(0.0, motion.timeOfKey(step) - 0.001)      // still in this step, not yet on the way to the next
    }
}

/** A drawn figure. [frame] is read while drawing, so an animation repaints without recomposing. */
@Composable
fun Figure(
    stage: Stage, modifier: Modifier = Modifier, mirrored: Boolean = false, showsMat: Boolean = true,
    showsPath: Boolean = false, zones: List<FeelZone> = emptyList(), feel: () -> Double = { 0.0 }, frame: () -> MotionFrame,
) {
    val palette = Theme.figure
    Canvas(modifier) {
        with(FigureRenderer(stage, palette, mirrored, showsMat, showsPath, zones, feel())) { drawFigure(frame()) }
    }
}

/** The finished pose, or one of its steps, drawn once. */
@Composable
fun StillFigure(motion: Motion, modifier: Modifier = Modifier, key: Int = motion.keys.lastIndex, mirrored: Boolean = false,
                showsMat: Boolean = true) =
    Figure(motion.stage, modifier, mirrored, showsMat) { motion.still(key) }

/** One step of a flow, finished: the same figure, facing the same way, as in the flow itself. */
@Composable
fun StepFigure(step: FlowMotion.Step, modifier: Modifier = Modifier, showsMat: Boolean = true) =
    Figure(step.stage, modifier, showsMat = showsMat) { step.finalFrame }

/** A demo that plays by itself, for cards. [offset] keeps neighbouring cards out of step. */
@Composable
fun LoopingFigure(motion: Motion, now: DoubleState, modifier: Modifier = Modifier, offset: Double = 0.0) {
    val still = LocalContext.current.reducesMotion()
    Figure(motion.stage, modifier) { if (still) motion.finalFrame else motion.frame(now.doubleValue + offset) }
}

/** The finished pose with a pulsing glow where it is felt. */
@Composable
fun FeelFigure(motion: Motion, now: DoubleState, modifier: Modifier = Modifier) =
    Figure(motion.stage, modifier, zones = motion.feel, feel = { 0.72 + 0.28 * sin(now.doubleValue * 2.4) }) { motion.finalFrame }

/** Plays a whole flow from start to end as one movement, without the long holds. */
@Composable
fun FlowPreview(flow: Flow, now: DoubleState, modifier: Modifier = Modifier) {
    val motion = flow.motion
    if (LocalContext.current.reducesMotion()) return StepFigure(motion.steps[motion.steps.size / 2], modifier)
    val palette = Theme.figure
    val card = Theme.card
    Canvas(modifier) {
        val time = now.doubleValue % motion.previewTime
        with(FigureRenderer(motion.stage, palette)) { drawFigure(motion.preview(time)) }
        val shown = min(1.0, min(time, motion.previewTime - time) * 2.5)
        if (!motion.seamless && shown < 1) drawRect(card, alpha = (1 - shown).toFloat())
    }
}
