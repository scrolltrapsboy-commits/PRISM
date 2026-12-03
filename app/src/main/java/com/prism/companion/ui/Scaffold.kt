package com.prism.companion.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.prism.companion.designsystem.*
import com.prism.companion.navigation.Nav
import com.prism.companion.navigation.Routes
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

private data class DockItem(val route: String, val label: String, val icon: ImageVector)

private val dockItems = listOf(
    DockItem(Routes.HOME, "Home", PIcon.Home),
    DockItem(Routes.FACE_STUDIO, "Faces", PIcon.Watch),
    DockItem(Routes.BOOT_STUDIO, "Studio", PIcon.Studio),
    DockItem(Routes.DEVICE_INFO, "Device", PIcon.Device),
    DockItem(Routes.PROFILE, "Settings", PIcon.Settings),
)

@Composable
fun NavDock(current: String, nav: Nav, showPrismStudio: Boolean = false, modifier: Modifier = Modifier) {
    val c = Prism.colors
    Row(
        modifier.widthIn(max = Space.MaxContentWidth).fillMaxWidth().padding(horizontal = Space.Lg).glass(PrismShapes.Full).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        (if (showPrismStudio) dockItems else dockItems.filterNot { it.route == Routes.BOOT_STUDIO }).forEach { item ->
            val sel = item.route == current
            val bg by animateColorAsState(if (sel) c.primary else androidx.compose.ui.graphics.Color.Transparent, tween(Motion.StateMs, easing = Motion.StateEasing), label = "dock")
            val fg = if (sel) c.onPrimary else c.onSurfaceVariant
            Column(
                Modifier.weight(1f).clip(PrismShapes.Full).background(bg).clickable(role = Role.Tab) { if (!sel) nav.tab(item.route) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PIconView(item.icon, fg, 20.dp)
                Text(item.label, color = fg, style = PrismType.LabelSm, maxLines = 1)
            }
        }
    }
}

/**
 * Standard screen frame: edge-to-edge, status-bar aware, scrollable, width-capped for tablets,
 * IME-aware, with an optional floating dock and header.
 */
@Composable
fun PrismScreen(
    title: String?,
    nav: Nav,
    modifier: Modifier = Modifier,
    route: String? = null,
    showBack: Boolean = true,
    trailing: @Composable (() -> Unit)? = null,
    subtitle: String? = null,
    showPrismStudio: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Prism.colors
    val dock = route != null && route in Routes.tabs
    Box(modifier.fillMaxSize().background(c.background)) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScrollCompat(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = Space.MaxContentWidth).fillMaxWidth().padding(horizontal = Space.PageMargin),
                verticalArrangement = Arrangement.spacedBy(Space.Lg),
            ) {
                if (title != null) {
                    Row(Modifier.fillMaxWidth().padding(top = Space.Md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.Md)) {
                        if (showBack) RoundIconButton(PIcon.Back, "Back", { nav.back() })
                        Column(Modifier.weight(1f)) {
                            PText(title, PrismType.HeadlineMd)
                            if (subtitle != null) PText(subtitle, PrismType.LabelMd, c.onSurfaceVariant)
                        }
                        trailing?.invoke()
                    }
                }
                content()
                Spacer(Modifier.height(if (dock) 112.dp else Space.Section))
                Spacer(Modifier.navigationBarsPadding())
            }
        }
        if (dock) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(bottom = Space.Md), contentAlignment = Alignment.Center) {
                NavDock(route!!, nav, showPrismStudio)
            }
        }
    }
}

@Composable
private fun Modifier.verticalScrollCompat(): Modifier = this.verticalScroll(rememberScrollState())

/** Ticks the phone clock for local previews; seconds are enabled only on request. */
@Composable
fun rememberNow(tickSeconds: Boolean = false): State<Date> {
    val s = remember { mutableStateOf(Date()) }
    LaunchedEffect(tickSeconds) {
        val interval = if (tickSeconds) 1_000L else 20_000L
        while (true) { s.value = Date(); delay(interval) }
    }
    return s
}

fun Date.hhmm(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(this)
fun Date.dayLine(): String = SimpleDateFormat("EEE · MMM dd", Locale.getDefault()).format(this).uppercase()
fun formatTime(ms: Long?): String = if (ms == null) "—" else SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(ms))

@Composable
fun DemoBadge(demo: Boolean) { if (demo) StatusPill("Demo data", Tone.Warning) }

@Composable
fun Dot(color: androidx.compose.ui.graphics.Color, size: Int = 8) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(color))
}
