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
import kotlin.math.min
import kotlin.math.sin

/** True when the user turned animations off in the phone's accessibility settings. */
fun Context.reducesMotion() = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/** Runs [onFrame] about 40 times a second with the seconds since the last call, while the screen is visible. */
@Composable
fun OnFrame(active: Boolean = true, onFrame: (Double) -> Unit) {
    LaunchedEffect(active) {
        var last = 0L
        while (active) withFrameNanos { now ->
            if (last == 0L) last = now
            val passed = (now - last) / 1e9
            if (passed >= 1.0 / 45) {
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
    OnFrame(active = !still) { now.doubleValue += it }
    return now
}

/** Playback position of a demo: play, pause, slow motion and jumping to a step. */
@Stable
class DemoClock(playing: Boolean, start: Double) {
    var playing by mutableStateOf(playing)
    var slow by mutableStateOf(false)
    var time by mutableDoubleStateOf(start)

    fun advance(seconds: Double) { if (playing) time += if (slow) seconds / 2 else seconds }
}

/** A drawn figure. [frame] is read while drawing, so an animation repaints without recomposing. */
@Composable
fun Figure(
    motion: Motion, modifier: Modifier = Modifier, mirrored: Boolean = false, showsMat: Boolean = true,
    showsPath: Boolean = false, feel: () -> Double = { 0.0 }, frame: () -> MotionFrame,
) {
    val palette = Theme.figure
    Canvas(modifier) {
        with(FigureRenderer(motion, palette, mirrored, showsMat, showsPath, feel())) { drawFigure(frame()) }
    }
}

/** The finished pose, or one of its steps, drawn once. */
@Composable
fun StillFigure(motion: Motion, modifier: Modifier = Modifier, key: Int = motion.keys.lastIndex, mirrored: Boolean = false,
                showsMat: Boolean = true) =
    Figure(motion, modifier, mirrored, showsMat) { motion.still(key) }

/** A demo that plays by itself, for cards. [offset] keeps neighbouring cards out of step. */
@Composable
fun LoopingFigure(motion: Motion, now: DoubleState, modifier: Modifier = Modifier, offset: Double = 0.0) {
    val still = LocalContext.current.reducesMotion()
    Figure(motion, modifier) { if (still) motion.finalFrame else motion.frame(now.doubleValue + offset) }
}

/** The finished pose with a pulsing glow where it is felt. */
@Composable
fun FeelFigure(motion: Motion, now: DoubleState, modifier: Modifier = Modifier) =
    Figure(motion, modifier, feel = { 0.72 + 0.28 * sin(now.doubleValue * 2.4) }) { motion.finalFrame }

/** Plays a whole flow in miniature: each pose moves into place, then gives way to the next. */
@Composable
fun FlowPreview(flow: Flow, now: DoubleState, modifier: Modifier = Modifier) {
    val still = LocalContext.current.reducesMotion()
    val palette = Theme.figure
    val card = Theme.card
    Canvas(modifier) {
        val beat = 2.4
        val time = if (still) beat * (flow.steps.size / 2) + 1.2 else now.doubleValue
        val local = time % beat
        val motion = flow.steps[(time / beat).toInt() % flow.steps.size].pose.motion
        val last = motion.keys.lastIndex
        val frame = if (still) motion.finalFrame
            else motion.frame(motion.timeOfKey(last) - motion.keys[last].move + local, loops = false)
        with(FigureRenderer(motion, palette)) { drawFigure(frame) }
        val shown = min(1.0, min(local, beat - local) * 6)
        if (!still && shown < 1) drawRect(card, alpha = (1 - shown).toFloat())
    }
}
