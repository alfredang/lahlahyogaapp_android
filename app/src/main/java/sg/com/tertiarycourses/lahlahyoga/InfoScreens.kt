package sg.com.tertiarycourses.lahlahyoga

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val WHATSAPP_NUMBER = "6588666375"   // +65 8866 6375, Tertiary Infotech
private const val WEBSITE = "https://www.tertiaryinfotech.com"

private fun Context.open(url: String) = runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }.isSuccess

/** Feedback opens WhatsApp (or wa.me in the browser) with the message ready to send. */
@Composable
fun FeedbackScreen() {
    val context = LocalContext.current
    var title by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    Page {
        BrandHeader()
        Text("Tell us how your practice went", color = Theme.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Field(title, { title = it }, "Title")
        Field(message, { message = it }, "Your message", 180)
        EmberButton("Send via WhatsApp", Icons.AutoMirrored.Filled.Send, enabled = title.isNotBlank() || message.isNotBlank()) {
            val body = (if (title.isNotBlank()) "*${title.trim()}*\n" else "") + message.trim()
            failed = !context.open("https://wa.me/$WHATSAPP_NUMBER?text=" + Uri.encode(body))
        }
        if (failed) Text("Couldn’t open WhatsApp on this phone.", color = Theme.mutedInk, fontSize = 14.sp)
    }
}

@Composable
fun AboutScreen(library: Library, appearance: Appearance, onAppearance: (Appearance) -> Unit) {
    val context = LocalContext.current
    val now = rememberNow()
    val version = remember {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        "${info.versionName} (${androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(info)})"
    }
    Page {
        BrandHeader()
        Panel {
            LoopingFigure(library.pose("warrior2").motion, now, Modifier.fillMaxWidth().height(190.dp))
            Text("Watch the pose, then move with it.", Modifier.fillMaxWidth().padding(top = 10.dp), Theme.ink, 17.sp,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
        Panel {
            Text("Theme", color = Theme.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).background(Theme.background).padding(3.dp)) {
                Appearance.entries.forEach {
                    val on = it == appearance
                    Box(
                        Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (on) Theme.selected else Theme.background).clickable { onAppearance(it) }.semantics { selected = on },
                        Alignment.Center,
                    ) { Text(it.title, color = if (on) Theme.accent else Theme.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
        Panel {
            Text("Practise safely", color = Theme.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text("LahLah Yoga is for general wellness and education. Move within your limits and never force a pose. See a " +
                "healthcare professional first if you have an injury or a medical condition.",
                Modifier.padding(top = 6.dp), Theme.mutedInk, 14.sp, lineHeight = 20.sp)
        }
        Panel(0) {
            LinkRow(Icons.Filled.Language, "Tertiary Infotech Academy Pte Ltd") { context.open(WEBSITE) }
            HorizontalDivider(color = Theme.hairline)
            LinkRow(Icons.Filled.Lock, "Privacy Policy") { context.open("https://www.tertiaryinfotech.com/privacy") }
            HorizontalDivider(color = Theme.hairline)
            LinkRow(Icons.Filled.Description, "Terms of Use") { context.open("https://www.tertiaryinfotech.com/terms") }
            HorizontalDivider(color = Theme.hairline)
            Row(Modifier.padding(vertical = 14.dp)) {
                Text("Version", Modifier.weight(1f), Theme.ink, 15.sp)
                Text(version, color = Theme.mutedInk, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) =
    Box(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).statusBarsPadding(), Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 640.dp).padding(16.dp, 8.dp, 16.dp, 20.dp), Arrangement.spacedBy(14.dp), content = content)
    }

@Composable
private fun Panel(vertical: Int = 16, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().card().padding(horizontal = 16.dp, vertical = vertical.dp), content = content)

@Composable
private fun LinkRow(icon: ImageVector, text: String, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
) {
    Icon(icon, null, tint = Theme.accent)
    Text(text, color = Theme.accent, fontSize = 15.sp)
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, minHeight: Int = 0) = OutlinedTextField(
    value, onChange, Modifier.fillMaxWidth().heightIn(min = minHeight.dp),
    placeholder = { Text(label, color = Theme.mutedInk) }, singleLine = minHeight == 0,
    shape = RoundedCornerShape(14.dp), colors = fieldColors(),
)
