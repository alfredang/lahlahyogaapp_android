package sg.com.tertiarycourses.lahlahyoga

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PosesScreen(library: Library, grid: LazyGridState, onOpen: (Pose) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var stance by rememberSaveable { mutableStateOf<Stance?>(null) }
    val now = rememberNow()
    val shown = library.poses.filter {
        (stance == null || it.stance == stance) &&
            (query.isBlank() || it.name.contains(query.trim(), true) || it.sanskrit.contains(query.trim(), true))
    }
    LazyVerticalGrid(
        GridCells.Adaptive(160.dp), Modifier.fillMaxSize().statusBarsPadding(), grid,
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { BrandHeader() }
        item(span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Search poses", color = Theme.mutedInk) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = Theme.mutedInk) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Filled.Close, "Clear search", tint = Theme.mutedInk) }
                },
                shape = RoundedCornerShape(14.dp), colors = fieldColors(),
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                FilterFigure("All", library.pose("seated_twist").motion, stance == null) { stance = null }
                Stance.entries.forEach { item ->
                    FilterFigure(item.title, library.pose(item.example).motion, stance == item) {
                        stance = if (stance == item) null else item
                    }
                }
            }
        }
        if (shown.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                StillFigure(library.pose("child").motion, Modifier.fillMaxWidth().height(120.dp))
                Text("No pose found", color = Theme.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text("Show all poses", color = Theme.accent, fontSize = 16.sp,
                    modifier = Modifier.clickable { query = ""; stance = null }.padding(12.dp))
            }
        }
        itemsIndexed(shown, key = { _, p -> p.id }) { i, pose ->
            Column(
                Modifier.card().clickable { onOpen(pose) }.padding(12.dp)
                    .clearAndSetSemantics { contentDescription = "${pose.name}, ${pose.level.title}" },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.fillMaxWidth(), Alignment.TopEnd) {
                    LoopingFigure(pose.motion, now, Modifier.fillMaxWidth().height(138.dp), offset = i * 2.7)
                    Pips(pose.level)
                }
                Text(pose.name, color = Theme.ink, fontSize = 14.sp, letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Theme.ink, unfocusedTextColor = Theme.ink, cursorColor = Theme.accent,
    focusedBorderColor = Theme.accent, unfocusedBorderColor = Theme.hairline,
    focusedContainerColor = Theme.card, unfocusedContainerColor = Theme.card,
)

/** A group of poses, chosen by picture. */
@Composable
private fun FilterFigure(title: String, motion: Motion, on: Boolean, onClick: () -> Unit) = Column(
    Modifier.widthIn(min = 76.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 4.dp)
        .semantics { selected = on },
    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
) {
    StillFigure(motion, Modifier.size(58.dp, 46.dp), showsMat = false)
    Text(title, color = if (on) Theme.accent else Theme.ink, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
    Box(Modifier.size(26.dp, 3.dp).clip(CircleShape).background(if (on) Theme.ember else Color.Transparent))
}

/** A pose, shown rather than described: a large demo, its steps as pictures, and where it is felt. */
@Composable
fun PoseScreen(pose: Pose, onBack: () -> Unit) {
    val still = LocalContext.current.reducesMotion()
    val motion = pose.motion
    val clock = remember(pose.id) { DemoClock(!still, if (still) motion.timeOfKey(motion.keys.lastIndex) else 0.0) }
    var mirrored by rememberSaveable(pose.id) { mutableStateOf(false) }
    val now = rememberNow()
    OnFrame(clock.playing) { clock.advance(it) }
    val screen = LocalConfiguration.current
    val wide = screen.screenWidthDp >= 840 && screen.screenWidthDp > screen.screenHeightDp
    val tablet = screen.screenWidthDp >= 600
    // The demo takes whatever a tablet has left over, so the page fills the screen.
    val height = when {
        wide -> (screen.screenHeightDp - 270).coerceAtLeast(300)
        tablet -> (screen.screenHeightDp - 700).coerceAtLeast(350)
        else -> 350
    }

    Column(Modifier.fillMaxSize().background(Theme.background).statusBarsPadding()) {
        TopBar(pose.name, onBack)
        Box(Modifier.verticalScroll(rememberScrollState()).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            if (wide) Row(Modifier.widthIn(max = 1280.dp).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Stage(pose, clock, mirrored, height, { mirrored = !mirrored }, Modifier.weight(1f))
                Column(Modifier.width(360.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Steps(motion, clock, mirrored)
                    Feel(pose, now)
                }
            } else Column(Modifier.widthIn(max = if (tablet) 1000.dp else 640.dp).padding(16.dp, 4.dp, 16.dp, 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Stage(pose, clock, mirrored, height, { mirrored = !mirrored })
                Steps(motion, clock, mirrored)
                Feel(pose, now)
            }
        }
    }
}

@Composable
private fun Stage(pose: Pose, clock: DemoClock, mirrored: Boolean, height: Int, onMirror: () -> Unit, modifier: Modifier = Modifier) {
    val motion = pose.motion
    val index by remember(pose.id) { derivedStateOf { motion.frame(clock.time).index } }
    Column(modifier.fillMaxWidth().card().padding(16.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(pose.sanskrit, Modifier.weight(1f), Theme.mutedInk, 15.sp, FontStyle.Italic)
            Icon(Icons.Outlined.Timer, "Hold for", Modifier.size(18.dp), tint = Theme.ink)
            Text("${pose.hold} s", Modifier.padding(end = 6.dp), Theme.ink, 15.sp, fontWeight = FontWeight.SemiBold)
            Pips(pose.level)
        }
        Figure(motion, Modifier.fillMaxWidth().height(height.dp).semantics {
            contentDescription = "Animated demo of ${pose.name}. " + pose.steps.joinToString(" ")
        }, mirrored, showsPath = true) { motion.frame(clock.time) }
        Text(motion.keys[index].cue, color = Theme.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(26.dp)) {
            Toggle(Icons.Filled.SlowMotionVideo, "Slow motion", clock.slow) { clock.slow = !clock.slow }
            RoundButton(if (clock.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                if (clock.playing) "Pause demo" else "Play demo", 64.dp, Theme.ember, Theme.onEmber, 32.dp) { clock.playing = !clock.playing }
            if (motion.sides) Toggle(Icons.Filled.SwapHoriz, "Other side", mirrored, onMirror)
            else Toggle(Icons.Filled.Replay, "Start again", false) { clock.time = 0.0; clock.playing = true }
        }
    }
}

@Composable
private fun Toggle(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, onClick: () -> Unit) =
    Box(Modifier.semantics { selected = on }) {
        RoundButton(icon, label, 50.dp, if (on) Theme.selected else Theme.background, if (on) Theme.accent else Theme.ink, onClick = onClick)
    }

/** The steps as pictures; tapping one jumps the demo there. */
@Composable
private fun Steps(motion: Motion, clock: DemoClock, mirrored: Boolean) {
    val current by remember(motion.id) { derivedStateOf { motion.frame(clock.time).index } }
    val shape = RoundedCornerShape(14.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        motion.keys.forEachIndexed { i, key ->
            val on = i == current
            Column(
                Modifier.weight(1f).clip(shape).clickable { clock.time = motion.timeOfKey(i) }
                    .clearAndSetSemantics { contentDescription = "Step ${i + 1}: ${key.cue}"; selected = on },
                Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
            ) {
                StillFigure(motion, Modifier.fillMaxWidth().clip(shape).background(Theme.card)
                    .border(if (on) 2.5.dp else 1.dp, if (on) Theme.ember else Theme.hairline, shape).padding(6.dp).height(84.dp), i, mirrored)
                Text(key.cue, Modifier.heightIn(min = 36.dp), if (on) Theme.accent else Theme.ink, 13.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 17.sp)
            }
        }
    }
}

@Composable
private fun Feel(pose: Pose, now: androidx.compose.runtime.DoubleState) = Row(
    Modifier.fillMaxWidth().card().padding(16.dp).clearAndSetSemantics {
        contentDescription = "Feel it in: ${pose.motion.feel.joinToString { it.title }}. Benefits: ${pose.benefits.joinToString()}"
    },
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    FeelFigure(pose.motion, now, Modifier.weight(1f).height(170.dp))
    Column(Modifier.width(130.dp), Arrangement.spacedBy(8.dp)) {
        Text("Feel it here", color = Theme.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        pose.motion.feel.forEach {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Theme.glow))
                Text(it.title, color = Theme.ink, fontSize = 15.sp)
            }
        }
    }
}
