package com.prism.companion.ui

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prism.companion.AppViewModel
import com.prism.companion.bluetooth.BlePermissions
import com.prism.companion.bluetooth.LinkState
import com.prism.companion.designsystem.*
import com.prism.companion.navigation.Nav
import com.prism.companion.navigation.Routes

// 1 ─────────────────────────────────────────────────── Splash
@Composable
fun SplashScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val data by vm.data.collectAsStateWithLifecycle()
    val float by rememberInfiniteTransition(label = "float").animateFloat(
        0f, -8f, infiniteRepeatable(tween(2500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "y")
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val reveal by animateFloatAsState(if (shown) 1f else 0f, tween(900, easing = Motion.EnterEasing), label = "reveal")
    Column(
        Modifier.fillMaxSize().background(c.background).systemBarsPadding().padding(horizontal = Space.PageMargin, vertical = Space.Section),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            PText("PRISM COMPANION · 1.0", PrismType.MonoSm, c.onSurfaceVariant)
            PText("WA37V1", PrismType.MonoSm, c.onSurfaceVariant)
        }
        Column(Modifier.graphicsLayer { alpha = reveal; scaleX = 0.92f + 0.08f * reveal; scaleY = 0.92f + 0.08f * reveal }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Xl)) {
            Box(Modifier.size(176.dp).graphicsLayer { translationY = float * density }, contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxSize().clip(CircleShape).background(c.surfaceLow.copy(alpha = 0.7f)).border(1.dp, c.outlineVariant, CircleShape))
                Box(Modifier.align(Alignment.TopCenter).padding(top = 12.dp, start = 24.dp).size(80.dp, 40.dp).rotate(-18f).clip(CircleShape).background(c.surfaceLowest.copy(alpha = 0.9f)).blur(4.dp))
                PIconView(PIcon.Watch, c.onSurface, 56.dp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
                PText("PRISM OS", PrismType.DisplayLgMobile)
                PText("Optical Liquid Glass Ecosystem", PrismType.BodyMd, c.onSurfaceVariant)
            }
        }
        Column(Modifier.widthIn(max = Space.MaxContentWidth), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Md)) {
            PrismButton("Enter PRISM Companion", { if (data.onboarded) nav.replace(Routes.HOME, Routes.SPLASH) else nav.replace(Routes.WELCOME, Routes.SPLASH) }, trailing = PIcon.Forward)
            PText("Local-first · no account required", PrismType.MonoSm, c.onSurfaceVariant)
        }
    }
}

// 2 ─────────────────────────────────────────────────── Welcome
@Composable
fun WelcomeScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val now by rememberNow()
    PrismScreen(null, nav, showBack = false) {
        Row(Modifier.fillMaxWidth().padding(top = Space.Md), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm), verticalAlignment = Alignment.CenterVertically) { Dot(c.primary, 10); PText("PRISM Companion", PrismType.TitleMd) }
            StatusPill("Step 1 of 4")
        }
        Column(Modifier.fillMaxWidth().padding(vertical = Space.Lg), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Xl)) {
            WatchBezel(size = 224.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PText("PRISM PREVIEW", PrismType.MonoSm, c.onSurfaceVariant)
                    PText(now.hhmm(), PrismType.DisplayLgMobile)
                    PText("Ready to pair", PrismType.LabelSm, c.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    StatusPill("Bluetooth LE", Tone.Success)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Sm)) {
                PText("Precision glass on your wrist.", PrismType.HeadlineLg, align = TextAlign.Center)
                PText("Manage watch faces, craft optical boot animations and read supported health telemetry from your watch.", PrismType.BodyMd, c.onSurfaceVariant, align = TextAlign.Center)
            }
        }
        PrismButton("Connect Your Watch", { nav.go(Routes.PERMISSIONS) }, icon = PIcon.Watch)
        PrismButton("Explore Demo Dashboard", { vm.completeOnboarding(true); nav.replace(Routes.HOME, Routes.SPLASH) }, kind = ButtonKind.Secondary)
        PText("Demo mode shows clearly labelled sample values. It never reads from a watch.", PrismType.LabelSm, c.onSurfaceVariant, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

// 3 ─────────────────────────────────────────────────── Bluetooth permissions
@Composable
fun PermissionsScreen(vm: AppViewModel, nav: Nav) {
    val ctx = LocalContext.current
    val c = Prism.colors
    fun notifOk() = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    var btGranted by remember { mutableStateOf(BlePermissions.granted(ctx)) }
    var notifGranted by remember { mutableStateOf(notifOk()) }
    var askedOnce by remember { mutableStateOf(false) }
    var wantNotif by remember { mutableStateOf(Build.VERSION.SDK_INT >= 33) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        btGranted = BlePermissions.granted(ctx); notifGranted = notifOk(); askedOnce = true
        if (btGranted) { vm.refreshAdapter(); nav.go(Routes.FIND_WATCH) }
    }
    fun request() {
        val list = BlePermissions.required().toMutableList()
        if (wantNotif && Build.VERSION.SDK_INT >= 33 && !notifGranted) list += Manifest.permission.POST_NOTIFICATIONS
        launcher.launch(list.toTypedArray())
    }
    PrismScreen("Device Permissions", nav, subtitle = "Step 2 of 4") {
        PText("PRISM Companion needs these Android permissions to discover and connect to your watch over Bluetooth Low Energy.", PrismType.BodyMd, c.onSurfaceVariant)
        GlassCard {
            ListRow(PIcon.Bluetooth, "Bluetooth access", "Required to connect to the watch. Scanning is declared as never used to derive location.") {
                PrismToggle(btGranted, { if (!btGranted) request() })
            }
            RowDivider()
            ListRow(PIcon.Sensors, "Nearby devices", if (Build.VERSION.SDK_INT >= 31) "Android groups scan and connect under Nearby devices." else "On Android 11 and below, scanning needs the Location permission; location is not stored or used.") {
                PrismToggle(btGranted, { if (!btGranted) request() })
            }
            RowDivider()
            ListRow(PIcon.Bell, "App notifications", if (Build.VERSION.SDK_INT >= 33) "Lets this app show its own alerts." else "Granted by default on this Android version.") {
                PrismToggle(if (Build.VERSION.SDK_INT >= 33) (wantNotif || notifGranted) else true, { wantNotif = it }, enabled = Build.VERSION.SDK_INT >= 33 && !notifGranted)
            }
        }
        UnavailableBanner("Forwarding phone notifications to the watch is not available: no verified transport exists for the WA37V1 yet. Nothing is read or forwarded.")
        if (askedOnce && !btGranted) {
            UnavailableBanner("Bluetooth permission was not granted. You can grant it in system settings.", tone = Tone.Error)
            PrismButton("Open app settings", {
                ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }, kind = ButtonKind.Secondary)
        }
        PrismButton(if (btGranted) "Scan for Watch" else "Grant & Scan for Watch", { if (btGranted) nav.go(Routes.FIND_WATCH) else request() }, trailing = PIcon.Forward)
    }
}

// 4 ─────────────────────────────────────────────────── Find your watch
@Composable
fun FindWatchScreen(vm: AppViewModel, nav: Nav) {
    val ctx = LocalContext.current
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    var pairing by remember { mutableStateOf(false) }
    val enableBt = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.refreshAdapter(); vm.startScan() }
    LaunchedEffect(Unit) { vm.refreshAdapter(); if (BlePermissions.granted(ctx) && vm.bleState.value.adapterEnabled) vm.startScan() }
    DisposableEffect(Unit) { onDispose { vm.stopScan() } }
    LaunchedEffect(s.link, pairing) { if (pairing && s.link == LinkState.CONNECTED) nav.go(Routes.CONNECTED) }

    PrismScreen("Find Your Watch", nav, subtitle = "Step 3 of 4") {
        val scanning = s.link == LinkState.SCANNING
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.Md)) {
                PIconView(if (scanning) PIcon.BluetoothSearching else PIcon.Bluetooth, c.onSurface, 24.dp)
                Column(Modifier.weight(1f)) {
                    PText(if (scanning) "Scanning nearby BLE devices…" else "Scan idle", PrismType.TitleMd)
                    PText("Keep the watch awake and close to the phone.", PrismType.BodyMd, c.onSurfaceVariant)
                }
            }
        }
        if (!BlePermissions.granted(ctx)) {
            UnavailableBanner("Bluetooth permission is required before scanning.", tone = Tone.Error)
            PrismButton("Review permissions", { nav.go(Routes.PERMISSIONS) })
        } else if (!s.adapterPresent) {
            UnavailableBanner("This device has no Bluetooth adapter.", tone = Tone.Error)
        } else if (!s.adapterEnabled) {
            UnavailableBanner("Bluetooth is turned off.", tone = Tone.Error)
            PrismButton("Turn on Bluetooth", { enableBt.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) })
        } else {
            SectionLabel("Nearby devices (${s.scanResults.size} found)")
            if (s.scanResults.isEmpty()) {
                GlassCard { PText(if (scanning) "Looking for devices…" else "No devices found. Make sure the watch is awake and not connected to another phone, then retry.", PrismType.BodyMd, c.onSurfaceVariant) }
            }
            s.scanResults.forEach { d ->
                GlassCard(onClick = { pairing = true; vm.connect(d) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.Md)) {
                        PIconView(PIcon.Watch, c.onSurface, 24.dp)
                        Column(Modifier.weight(1f)) {
                            PText(d.name ?: "Unnamed device", PrismType.TitleMd)
                            PText(d.address, PrismType.MonoSm, c.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            PText("RSSI ${d.rssi} dBm", PrismType.MonoSm, c.onSurfaceVariant)
                            if (d.looksLikePrism) StatusPill("Likely PRISM", Tone.Success)
                        }
                    }
                }
            }
            if (pairing && (s.link == LinkState.CONNECTING || s.link == LinkState.DISCOVERING || s.link == LinkState.RECONNECTING)) {
                GlassCard { PText(if (s.link == LinkState.DISCOVERING) "Discovering services…" else "Connecting…", PrismType.TitleMd) }
            }
            s.error?.let { UnavailableBanner(it, tone = Tone.Error) }
            PrismButton("Retry Scanning", { pairing = false; vm.startScan() }, icon = PIcon.Refresh, kind = ButtonKind.Secondary)
        }
        PText("Identification uses discovered services, not the Bluetooth name. A name alone is not proof of PRISM OS.", PrismType.LabelSm, c.onSurfaceVariant)
    }
}

// 5 ─────────────────────────────────────────────────── Successful connection
@Composable
fun ConnectedScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    val d by vm.data.collectAsStateWithLifecycle()
    PrismScreen(if (s.isConnected) "Connected" else "Not connected", nav, subtitle = "Step 4 of 4") {
        if (s.isConnected) {
            Column(Modifier.fillMaxWidth().padding(vertical = Space.Lg), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Md)) {
                Box(Modifier.size(96.dp).clip(CircleShape).background(c.successContainer).border(1.dp, c.outlineVariant, CircleShape), contentAlignment = Alignment.Center) { PIconView(PIcon.CheckCircle, c.success, 48.dp) }
                PText("${s.name ?: "Device"} connected", PrismType.HeadlineMd, align = TextAlign.Center)
                PText("GATT link established. Values below are read from the device; blanks mean the device has not provided them.", PrismType.BodyMd, c.onSurfaceVariant, align = TextAlign.Center)
            }
            GlassCard {
                InfoRow("Battery", vm.battery(s, d).text("%", "Not reported"))
                RowDivider()
                InfoRow("Model", s.info.model ?: "Not reported")
                RowDivider()
                InfoRow("Firmware", s.info.firmware ?: "Not reported")
                RowDivider()
                InfoRow("Detected as", s.profile.label)
            }
            UnavailableBanner("Connection does not confirm PRISM OS. Watch customisation stays preview-only until a verified handshake exists.")
            PrismButton("Continue to Dashboard", { vm.completeOnboarding(false); nav.resetToHome() }, trailing = PIcon.Forward)
        } else {
            UnavailableBanner(s.error ?: "The watch is not connected.", tone = Tone.Error)
            PrismButton("Find your watch again", { nav.go(Routes.FIND_WATCH) }, icon = PIcon.Refresh)
            PrismButton("Continue without a watch", { vm.completeOnboarding(false); nav.resetToHome() }, kind = ButtonKind.Secondary)
        }
    }
}

@Composable
fun InfoRow(label: String, value: String, mono: Boolean = false) {
    val c = Prism.colors
    Row(Modifier.fillMaxWidth().padding(vertical = Space.Sm), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        PText(label, PrismType.BodyMd, c.onSurfaceVariant)
        PText(value, if (mono) PrismType.MonoMd else PrismType.TitleMd, modifier = Modifier.padding(start = Space.Md).weight(1f, fill = false), align = TextAlign.End)
    }
}
