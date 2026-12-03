package com.prism.companion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prism.companion.AppViewModel
import com.prism.companion.capabilities.DeviceProfile
import com.prism.companion.designsystem.*
import com.prism.companion.navigation.Nav
import com.prism.companion.prismos.BootAnimationPreview
import com.prism.companion.prismos.WatchFacePreview

private val pages = listOf("Watch face", "Quick & alerts", "Utilities", "Battery & info", "Apps & settings", "Health & sports")

/**
 * Interactive prototype of the six watch-side PRISM OS reference designs.
 * It runs on the phone. It is NOT firmware on the watch and never talks to it.
 */
@Composable
fun WatchUiPrototypeScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    val d by vm.data.collectAsStateWithLifecycle()
    val prismVerified = s.protocolReady && s.profile == DeviceProfile.KAHA_WA37V1_CANDIDATE
    val now by rememberNow()
    var page by remember { mutableIntStateOf(0) }
    var boot by remember { mutableStateOf(false) }
    val hr = vm.heartRate(s, d).text("bpm", "— bpm"); val bat = vm.battery(s, d).text("%", "—")
    PrismScreen("PRISM OS Watch UI", nav, subtitle = "Prototype · not installed on the watch", showPrismStudio = prismVerified) {
        if (!prismVerified) {
            UnavailableBanner("This PRISM OS prototype is available only after the WA37V1 command handshake is verified.")
            return@PrismScreen
        }
        UnavailableBanner("This is a design prototype rendered on your phone. It does not represent firmware running on the watch. Sample items (weather, alarms, notifications) are placeholders.")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
            pages.forEachIndexed { i, p ->
                val sel = i == page
                Box(Modifier.clip(PrismShapes.Full).background(if (sel) c.primary else c.surfaceContainer).clickable { page = i; boot = false }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    PText(p, PrismType.LabelMd, if (sel) c.onPrimary else c.onSurfaceVariant)
                }
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            WatchBezel(size = 300.dp) {
                AnimatedContent(page to boot, transitionSpec = { fadeIn(tween(Motion.EnterMs)) togetherWith fadeOut(tween(Motion.ExitMs)) }, label = "wpage") { (p, b) ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (b) BootAnimationPreview(vm.bootDraft, vm.bootPlayKey, true, 300.dp)
                        else PageContent(p, hr, bat, now, vm)
                    }
                }
            }
        }
        if (page == 0) PrismButton(if (boot) "Show watch face" else "Play boot animation", { boot = !boot; vm.bootPlayKey++ }, icon = PIcon.Power, kind = ButtonKind.Secondary)
        PText("Heart-rate and battery on these previews come from the connected watch when available.", PrismType.LabelSm, c.onSurfaceVariant, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun PageContent(p: Int, hr: String, bat: String, now: java.util.Date, vm: AppViewModel) {
    val c = Prism.colors
    when (p) {
        0 -> WatchFacePreview(vm.faceDraft, now, hr, bat, 300.dp)
        1 -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Sm)) {
            PText("PRISM OS · SHADE", PrismType.MonoSm, c.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm)) { listOf(PIcon.Bluetooth, PIcon.Dnd, PIcon.Brightness, PIcon.Flashlight, PIcon.Vibration).take(4).forEach { Box(Modifier.size(40.dp).clip(CircleShape).background(c.surfaceContainer), contentAlignment = Alignment.Center) { PIconView(it, c.onSurface) } } }
            PText("Notifications (sample)", PrismType.LabelMd, c.onSurfaceVariant)
            PText("Design review · 11:00", PrismType.BodyMd)
        }
        2 -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Sm)) {
            PIconView(PIcon.Weather, c.onSurface, 36.dp); PText("Weather (sample)", PrismType.LabelMd, c.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Lg)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) { PIconView(PIcon.Alarm); PText("07:00", PrismType.MonoMd) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) { PIconView(PIcon.Timer); PText("05:00", PrismType.MonoMd) }
            }
        }
        3 -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
            PIconView(PIcon.Battery, c.onSurface, 36.dp); PText(bat, PrismType.HeadlineLg)
            PText("PRISM_8E23 · WA37V1", PrismType.MonoSm, c.onSurfaceVariant); PText("KaHa Pte Ltd", PrismType.LabelSm, c.onSurfaceVariant)
        }
        4 -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Sm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm)) { listOf(PIcon.Heart, PIcon.Run, PIcon.Weather).forEach { PIconView(it, c.onSurface, 28.dp) } }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm)) { listOf(PIcon.Watch, PIcon.Timer, PIcon.Bell).forEach { PIconView(it, c.onSurface, 28.dp) } }
            PText("Apps · Settings (preview)", PrismType.LabelSm, c.onSurfaceVariant)
        }
        else -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
            PIconView(PIcon.Heart, c.onSurface, 28.dp); PText(hr, PrismType.HeadlineLg)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Md)) { listOf(PIcon.Walk, PIcon.Run, PIcon.Bike, PIcon.Hike).forEach { PIconView(it, c.onSurfaceVariant, 22.dp) } }
            PText("Sports modes · unverified", PrismType.LabelSm, c.onSurfaceVariant)
        }
    }
}
