package sg.com.tertiarycourses.lahlahyoga

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

@Composable
fun FlowsScreen(library: Library, onOpen: (Flow) -> Unit) {
    val now = rememberNow()
    val tablet = LocalConfiguration.current.screenWidthDp >= 600
    LazyVerticalGrid(
        GridCells.Adaptive(if (tablet) 360.dp else 320.dp), Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { BrandHeader() }
        items(library.flows, key = { it.id }) { flow ->
            Row(
                Modifier.fillMaxWidth().card().clickable { onOpen(flow) }.padding(12.dp).clearAndSetSemantics {
                    contentDescription = "${flow.name}, ${flow.subtitle}, ${flow.minutes} minutes, ${flow.level.title}"
                },
                Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
            ) {
                FlowPreview(flow, now, if (tablet) Modifier.size(170.dp, 220.dp) else Modifier.size(126.dp, 116.dp))
                Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
                    Text(flow.name, color = Theme.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    FlowFacts(flow, false)
                }
                Box(Modifier.size(44.dp).clip(CircleShape).background(Theme.ember), Alignment.Center) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Theme.onEmber)
                }
            }
        }
    }
}

@Composable
private fun FlowFacts(flow: Flow, poses: Boolean) =
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(Icons.Outlined.Timer, null, Modifier.size(18.dp), tint = Theme.mutedInk)
        Text("${flow.minutes} min", Modifier.padding(end = 6.dp), Theme.mutedInk, 15.sp, fontWeight = FontWeight.Medium)
        if (poses) Text("${flow.steps.size} poses", Modifier.padding(end = 6.dp), Theme.mutedInk, 15.sp, fontWeight = FontWeight.Medium)
        Pips(flow.level)
    }

/** The flow as a picture board: every pose in order, with its time. */
@Composable
fun FlowScreen(flow: Flow, onBack: () -> Unit, onStart: () -> Unit) {
    val now = rememberNow()
    val tablet = LocalConfiguration.current.screenWidthDp >= 600
    Column(Modifier.fillMaxSize().background(Theme.background).statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        TopBar(flow.name, onBack)
        LazyVerticalGrid(
            GridCells.Adaptive(if (tablet) 160.dp else 100.dp), Modifier.weight(1f).widthIn(max = 820.dp),
            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth().card().padding(16.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                    FlowPreview(flow, now, Modifier.fillMaxWidth().height(if (tablet) 380.dp else 230.dp))
                    FlowFacts(flow, true)
                }
            }
            itemsIndexed(flow.steps) { i, step ->
                Column(
                    Modifier.fillMaxWidth().card().padding(10.dp)
                        .clearAndSetSemantics { contentDescription = "${i + 1}. ${step.title}, ${step.seconds} seconds" },
                    Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally,
                ) {
                    StepFigure(flow.motion.steps[i], Modifier.fillMaxWidth().height(if (tablet) 130.dp else 82.dp))
                    Text(step.title.replace("-", "-\u200B"), Modifier.heightIn(min = 34.dp), Theme.ink, 13.sp, fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center, lineHeight = 16.sp, maxLines = 2)
                    Text(formatTime(step.seconds), color = Theme.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        EmberButton("Start", Icons.Filled.PlayArrow,
            Modifier.widthIn(max = 520.dp).navigationBarsPadding().padding(16.dp, 8.dp), onClick = onStart)
    }
}

/** Guided session: the figure moves into each pose, holds it and breathes with you until the time is up. */
@Composable
fun SessionScreen(flow: Flow, startAt: Double = 0.0, tree: Motion, onClose: () -> Unit) {
    // Changes at every frame, so only drawing code reads it directly; the rest goes through derived values.
    val state = remember { mutableStateOf(Session(flow).advance(startAt)) }
    val index by remember { derivedStateOf { state.value.index } }
    val running by remember { derivedStateOf { state.value.running } }
    val finished by remember { derivedStateOf { state.value.finished } }
    val remaining by remember { derivedStateOf { state.value.remaining } }
    val glide = remember { Glide() }
    val still = LocalContext.current.reducesMotion()
    val view = LocalView.current
    // The user is on the mat, not touching the phone: keep the demo visible.
    DisposableEffect(finished) {
        view.keepScreenOn = !finished
        onDispose { view.keepScreenOn = false }
    }
    OnFrame(running && !finished) { state.value = state.value.advance(it); glide.advance(it) }
    // Next and Previous move the figure over from where it is, and carry on playing.
    fun jump(change: (Session) -> Session) {
        glide.start(glide.apply(state.value.frame).pose)
        state.value = change(state.value).copy(running = true)
    }

    Box(Modifier.fillMaxSize().background(Theme.background).statusBarsPadding().navigationBarsPadding(), Alignment.TopCenter) {
        val frame = Modifier.widthIn(max = 720.dp).fillMaxSize().padding(16.dp)
        if (finished) {
            val now = rememberNow()
            Column(frame, Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
                Spacer(Modifier.weight(1f))
                LoopingFigure(tree, now, Modifier.fillMaxWidth().height(300.dp))
                Text("Session complete", color = Theme.ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("${flow.steps.size} poses · ${flow.minutes} min", color = Theme.mutedInk, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                EmberButton("Done", onClick = onClose)
            }
        } else Column(frame, Arrangement.spacedBy(14.dp)) {
            val step = flow.steps[index]
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.padding(end = 6.dp)) { RoundButton(Icons.Filled.Close, "End session", 44.dp, Theme.card, onClick = onClose) }
                flow.steps.indices.forEach { i ->
                    val done = Theme.ember
                    Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(Theme.hairline).drawBehind {
                        val part = if (i < index) 1f else if (i == index) state.value.progress.toFloat() else 0f
                        drawRect(done, size = size.copy(width = size.width * part))
                    })
                }
            }
            Column(
                Modifier.fillMaxWidth().weight(1f).card().padding(16.dp)
                    .clearAndSetSemantics { contentDescription = step.pose.steps.joinToString(" ") },
                Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
            ) {
                Figure(flow.motion.stage, Modifier.weight(1f).fillMaxWidth(), showsPath = true) {
                    if (still) state.value.movement.finalFrame else glide.apply(state.value.frame)
                }
                val cue by remember { derivedStateOf {
                    val session = state.value
                    when {
                        session.held <= 0 && !still -> session.movement.keys[session.frame.index].cue
                        // The figure's chest rises for half a breath and falls for the other half.
                        (max(0.0, session.held) / Motion.BREATH_TIME + 0.25) % 1 < 0.5 -> "Breathe in"
                        else -> "Breathe out"
                    }
                } }
                Text(cue, color = Theme.accent, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(step.title, color = Theme.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(formatTime(remaining), color = Theme.ink, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                }
                flow.steps.getOrNull(index + 1)?.let {
                    Column(Modifier.clearAndSetSemantics { contentDescription = "Next: ${it.title}" },
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        StepFigure(flow.motion.steps[index + 1], Modifier.size(84.dp, 62.dp), showsMat = false)
                        Text("Next", color = Theme.mutedInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                RoundButton(Icons.Filled.FastRewind, "Previous pose", 60.dp, Theme.card, iconSize = 28.dp) { jump { it.back() } }
                RoundButton(if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (running) "Pause" else "Resume",
                    76.dp, Theme.ember, Theme.onEmber, 38.dp) { state.value = state.value.let { it.copy(running = !it.running) } }
                RoundButton(Icons.Filled.FastForward, "Next pose", 60.dp, Theme.card, iconSize = 28.dp) { jump { it.skip() } }
            }
        }
    }
}
