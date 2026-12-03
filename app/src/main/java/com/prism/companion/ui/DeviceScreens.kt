package com.prism.companion.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prism.companion.AppViewModel
import com.prism.companion.notifications.MusicSessionBridge
import com.prism.companion.bluetooth.LinkState
import com.prism.companion.bluetooth.Uuids
import com.prism.companion.bluetooth.WatchDiscovery
import com.prism.companion.capabilities.WatchGeometry
import com.prism.companion.capabilities.WatchShape
import com.prism.companion.capabilities.CapabilityId
import com.prism.companion.capabilities.DeviceProfile
import com.prism.companion.capabilities.SupportLevel
import com.prism.companion.designsystem.*
import com.prism.companion.navigation.Nav
import com.prism.companion.navigation.Routes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PREVIEW_NOTE = "Preview only: these settings are stored on this phone. Nothing is written to the watch because no verified settings protocol exists."

// 11 ─────────────────────────────────────────────────── Watch settings
@Composable
fun WatchSettingsScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    val prismVerified = s.protocolReady && s.profile == DeviceProfile.KAHA_WA37V1_CANDIDATE
    val d by vm.data.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(vm.data.value.int("w_brightness", 75).toFloat()) }
    LaunchedEffect(brightness) { kotlinx.coroutines.delay(300); vm.putSetting("w_brightness", brightness.toInt()) }
    PrismScreen("Watch Settings", nav, showPrismStudio = prismVerified) {
        if (!prismVerified) {
            UnavailableBanner("PRISM watch settings are hidden until a WA37V1 command handshake is verified.")
            return@PrismScreen
        }
        UnavailableBanner(PREVIEW_NOTE)
        SectionLabel("Display & wake")
        GlassCard {
            LabeledSlider("Display brightness", "${brightness.toInt()}%", brightness, 10f..100f) { brightness = it }
            RowDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PText("Screen timeout", PrismType.TitleMd)
                DropdownField(d.setting("w_timeout", "15 sec"), listOf("10 sec", "15 sec", "30 sec", "60 sec"), { vm.putSetting("w_timeout", it) }, Modifier.width(140.dp))
            }
            RowDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PText("Raise-to-wake", PrismType.TitleMd); PrismToggle(d.flag("w_raise", true), { vm.putSetting("w_raise", it) })
            }
        }
        SectionLabel("Haptics & focus")
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PText("Vibration intensity", PrismType.TitleMd)
                DropdownField(d.setting("w_vib", "Balanced"), listOf("Gentle", "Balanced", "Strong"), { vm.putSetting("w_vib", it) }, Modifier.width(140.dp))
            }
            RowDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { PText("Sound alerts", PrismType.TitleMd); PText("Not supported on WA37V1", PrismType.LabelMd, c.onSurfaceVariant) }
            RowDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PText("Do not disturb", PrismType.TitleMd); PrismToggle(d.flag("w_dnd", false), { vm.putSetting("w_dnd", it) })
            }
        }
        SectionLabel("Date, time & language")
        GlassCard(padding = 0.dp) {
            ListRow(null, "Date & time", "This phone's clock is used in previews; the watch clock is not changed")
            RowDivider()
            ListRow(null, "Language", "English")
        }
        GlassCard(padding = 0.dp) {
            ListRow(PIcon.Battery, "Battery & device info", onClick = { nav.go(Routes.DEVICE_INFO) })
            RowDivider()
            ListRow(PIcon.Restart, "Forget watch on this phone", "Cannot reset or unpair the watch itself from this app", onClick = { confirm = true })
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Forget this watch?", style = PrismType.TitleLg) },
        text = { Text("This disconnects and removes the saved watch from this phone. The watch itself is not reset. To fully unpair, also remove it in Android Bluetooth settings.", style = PrismType.BodyMd) },
        confirmButton = { TextButton({ vm.forgetWatch(); confirm = false }) { Text("Forget") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } },
    )
}

// 12 ─────────────────────────────────────────────────── Notifications centre
@Composable
fun NotificationsScreen(vm: AppViewModel, nav: Nav) {
    val ctx = LocalContext.current
    val c = Prism.colors
    val d by vm.data.collectAsStateWithLifecycle()
    val s by vm.bleState.collectAsStateWithLifecycle()
    val notificationAccess = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
    val deliveryReady = notificationAccess && s.protocolReady
    fun row(key: String, icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String? = null, def: Boolean = true): @Composable () -> Unit = {
        ListRow(icon, title, sub) { PrismToggle(d.flag(key, def), { vm.putSetting(key, it) }) }
    }
    PrismScreen("Notifications Centre", nav, trailing = { StatusPill(if (deliveryReady) "Ready" else if (notificationAccess) "Watch offline" else "Permission needed", if (deliveryReady) Tone.Success else Tone.Warning) }) {
        if (!notificationAccess) UnavailableBanner("Notification access is off. Enable it below to let PRISM read notifications from the apps you select.")
        else if (!s.protocolReady) UnavailableBanner("Notification access is enabled. Connect your verified WA37V1 watch to forward selected alerts over Bluetooth.")
        else UnavailableBanner("Selected supported app notifications are forwarded directly over the verified Bluetooth link. Nothing is uploaded to a server.")
        if (s.protocolReady) {
        SectionLabel("System channels")
        GlassCard(padding = 0.dp) {
            row("n_calls", PIcon.Call, "Incoming calls")(); RowDivider()
            row("n_sms", PIcon.Sms, "SMS messages")()
        }
        SectionLabel("Supported apps")
        GlassCard(padding = 0.dp) {
            row("n_wa", PIcon.Chat, "WhatsApp")(); RowDivider()
            row("n_instagram", PIcon.Chat, "Instagram")(); RowDivider()
            row("n_messenger", PIcon.Chat, "Messenger")(); RowDivider()
            row("n_telegram", PIcon.Chat, "Telegram")(); RowDivider()
            row("n_facebook", PIcon.Chat, "Facebook")(); RowDivider()
            row("n_snapchat", PIcon.Chat, "Snapchat")(); RowDivider()
            row("n_twitter", PIcon.Chat, "X")(); RowDivider()
            row("n_linkedin", PIcon.Chat, "LinkedIn")(); RowDivider()
            row("n_gmail", PIcon.Mail, "Gmail")(); RowDivider()
            row("n_cal", PIcon.Calendar, "Calendar")(); RowDivider()
            row("n_other", PIcon.Chat, "Other app notifications", "Forward notifications from other apps")()
        }
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PText("Vibration pattern", PrismType.TitleMd)
                DropdownField(d.setting("n_pattern", "Double Pulse"), listOf("Single", "Double Pulse", "Long"), { vm.putSetting("n_pattern", it) }, Modifier.width(150.dp))
            }
            RowDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { PText("Notification sync", PrismType.TitleMd); PText(if (deliveryReady) "Bluetooth ready" else "Waiting", PrismType.LabelMd, c.onSurfaceVariant) }
        }
        }

        GlassCard {
            PText("Notification access", PrismType.TitleMd)
            PText("Android requires you to grant notification access explicitly. Per-app switches above control what is forwarded. Titles and message text travel over Bluetooth to the connected watch; no notification content is uploaded to a server.", PrismType.BodyMd, c.onSurfaceVariant)
            PrismButton(if (notificationAccess) "Manage notification access" else "Enable notification access", { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }, kind = ButtonKind.Secondary)
            if (s.protocolReady) PrismButton("Send test notification", { vm.sendTestNotification() }, kind = ButtonKind.Secondary)
        }
        GlassCard {
            PText("Bluetooth calling", PrismType.TitleMd)
            PText("Phone-call audio uses the watch's separate Bluetooth Calls / Hands-Free profile (Classic Bluetooth), not the BLE notification connection. Pair the watch in Android Bluetooth settings and enable the Calls profile if the watch offers it. Audio, microphone, and answer/reject controls are handled by the watch firmware and Android; this app cannot turn a BLE-only watch into a calling watch.", PrismType.BodyMd, c.onSurfaceVariant)
            PrismButton("Open Bluetooth settings", { ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }, kind = ButtonKind.Secondary)
        }
    }
}

// 13 ─────────────────────────────────────────────────── Health dashboard
@Composable
fun HealthScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val context = LocalContext.current
    val s by vm.bleState.collectAsStateWithLifecycle()
    val d by vm.data.collectAsStateWithLifecycle()
    val caps by vm.dashboardCapabilities.collectAsStateWithLifecycle()
    val hr = vm.heartRate(s, d); val steps = vm.steps(s, d); val kcal = vm.calories(s, d)
    val music by MusicSessionBridge.state.collectAsStateWithLifecycle()
    PrismScreen("Health Dashboard", nav, trailing = { PText("Sports", PrismType.LabelLg, modifier = Modifier.clickable { nav.go(Routes.SPORTS) }.padding(Space.Sm)) }) {
        if (!s.isConnected && !d.demoMode) UnavailableBanner("Connect a smartwatch to build a dashboard from its detected features.")
        if (d.demoMode && !s.isConnected) UnavailableBanner("Demo mode: every value on this screen is sample data, not from a watch.")
        if (caps.any { it.id == CapabilityId.BATTERY }) GlassCard {
            PText("Battery", PrismType.TitleMd)
            PText(vm.battery(s, d).text("%", "—"), PrismType.DisplayLg)
        }
        if (caps.any { it.id == CapabilityId.HEART_RATE }) GlassCard {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm), verticalAlignment = Alignment.CenterVertically) { PIconView(PIcon.Heart, c.onSurface); PText("Heart rate", PrismType.TitleMd) }
            PText(if (hr.value != null) "${hr.value}" else "—", PrismType.DisplayLg)
            PText(when {
                hr.value != null && hr.isDemo -> "bpm · demo"
                hr.value != null -> "bpm · live from watch, ${formatTime(s.heartRateAt)}"
                s.isConnected && s.services.contains(Uuids.HEART_RATE_SERVICE) -> "Heart-rate service present; no reading received yet"
                s.isConnected -> "Not supported by this device"
                else -> "No reading · connect a watch"
            }, PrismType.BodyMd, c.onSurfaceVariant)
        }
        if (caps.any { it.id == CapabilityId.STEPS }) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.Md)) {
            TelemetryTile(PIcon.Walk, "Daily steps", steps.text("", "—"), Modifier.weight(1f), steps.isDemo)
            if (s.liveCalories != null) TelemetryTile(PIcon.Fire, "Active calories", kcal.text("kcal", "—"), Modifier.weight(1f), kcal.isDemo)
        }
        if (caps.any { it.id == CapabilityId.HEART_RATE }) GlassCard {
            PText("Heart-rate history", PrismType.TitleMd)
            PText("Real samples from the connected watch · one sample per minute", PrismType.LabelSm, c.onSurfaceVariant)
            val history = d.heartRateHistory.takeLast(12)
            if (history.isEmpty()) {
                PText("No saved heart-rate history yet. Keep the watch connected while it sends heart-rate measurements.", PrismType.BodyMd, c.onSurfaceVariant)
            } else {
                val minBpm = history.minOf { it.bpm }
                val maxBpm = history.maxOf { it.bpm }
                Row(Modifier.fillMaxWidth().height(104.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
                    history.forEachIndexed { index, sample ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            Box(
                                Modifier.fillMaxWidth().height((24 + 58 * (sample.bpm - minBpm + 1).toFloat() / (maxBpm - minBpm + 1)).dp)
                                    .background(c.primary.copy(alpha = if (index == history.lastIndex) 1f else 0.48f), PrismShapes.Sm)
                            )
                            PText(sample.bpm.toString(), PrismType.LabelSm, c.onSurfaceVariant)
                        }
                    }
                }
                PText("Range: ${minBpm}–${maxBpm} bpm · latest ${history.last().bpm} bpm", PrismType.LabelSm, c.onSurfaceVariant)
            }
        }
        if (caps.any { it.id == CapabilityId.STEPS }) GlassCard {
            PText("Weekly step trend", PrismType.TitleMd)
            if (d.demoMode && !s.isConnected) {
                val data = com.prism.companion.core.DemoData.WEEK_STEPS; val mx = data.max().toFloat()
                Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(Space.Sm), verticalAlignment = Alignment.Bottom) {
                    data.forEachIndexed { i, v ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().height((80 * v / mx).dp).background(if (i == 2) c.primary else c.surfaceHighest, PrismShapes.Sm))
                            PText("MTWTFSS"[i].toString(), PrismType.LabelSm, c.onSurfaceVariant)
                        }
                    }
                }
            } else PText("No step history has been received from this connected watch yet.", PrismType.BodyMd, c.onSurfaceVariant)
        }
        val additionalCaps = caps.filter { it.id !in setOf(CapabilityId.BATTERY, CapabilityId.HEART_RATE, CapabilityId.STEPS) }
        if (additionalCaps.isNotEmpty()) {
            SectionLabel("Other features on this watch")
            GlassCard(padding = 0.dp) {
                additionalCaps.forEachIndexed { index, cap ->
                    if (index > 0) RowDivider()
                    ListRow(null, cap.title, cap.note) { StatusPill("Available", Tone.Success) }
                }
            }
        }
        SectionLabel("Phone music control")
        GlassCard {
            PText(if (music.available) music.title.ifBlank { "Media session connected" } else "No active music player", PrismType.TitleMd)
            if (music.artist.isNotBlank()) PText(music.artist, PrismType.BodyMd, c.onSurfaceVariant)
            PText(
                if (music.available) "Controls the active music app on your phone. Enable PRISM notification access in Notifications Centre if playback is not detected."
                else "Grant PRISM notification access, then start playback in Spotify, YouTube Music or another media app.",
                PrismType.LabelSm, c.onSurfaceVariant
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
                PrismButton("Previous", { MusicSessionBridge.previous() }, Modifier.weight(1f), kind = ButtonKind.Secondary, enabled = music.available)
                PrismButton(if (music.playing) "Pause" else "Play", { MusicSessionBridge.playPause() }, Modifier.weight(1f), enabled = music.available)
                PrismButton("Next", { MusicSessionBridge.next() }, Modifier.weight(1f), kind = ButtonKind.Secondary, enabled = music.available)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
                PrismButton("Volume −", { MusicSessionBridge.volumeDown(context) }, Modifier.weight(1f), kind = ButtonKind.Secondary)
                PrismButton("Volume +", { MusicSessionBridge.volumeUp(context) }, Modifier.weight(1f), kind = ButtonKind.Secondary)
            }
        }
    }
}

// 14 ─────────────────────────────────────────────────── Sports & activity
@Composable
fun SportsScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val d by vm.data.collectAsStateWithLifecycle()
    // The source boAt Crest APK bundles a 119-item multi-device activity catalogue.
    // These names are reference metadata only; sessionType values are not WA37V1 commands.
    val activities = remember {
        listOf(
            "Walking", "Running", "Cycling", "Skipping", "Badminton", "Basketball",
            "Football", "Swimming", "Climbing", "Tennis", "Rugby", "Golf", "Yoga",
            "Dancing", "Baseball", "Elliptical", "Indoor Cycling", "Free Training",
            "Sailing", "Water Polo", "Other Water Sports", "Paddle Boarding",
            "Water Skiing", "Kayaking", "Rafting", "Rowing", "Powerboating",
            "Finswimming", "Diving", "Artistic Swimming", "Snorkeling", "Kitesurfing",
            "Open Water Swim", "Rock Climbing", "Skateboarding", "Roller Skating",
            "Parkour", "ATV", "Paragliding", "Triathlon", "Trail Running", "Kabaddi",
            "Stair Climbing", "Stepper", "Core Training", "Flexibility", "Pilates",
            "Gymnastics", "Stretching", "Strength", "Cross Training", "Aerobics",
            "Physical Training", "Wall Ball", "Dumbbells", "Barbell", "Deadlift",
            "Upper Body", "Sit ups", "Functional Training", "Burpee", "Back",
            "Lower Body", "Abs", "HIIT", "Indoor Walking", "Indoor Running",
            "Weightlifting", "Square Dancing", "Belly Dance", "Ballet", "Zumba",
            "Latin Dance", "Street Dance", "Folk Dance", "Jazz Dance", "Boxing",
            "Wrestling", "Martial Arts", "Tai Chi", "Muay Thai", "Judo", "Taekwondo",
            "Karate", "Kickboxing", "Fencing", "Kendo", "Volleyball", "Softball",
            "Hockey", "Table Tennis", "Cricket", "Handball", "Squash", "Billiards",
            "Shuttlecock", "Beach Soccer", "Beach Volleyball", "Sepak Takraw",
            "Bowling", "Ice Skating", "Curling", "Other Winter Sports", "Snowmobile",
            "Ice Hockey", "Bobsleigh", "Sledding", "Skiing", "Archery", "Darts",
            "Tug of War", "Hula Hoop", "Kite Flying", "Horse Riding", "Frisbee",
            "Fishing", "Equestrian Sports", "Athletics", "Auto Racing"
        )
    }
    var search by remember { mutableStateOf("") }
    val filteredActivities = remember(search) { activities.filter { it.contains(search.trim(), ignoreCase = true) } }
    PrismScreen("Sports & Activity", nav, subtitle = "boAt Crest reference · 119 activities") {
        GlassCard {
            PText("Activity catalogue", PrismType.TitleMd)
            PText("Names are extracted from the supplied boAt Crest APK activity catalogue. Crest supports multiple watch families; this catalogue is not proof that Ultima Prism / WA37V1 can start each mode. PRISM does not send guessed sport commands.", PrismType.BodyMd, c.onSurfaceVariant)
            PText("${activities.size} source catalogue entries · ${filteredActivities.size} shown", PrismType.LabelSm, c.primary)
        }
        PrismTextField(search, { search = it.take(48) }, "Search activities")
        SectionLabel("Activity names · catalogue only")
        GlassCard(padding = 0.dp) {
            if (filteredActivities.isEmpty()) {
                PText("No activities match this search.", PrismType.BodyMd, c.onSurfaceVariant)
            } else filteredActivities.forEachIndexed { i, activity ->
                if (i > 0) RowDivider()
                ListRow(null, activity, "Reference name · WA37V1 control not verified") { StatusPill("Catalogue") }
            }
        }
        SectionLabel("Workout history")
        if (d.demoMode) {
            GlassCard(padding = 0.dp) {
                ListRow(PIcon.Walk, "Morning outdoor walk · demo", "07:15 · 34 min · 148 kcal · 112 bpm avg"); RowDivider()
                ListRow(PIcon.Run, "Evening run · demo", "28 min · 245 kcal"); RowDivider()
                ListRow(PIcon.Bike, "Outdoor cycling · demo", "45 min · 380 kcal · 134 bpm avg")
            }
        } else GlassCard {
            PText("No workout records received. The Crest manual says activity records appear after syncing; PRISM still needs the WA37V1 workout-history protocol before it can import real sessions.", PrismType.BodyMd, c.onSurfaceVariant)
        }
    }
}

// 15 ─────────────────────────────────────────────────── Sync centre
@Composable
fun SyncScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    PrismScreen("Sync Centre", nav, trailing = { PText("Diagnostics", PrismType.LabelLg, modifier = Modifier.clickable { nav.go(Routes.DIAGNOSTICS) }.padding(Space.Sm)) }) {
        GlassCard {
            PText("BLE data link", PrismType.TitleMd)
            PText(s.name ?: "No device", PrismType.MonoMd, c.onSurfaceVariant)
            StatusPill(when (s.link) {
                LinkState.CONNECTED -> "Connected"; LinkState.CONNECTING, LinkState.DISCOVERING -> "Connecting"
                LinkState.RECONNECTING -> "Reconnecting (${s.reconnectAttempt})"; LinkState.FAILED -> "Failed"; else -> "Not connected"
            }, if (s.isConnected) Tone.Success else if (s.link == LinkState.FAILED) Tone.Error else Tone.Neutral)
            s.error?.let { PText(it, PrismType.BodyMd, c.onSurfaceVariant) }
        }
        PrismButton("Synchronize Now", { vm.syncNow() }, icon = PIcon.Sync, enabled = s.isConnected)
        if (!s.isConnected) PrismButton("Reconnect", { s.address?.let { a -> vm.connect(com.prism.companion.bluetooth.ScanDevice(a, s.name, 0, emptySet())) } ?: nav.go(Routes.FIND_WATCH) }, kind = ButtonKind.Secondary)
        if (s.protocolReady) {
        SectionLabel("WA37V1 command controls")
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PText("Nordic UART", PrismType.TitleMd)
                StatusPill(if (s.protocolReady) "Verified" else if (Uuids.NORDIC_UART_SERVICE in s.services) "Handshake pending" else "Not detected", if (s.protocolReady) Tone.Success else Tone.Neutral)
            }
            PText("These controls use the documented WA37V1 command channel. They stay disabled until the watch acknowledges the connection handshake.", PrismType.BodyMd, c.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
                PrismButton("Sync time", { vm.setWatchTime() }, Modifier.weight(1f), icon = PIcon.Sync, enabled = s.protocolReady)
                PrismButton("Vibrate", { vm.vibrateWatch() }, Modifier.weight(1f), icon = PIcon.Bell, enabled = s.protocolReady, kind = ButtonKind.Secondary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
                PrismButton("Start heart rate", { vm.startLiveHeartRate() }, Modifier.weight(1f), enabled = s.protocolReady, kind = ButtonKind.Secondary)
                PrismButton("Start steps", { vm.startLiveSteps() }, Modifier.weight(1f), enabled = s.protocolReady, kind = ButtonKind.Secondary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
                PrismButton("Stop HR", { vm.stopLiveHeartRate() }, Modifier.weight(1f), enabled = s.protocolReady, kind = ButtonKind.Secondary)
                PrismButton("Stop steps", { vm.stopLiveSteps() }, Modifier.weight(1f), enabled = s.protocolReady, kind = ButtonKind.Secondary)
            }
            PrismButton("Send test notification", { vm.sendTestNotification() }, enabled = s.protocolReady, kind = ButtonKind.Secondary)
        }
        }
        SectionLabel("Last data received")
        GlassCard(padding = 0.dp) {
            ListRow(PIcon.Battery, "Battery level", s.battery?.let { "$it% · ${formatTime(s.batteryReadAt)}" } ?: "No value received") { StatusPill(if (s.battery != null) "Verified" else "None", if (s.battery != null) Tone.Success else Tone.Neutral) }
            RowDivider()
            ListRow(PIcon.Heart, "Heart rate", s.heartRate?.let { "$it bpm · ${formatTime(s.heartRateAt)}" } ?: "No value received") { StatusPill(if (s.heartRate != null) "Verified" else "None", if (s.heartRate != null) Tone.Success else Tone.Neutral) }
            RowDivider()
            ListRow(PIcon.Device, "Device information", if (s.infoReadAt != null) formatTime(s.infoReadAt) else "No value received") { StatusPill(if (s.infoReadAt != null) "Verified" else "None", if (s.infoReadAt != null) Tone.Success else Tone.Neutral) }
        }
        PText("Synchronise re-reads battery and device information over standard GATT. Health history, watch-face metadata and settings can't be synchronised: no verified protocol.", PrismType.LabelSm, c.onSurfaceVariant)
    }
}

// Adaptive identity preview: geometry follows detected model hints; unknown shapes stay explicitly unclassified.
@Composable
private fun WatchIdentityPreview(name: String?, manufacturer: String?, model: String?) {
    val c = Prism.colors
    val geometry = remember(name, manufacturer, model) {
        WatchGeometry.infer(listOfNotNull(manufacturer, model).joinToString(" "), name)
    }
    var selectedShape by remember(name, manufacturer, model) { mutableStateOf(geometry.shape) }
    val shape = when (selectedShape) {
        WatchShape.ROUND -> androidx.compose.foundation.shape.CircleShape
        WatchShape.SQUARE -> androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
        WatchShape.RECTANGULAR, WatchShape.UNKNOWN -> androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
    }
    val ratio = when (selectedShape) {
        WatchShape.ROUND, WatchShape.SQUARE, WatchShape.UNKNOWN -> 1f
        WatchShape.RECTANGULAR -> geometry.screenAspectRatio
    }
    val brand = WatchDiscovery.brandHint(name, manufacturer)
    GlassCard {
        PText("Connected watch", PrismType.TitleMd)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.width(176.dp).aspectRatio(ratio)
                    .background(c.onSurface.copy(alpha = 0.92f), shape)
                    .padding(9.dp)
                    .background(c.surface, shape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    PText(brand, PrismType.LabelMd, c.onSurfaceVariant)
                    PText(model ?: name ?: "Smartwatch", PrismType.TitleMd)
                }
            }
        }
        PText(
            when (selectedShape) {
                WatchShape.ROUND -> "Round display"
                WatchShape.SQUARE -> "Square display"
                WatchShape.RECTANGULAR -> "Rectangular display"
                WatchShape.UNKNOWN -> "Display shape not identified"
            } + if (geometry.shape == WatchShape.UNKNOWN) " · choose the correct shape below" else " · model-based suggestion",
            PrismType.LabelSm, c.onSurfaceVariant
        )
        DropdownField(
            selectedShape.name,
            listOf("ROUND", "SQUARE", "RECTANGULAR", "UNKNOWN"),
            { selectedShape = runCatching { WatchShape.valueOf(it) }.getOrDefault(WatchShape.UNKNOWN) },
            Modifier.fillMaxWidth()
        )
    }
}

// 16 ─────────────────────────────────────────────────── Device information
@Composable
fun DeviceInfoScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    val prismVerified = s.protocolReady && s.profile == DeviceProfile.KAHA_WA37V1_CANDIDATE
    val d by vm.data.collectAsStateWithLifecycle()
    val nr = "Not reported"
    PrismScreen("Device Information", nav, route = Routes.DEVICE_INFO, showBack = false, showPrismStudio = prismVerified, subtitle = s.name ?: if (d.demoMode) "Demo device" else "No watch connected") {
        if (d.demoMode) UnavailableBanner("Demo mode: the device is simulated and no fields are read from hardware.")
        if (s.isConnected) WatchIdentityPreview(s.name, s.info.manufacturer, s.info.model)
        GlassCard {
            InfoRow("Watch model", s.info.model ?: nr)
            RowDivider(); InfoRow("Manufacturer", s.info.manufacturer ?: nr)
            RowDivider(); InfoRow("Firmware version", s.info.firmware ?: nr, mono = true)
            RowDivider(); InfoRow("Hardware revision", s.info.hardware ?: nr, mono = true)
            RowDivider(); InfoRow("Software revision", s.info.software ?: nr, mono = true)
            RowDivider(); InfoRow("Bluetooth status", when { s.isConnected -> "Connected (BLE)"; !s.adapterEnabled -> "Bluetooth off"; else -> "Not connected" })
            RowDivider(); InfoRow("Battery", vm.battery(s, d).text("%", nr))
            RowDivider(); InfoRow("Address", s.address ?: "—", mono = true)
            RowDivider(); InfoRow("Detected as", s.profile.label)
        }
        if (!s.isConnected && !d.demoMode) PrismButton("Find your watch", { nav.go(Routes.FIND_WATCH) }, icon = PIcon.Watch)
        if (s.isConnected) PrismButton("Disconnect", { vm.disconnect() }, kind = ButtonKind.Secondary)
        GlassCard(padding = 0.dp) {
            if (prismVerified) {
                ListRow(PIcon.Tune, "Watch settings", onClick = { nav.go(Routes.WATCH_SETTINGS) }); RowDivider()
            }
            if (s.isConnected) {
                ListRow(PIcon.Sync, "Synchronization centre", onClick = { nav.go(Routes.SYNC) }); RowDivider()
            }
            ListRow(PIcon.Diagnostics, "Diagnostics", onClick = { nav.go(Routes.DIAGNOSTICS) })
        }
    }
}

// 17 ─────────────────────────────────────────────────── Firmware & updates
@Composable
fun FirmwareScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    val caps by vm.capabilities.collectAsStateWithLifecycle()
    val prismVerified = s.protocolReady && s.profile == DeviceProfile.KAHA_WA37V1_CANDIDATE
    val cap = caps.first { it.id == CapabilityId.FIRMWARE_UPDATE }
    PrismScreen("Firmware & Updates", nav, showPrismStudio = prismVerified) {
        if (!prismVerified) {
            UnavailableBanner("Firmware controls are hidden until a supported PRISM device is verified.")
            return@PrismScreen
        }
        GlassCard {
            PText("Current build", PrismType.TitleMd)
            PText(s.info.firmware ?: "Unknown", PrismType.HeadlineMd)
            PText(if (s.info.firmware != null) "Reported by the watch (Device Information service). Not cryptographically verified by this app." else "The watch has not reported a firmware revision.", PrismType.BodyMd, c.onSurfaceVariant)
        }
        UnavailableBanner("Firmware updates are unavailable. ${cap.note} This app never flashes firmware.")
        PrismButton("Check for verified updates", { }, enabled = cap.usable)
        SectionLabel("Requirements before any future update support")
        GlassCard {
            PText("An update path would need a documented, signed image format, a verified device handshake, checksum validation and a safe recovery procedure. None of these exist for the WA37V1 in this project.", PrismType.BodyMd, c.onSurfaceVariant)
        }
        SectionLabel("Installed history")
        GlassCard { PText("Not available: the watch doesn't report previous builds.", PrismType.BodyMd, c.onSurfaceVariant) }
    }
}

// 18 ─────────────────────────────────────────────────── Diagnostics
@Composable
fun DiagnosticsScreen(vm: AppViewModel, nav: Nav) {
    val ctx = LocalContext.current
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    val d by vm.data.collectAsStateWithLifecycle()
    val caps by vm.capabilities.collectAsStateWithLifecycle()
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    fun report(): String = buildString {
        appendLine("PRISM Companion diagnostic report")
        appendLine("Link: ${s.link}  Device: ${s.name ?: "-"}  Profile: ${s.profile.label}")
        appendLine("Services:"); s.services.forEach { appendLine("  ${Uuids.describe(it)}") }
        appendLine("Capabilities:"); caps.forEach { appendLine("  ${it.title}: ${it.level.label}") }
        appendLine("Log:"); d.logs.takeLast(60).forEach { appendLine("  [${fmt.format(Date(it.time))}] ${it.level} ${it.message}") }
    }
    PrismScreen("Diagnostics", nav) {
        SectionLabel("Discovered GATT services")
        GlassCard(padding = 0.dp) {
            if (s.services.isEmpty()) ListRow(null, "No services discovered", "Connect to a watch to list its services.")
            s.services.forEachIndexed { i, u -> if (i > 0) RowDivider(); ListRow(null, Uuids.describe(u)) { StatusPill("Present", Tone.Success) } }
        }
        SectionLabel("Capabilities")
        GlassCard(padding = 0.dp) {
            caps.forEachIndexed { i, cap ->
                if (i > 0) RowDivider()
                ListRow(null, cap.title, cap.note) { StatusPill(cap.level.label.let { if (cap.level == SupportLevel.UNSUPPORTED) "Unsupported" else it }, when (cap.level) { SupportLevel.VERIFIED -> Tone.Success; SupportLevel.AVAILABLE -> Tone.Neutral; SupportLevel.UNKNOWN -> Tone.Warning; SupportLevel.UNSUPPORTED -> Tone.Error }) }
            }
        }
        SectionLabel("Event log")
        GlassCard {
            if (d.logs.isEmpty()) PText("No events recorded.", PrismType.BodyMd, c.onSurfaceVariant)
            d.logs.takeLast(40).reversed().forEach { PText("[${fmt.format(Date(it.time))}] ${it.level} ${it.message}", PrismType.MonoSm, c.onSurfaceVariant) }
        }
        PrismButton("Prepare diagnostic report", {
            val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report()).putExtra(Intent.EXTRA_SUBJECT, "PRISM Companion diagnostics")
            ctx.startActivity(Intent.createChooser(i, "Share diagnostic report").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }, icon = PIcon.Share)
        PrismButton("Clear event log", { vm.clearLogs() }, kind = ButtonKind.Secondary)
        PText("Reports contain device identifiers and event text only. They are shared only if you choose an app.", PrismType.LabelSm, c.onSurfaceVariant)
    }
}
