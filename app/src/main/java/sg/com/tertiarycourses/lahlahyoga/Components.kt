package sg.com.tertiarycourses.lahlahyoga

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val CardShape = RoundedCornerShape(20.dp)

/** White card with a hairline edge, used for every panel. */
@Composable
fun Modifier.card() = clip(CardShape).background(Theme.card).border(1.dp, Theme.hairline, CardShape)

/** App logo and name at the top of the main screens. */
@Composable
fun BrandHeader(modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().clearAndSetSemantics { heading(); contentDescription = "LahLah Yoga" },
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
) {
    val shape = RoundedCornerShape(11.dp)
    Box(Modifier.size(44.dp).clip(shape).background(Color(0xFFFBF9F4)).border(1.dp, Theme.hairline, shape)) {
        // The launcher picture leaves room for Android's icon mask, which is not needed here.
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(44.dp).scale(1.28f))
    }
    Text("LahLah Yoga", color = Theme.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
}

/** Back button and title for a screen opened from a tab. */
@Composable
fun TopBar(title: String, onBack: () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
) {
    RoundButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", 44.dp, Theme.card, onClick = onBack)
    Text(title, color = Theme.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
}

@Composable
fun RoundButton(
    icon: ImageVector, label: String, size: Dp, fill: Color, tint: Color = Theme.ink, iconSize: Dp = 24.dp, onClick: () -> Unit,
) = Box(
    Modifier.size(size).clip(CircleShape).background(fill).clickable(onClickLabel = label, onClick = onClick),
    contentAlignment = Alignment.Center,
) { Icon(icon, label, Modifier.size(iconSize), tint = tint) }

/** The one filled button style: ember with dark ink. */
@Composable
fun EmberButton(text: String, icon: ImageVector? = null, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) = Row(
    modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp))
        .background(if (enabled) Theme.ember else Theme.hairline).clickable(enabled = enabled, onClick = onClick),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
) {
    val tint = if (enabled) Theme.onEmber else Theme.mutedInk
    if (icon != null) Icon(icon, null, tint = tint)
    Text(text, color = tint, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
}

/** Difficulty as one to three filled dots. */
@Composable
fun Pips(level: Level) = Row(
    Modifier.clearAndSetSemantics { contentDescription = level.title }, horizontalArrangement = Arrangement.spacedBy(3.dp),
) {
    repeat(3) { Box(Modifier.size(7.dp).clip(CircleShape).background(if (it < level.pips) Theme.ember else Theme.hairline)) }
}
