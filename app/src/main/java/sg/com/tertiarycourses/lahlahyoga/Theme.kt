package sg.com.tertiarycourses.lahlahyoga

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** The user's theme choice. Light is the default. */
enum class Appearance(val title: String) { LIGHT("Light"), DARK("Dark"), SYSTEM("System") }

/** LahLah Ember, the look the LahLah apps share. Mirrors Theme.swift in the iOS app. */
object Theme {
    /** Set by MainActivity from the user's choice; Compose state, so every screen follows it. */
    var dark by mutableStateOf(false)

    private fun pick(light: Long, night: Long) = Color(if (dark) night else light)

    val background get() = pick(0xFFF3F1EB, 0xFF1C1B19)
    val card get() = pick(0xFFFFFFFF, 0xFF2D2B28)
    val hairline get() = pick(0xFFE4E0D6, 0xFF45423D)
    val selected get() = pick(0xFFFBE3D7, 0xFF5A3420)
    val ink get() = pick(0xFF1C1B19, 0xFFF3F1EB)
    val mutedInk get() = pick(0xFF6B6961, 0xFFB3AFA5)
    /** The brand ember, for fills, with [onEmber] on top. The same in light and dark. */
    val ember = Color(0xFFE8743B)
    val onEmber = Color(0xFF1C1B19)
    /** Ember for text, icons and controls: deeper in light, so it stays readable when small. */
    val accent get() = pick(0xFFB24A18, 0xFFF2935F)
    val onAccent get() = pick(0xFFFFFFFF, 0xFF1C1B19)
    val glow = Color(0xFFFFC53D)
    val figure get() = if (dark) FigurePalette.dark else FigurePalette.light
}
