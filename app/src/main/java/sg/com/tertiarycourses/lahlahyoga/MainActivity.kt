package sg.com.tertiarycourses.lahlahyoga

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/** Bottom tabs: Poses, Flows, Feedback, About. A pose, a flow and a running session open over them. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)
        val library = Library.get(this)
        // Extras open a screen directly, for store screenshots.
        val tab = intent.getIntExtra("tab", 0)
        val pose = intent.getStringExtra("pose")?.takeIf { id -> library.poses.any { it.id == id } }
        val flow = intent.getStringExtra("flow")?.takeIf { id -> library.flows.any { it.id == id } }
        val seconds = intent.getIntExtra("play", -1)
        setContent {
            var appearance by remember {
                mutableStateOf(Appearance.entries.firstOrNull { it.name == prefs.getString("appearance", null) } ?: Appearance.LIGHT)
            }
            val night = when (appearance) {
                Appearance.LIGHT -> false
                Appearance.DARK -> true
                Appearance.SYSTEM -> isSystemInDarkTheme()
            }
            Theme.dark = night
            LaunchedEffect(night) { enableEdgeToEdge(barStyle(night), barStyle(night)) }
            MaterialTheme(emberScheme(night)) {
                App(library, tab, pose, flow, seconds, appearance) {
                    appearance = it
                    prefs.edit().putString("appearance", it.name).apply()
                }
            }
        }
    }
}

@Composable
private fun App(
    library: Library, startTab: Int, startPose: String?, startFlow: String?, startSeconds: Int,
    appearance: Appearance, onAppearance: (Appearance) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(startTab) }
    var pose by rememberSaveable { mutableStateOf(startPose) }
    var flow by rememberSaveable { mutableStateOf(startFlow) }
    var playing by rememberSaveable { mutableStateOf(startSeconds >= 0) }
    val grid = rememberLazyGridState()
    val openPose = pose
    val openFlow = flow?.let { id -> library.flows.first { it.id == id } }

    BackHandler(openPose != null || openFlow != null) {
        when { playing -> playing = false; openFlow != null -> flow = null; else -> pose = null }
    }
    when {
        openFlow != null && playing -> SessionScreen(openFlow, startSeconds.coerceAtLeast(0).toDouble(), library.pose("tree").motion) { playing = false }
        openFlow != null -> FlowScreen(openFlow, { flow = null }) { playing = true }
        openPose != null -> PoseScreen(library.pose(openPose)) { pose = null }
        else -> Scaffold(
            containerColor = Theme.background,
            bottomBar = {
                NavigationBar(containerColor = Theme.card) {
                    listOf("Poses" to Icons.Filled.SelfImprovement, "Flows" to Icons.Filled.PlayCircle,
                        "Feedback" to Icons.AutoMirrored.Filled.Chat, "About" to Icons.Filled.Info).forEachIndexed { i, (label, icon) ->
                        NavigationBarItem(
                            selected = tab == i, onClick = { tab = i }, icon = { Icon(icon, null) }, label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Theme.accent, selectedTextColor = Theme.accent, indicatorColor = Theme.selected,
                                unselectedIconColor = Theme.ink, unselectedTextColor = Theme.ink),
                        )
                    }
                }
            },
        ) { inner ->
            Box(Modifier.fillMaxSize().padding(bottom = inner.calculateBottomPadding())) {
                when (tab) {
                    0 -> PosesScreen(library, grid) { pose = it.id }
                    1 -> FlowsScreen(library) { flow = it.id }
                    2 -> FeedbackScreen()
                    else -> AboutScreen(library, appearance, onAppearance)
                }
            }
        }
    }
}

private fun barStyle(dark: Boolean) =
    if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)

private fun emberScheme(night: Boolean) =
    if (night) darkColorScheme(primary = Theme.accent, onPrimary = Theme.onAccent, background = Theme.background,
        onBackground = Theme.ink, surface = Theme.background, onSurface = Theme.ink, onSurfaceVariant = Theme.mutedInk)
    else lightColorScheme(primary = Theme.accent, onPrimary = Theme.onAccent, background = Theme.background,
        onBackground = Theme.ink, surface = Theme.background, onSurface = Theme.ink, onSurfaceVariant = Theme.mutedInk)
