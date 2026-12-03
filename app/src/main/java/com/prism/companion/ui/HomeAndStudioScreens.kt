package com.prism.companion.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prism.companion.AppViewModel
import com.prism.companion.bluetooth.LinkState
import com.prism.companion.capabilities.DeviceProfile
import com.prism.companion.capabilities.CapabilityId
import com.prism.companion.designsystem.*
import com.prism.companion.navigation.Nav
import com.prism.companion.navigation.Routes
import com.prism.companion.prismos.*
import com.prism.companion.live.PrismLiveData
import com.prism.companion.live.CloudFace
import com.prism.companion.live.CloudFaceRepository
import com.prism.companion.live.LiveMatch
import com.prism.companion.live.WeatherNow
import com.prism.companion.storage.AppearancePreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

// 6 ─────────────────────────────────────────────────── Home dashboard
@Composable
fun HomeScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    val d by vm.data.collectAsStateWithLifecycle()
    val prismVerified = s.protocolReady && s.profile == DeviceProfile.KAHA_WA37V1_CANDIDATE
    val now by rememberNow()
    val battery = vm.battery(s, d); val hr = vm.heartRate(s, d); val steps = vm.steps(s, d); val kcal = vm.calories(s, d)
    val linkText = when {
        d.demoMode -> "Demo mode" ; s.isConnected -> s.name ?: "Connected"
        s.link == LinkState.CONNECTING || s.link == LinkState.RECONNECTING || s.link == LinkState.DISCOVERING -> "Connecting…"
        else -> "Not connected"
    }
    val tone = if (d.demoMode) Tone.Warning else if (s.isConnected) Tone.Success else Tone.Neutral
    PrismScreen(null, nav, route = Routes.HOME, showBack = false, showPrismStudio = prismVerified) {
        Row(Modifier.fillMaxWidth().padding(top = Space.Md), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm), verticalAlignment = Alignment.CenterVertically) {
                PText("PRISM", PrismType.HeadlineMd); StatusPill(linkText, tone)
            }
            RoundIconButton(PIcon.Bell, "Notifications", { nav.go(Routes.NOTIFICATIONS) })
        }
        GlassCard(onClick = { if (s.isConnected || d.demoMode) nav.go(Routes.DEVICE_INFO) else nav.go(Routes.FIND_WATCH) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.Lg)) {
                WatchBezel(size = 132.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PText(now.dayLine(), PrismType.MonoSm, c.onSurfaceVariant)
                        PText(now.hhmm(), PrismType.HeadlineLg)
                        PText(hr.text("bpm", "— bpm"), PrismType.MonoSm, c.onSurfaceVariant)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
                    PText(if (d.demoMode) "Demo watch" else s.name ?: "No watch connected", PrismType.TitleLg)
                    PText(if (s.isConnected) "${s.info.model ?: "Model not reported"}${s.info.firmware?.let { " · FW $it" } ?: ""}" else "Tap to find your watch", PrismType.BodyMd, c.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.Xs), verticalAlignment = Alignment.CenterVertically) {
                        PIconView(PIcon.Battery, c.onSurfaceVariant, 18.dp)
                        PText(battery.text("%", "—"), PrismType.MonoMd)
                        if (battery.isDemo) StatusPill("demo", Tone.Warning)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
                StatusPill(if (s.isConnected) "BLE connected" else "BLE idle", if (s.isConnected) Tone.Success else Tone.Neutral)
                StatusPill(s.batteryReadAt?.let { "Read ${formatTime(it)}" } ?: "No device read yet")
            }
        }
        SectionLabel("Quick actions")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.Md)) {
            TelemetryTile(PIcon.Watch, "Faces", "Watch Faces", Modifier.weight(1f), onClick = { nav.tab(Routes.FACE_STUDIO) })
            if (prismVerified) {
                TelemetryTile(PIcon.Studio, "Studio", "Boot Studio", Modifier.weight(1f), onClick = { nav.tab(Routes.BOOT_STUDIO) })
                TelemetryTile(PIcon.Tune, "Watch", "Settings", Modifier.weight(1f), onClick = { nav.go(Routes.WATCH_SETTINGS) })
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Activity overview")
            Row(Modifier.clickable { nav.go(Routes.HEALTH) }.padding(Space.Sm)) { PText("Health details", PrismType.LabelMd) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.Md)) {
            TelemetryTile(PIcon.Walk, "Steps", steps.text("", "Not supported"), Modifier.weight(1f), steps.isDemo, { nav.go(Routes.HEALTH) })
            TelemetryTile(PIcon.Heart, "Heart rate", hr.text("bpm", "No reading"), Modifier.weight(1f), hr.isDemo, { nav.go(Routes.HEALTH) })
            TelemetryTile(PIcon.Fire, "Calories", kcal.text("kcal", "Not supported"), Modifier.weight(1f), kcal.isDemo, { nav.go(Routes.HEALTH) })
        }
        PrismLivePanel(vm)
        SectionLabel("Recent device activity")
        GlassCard(padding = 0.dp) {
            val recent = d.logs.takeLast(2).reversed()
            if (recent.isEmpty()) ListRow(PIcon.Sync, "No activity yet", "Events appear here after you connect or sync.")
            else recent.forEach { ListRow(PIcon.Sync, it.message, "${formatTime(it.time)} · ${it.level}", onClick = { nav.go(Routes.DIAGNOSTICS) }); RowDivider() }
            ListRow(PIcon.Call, "Phone & Calling", "Dialer, contacts and Bluetooth calling setup", onClick = { nav.go(Routes.CALLING) }); RowDivider()
            ListRow(PIcon.Palette, "Appearance Studio", "Theme and glass tuning", onClick = { nav.go(Routes.APPEARANCE) })
            if (prismVerified) {
                RowDivider()
                ListRow(PIcon.Screen, "Open PRISM OS Watch UI", "Interactive prototype · not installed on the watch", onClick = { nav.go(Routes.WATCH_UI) })
            }
        }
    }
}

// 7 ─────────────────────────────────────────────────── Watch face studio
@Composable
fun FaceStudioScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    val d by vm.data.collectAsStateWithLifecycle()
    val caps by vm.capabilities.collectAsStateWithLifecycle()
    val f = vm.faceDraft
    val prismVerified = s.protocolReady && s.profile == DeviceProfile.KAHA_WA37V1_CANDIDATE
    val canApply = caps.firstOrNull { it.id == CapabilityId.WATCH_FACE_TRANSFER }?.usable == true
    val context = LocalContext.current
    val imageLoadScope = rememberCoroutineScope()
    var selectedPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }
    val photoPreviewBitmap by produceState<Bitmap?>(initialValue = null, key1 = selectedPhotoBytes) {
        value = withContext(Dispatchers.IO) {
            selectedPhotoBytes?.let { bytes ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 736 || bounds.outHeight / sample > 896) sample *= 2
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                })
            }
        }
    }
    DisposableEffect(photoPreviewBitmap) {
        onDispose { photoPreviewBitmap?.recycle() }
    }
    val faceFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes != null) {
                vm.uploadWatchFaceFile(bytes)
                Toast.makeText(context, "CA3 face transfer started. Check Diagnostics for progress.", Toast.LENGTH_LONG).show()
            } else Toast.makeText(context, "Could not read the selected face file.", Toast.LENGTH_LONG).show()
        }
    }
val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) imageLoadScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(64 * 1024)
                        var total = 0
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            if (total > 15 * 1024 * 1024) throw IllegalArgumentException("Image exceeds 15 MB")
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    }
                }.getOrNull()
            }
            if (bytes != null) {
                selectedPhotoBytes = bytes
                Toast.makeText(context, "Photo loaded. Adjust the image controls, then tap Install selected photo face.", Toast.LENGTH_LONG).show()
            } else Toast.makeText(context, "Could not read the image. Choose a valid image smaller than 15 MB.", Toast.LENGTH_LONG).show()
        }
    }
        PrismScreen("Watch Face Studio", nav, route = Routes.FACE_STUDIO, showBack = false, showPrismStudio = prismVerified, trailing = { RoundIconButton(PIcon.Bookmark, "Library", { nav.go(Routes.SAVED) }) }) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            // 410 × 502 display ratio (0.817), framed separately from the square app watch mock.
            Box(
                Modifier.width(196.dp).height(240.dp)
                    .clip(PrismShapes.Xl)
                    .background(Color(0xFF111214))
                    .padding(7.dp)
                    .clip(PrismShapes.Lg)
                    .background(Color.White)
            ) {
                LiveWatchFacePreview(f, vm.heartRate(s, d).text("bpm", "— bpm"), vm.battery(s, d).text("%", "—"), 240.dp, backgroundBitmap = photoPreviewBitmap)
            }
        }
        PText("On-phone preview using the phone clock.", PrismType.LabelSm, c.onSurfaceVariant, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        GlassCard {
            PText("Customize your watch face", PrismType.TitleMd)
            PText("Choose a background, digit colour and photo finish. Changes are previewed before CA3 installation.", PrismType.BodyMd, c.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Space.Md)) {
                listOf(
                    Color(0xFF6B91A8), Color(0xFF8D6FAE), Color(0xFF8ABEB0), Color(0xFFB8C5D4),
                    Color(0xFFD19BC8), Color(0xFF68C5D5), Color(0xFFE1A878), Color(0xFF8AA5E8),
                    Color(0xFF9CE8D8), Color(0xFF8B93A7), Color(0xFFF0B6C8), Color(0xFFB7E6F5),
                    Color(0xFFE5A7D4), Color(0xFFE7D6A0), Color(0xFFC1D0D7), Color(0xFFF2B18B),
                ).forEachIndexed { i, col ->
                    Box(Modifier.size(32.dp).clip(CircleShape).background(col).border(if (f.background == i) 2.dp else 1.dp, if (f.background == i) c.primary else c.outlineVariant, CircleShape).clickable { vm.faceDraft = f.copy(background = i) })
                }
            }
            RowDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PText("Preview date & telemetry", PrismType.TitleMd); PrismToggle(f.showTelemetry, { vm.faceDraft = f.copy(showTelemetry = it) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PText("Preview seconds", PrismType.TitleMd); PrismToggle(f.showSeconds, { vm.faceDraft = f.copy(showSeconds = it) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PText("24-hour clock · watch", PrismType.TitleMd); PrismToggle(f.use24Hour, { vm.faceDraft = f.copy(use24Hour = it); if (prismVerified) vm.setWatchClockFormat(it) })
            }
            PText("Accent colour", PrismType.BodyMd, c.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Md)) {
                listOf(Color(0xFF171717), Color(0xFF4B72C2), Color(0xFF2E8067), Color(0xFF9A6AAB), Color(0xFFB06A43), Color(0xFF18A8B8), Color(0xFFE05D8C), Color(0xFF8A6CE0), Color(0xFF91A94C), Color(0xFFE0A12D)).forEachIndexed { i, col ->
                    Box(Modifier.size(30.dp).clip(CircleShape).background(col).border(if (f.accent == i) 3.dp else 1.dp, if (f.accent == i) c.primary else c.outlineVariant, CircleShape).clickable { vm.faceDraft = f.copy(accent = i) })
                }
            }
            SectionLabel("Image effects · applied to the installed photo face")
            LabeledSlider("Brightness", "${(f.imageBrightness * 100).toInt()}%", f.imageBrightness, 0.5f..1.5f) { vm.faceDraft = f.copy(imageBrightness = it) }
            LabeledSlider("Contrast", "${(f.imageContrast * 100).toInt()}%", f.imageContrast, 0.5f..1.5f) { vm.faceDraft = f.copy(imageContrast = it) }
            LabeledSlider("Saturation", "${(f.imageSaturation * 100).toInt()}%", f.imageSaturation, 0f..2f) { vm.faceDraft = f.copy(imageSaturation = it) }
            LabeledSlider("Image zoom", "${(f.imageZoom * 100).toInt()}%", f.imageZoom, 1f..2.5f) { vm.faceDraft = f.copy(imageZoom = it) }
            LabeledSlider("Image position · horizontal", "${(f.imageOffsetX * 100).toInt()}%", f.imageOffsetX, -1f..1f) { vm.faceDraft = f.copy(imageOffsetX = it) }
            LabeledSlider("Image position · vertical", "${(f.imageOffsetY * 100).toInt()}%", f.imageOffsetY, -1f..1f) { vm.faceDraft = f.copy(imageOffsetY = it) }
            SectionLabel("Glass finish · photo and generated faces")
            LabeledSlider("Glass overlay strength", "${(f.glassOpacity * 100).toInt()}%", f.glassOpacity, 0f..0.85f) { vm.faceDraft = f.copy(glassOpacity = it) }
            PrismButton("Reset image adjustments", {
                vm.faceDraft = f.copy(imageBrightness = 1f, imageContrast = 1f, imageSaturation = 1f, imageZoom = 1f, imageOffsetX = 0f, imageOffsetY = 0f, glassOpacity = 0.45f)
            }, kind = ButtonKind.Secondary)
            PrismTextField(f.name, { vm.faceDraft = f.copy(name = it.take(32)) }, "Design name")
        }

        WatchFaceCatalog(f) { preset -> vm.faceDraft = f.copy(name = preset.name, style = preset.style, background = preset.background, showTelemetry = true) }
        SectionLabel("Cloud Watch Faces")
        var cloudFaces by remember { mutableStateOf<List<CloudFace>>(emptyList()) }
        var cloudLoading by remember { mutableStateOf(false) }
        var cloudError by remember { mutableStateOf<String?>(null) }
        var cloudQuery by remember { mutableStateOf("") }
        var cloudCategory by remember { mutableStateOf("All") }
        val cloudScope = rememberCoroutineScope()
        fun refreshCloudGallery() {
            cloudScope.launch {
                cloudLoading = true
                cloudError = null
                runCatching { CloudFaceRepository.load() }
                    .onSuccess { cloudFaces = it }
                    .onFailure { cloudError = it.message ?: "Cloud gallery is temporarily unavailable" }
                cloudLoading = false
            }
        }
        LaunchedEffect(Unit) { refreshCloudGallery() }
        val cloudCategories = listOf("All") + cloudFaces.map { it.category }.distinct().sorted()
        val visibleCloudFaces = cloudFaces.filter { face ->
            (cloudCategory == "All" || face.category == cloudCategory) &&
                (cloudQuery.isBlank() || face.name.contains(cloudQuery, true) ||
                    face.subtitle.contains(cloudQuery, true) || face.category.contains(cloudQuery, true))
        }
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    PText("PRISM Cloud Gallery", PrismType.TitleMd)
                    PText("Online designs · WA37V1 compatible", PrismType.LabelSm, c.onSurfaceVariant)
                }
                StatusPill(if (cloudLoading) "Syncing" else if (cloudFaces.isNotEmpty()) "${cloudFaces.size} faces" else "Offline")
                RoundIconButton(PIcon.Refresh, "Refresh cloud faces", { refreshCloudGallery() }, enabled = !cloudLoading)
            }
            PText("Browse cloud recipes, preview their look, save them to My Faces or build the selected design locally into the watch's CA3 format before installing.", PrismType.LabelSm, c.onSurfaceVariant)
            OutlinedTextField(
                value = cloudQuery,
                onValueChange = { cloudQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search cloud faces") }
            )
            DropdownField(cloudCategory, cloudCategories, { cloudCategory = it })
            if (cloudLoading) PText("Connecting to PRISM Cloud…", PrismType.BodyMd)
            cloudError?.let {
                PText("Cloud gallery unavailable: $it", PrismType.LabelSm, c.error)
                PrismButton("Try again", { refreshCloudGallery() }, kind = ButtonKind.Secondary, enabled = !cloudLoading)
            }
            if (!cloudLoading && cloudError == null && visibleCloudFaces.isEmpty()) {
                PText(if (cloudFaces.isEmpty()) "No cloud designs are published yet." else "No faces match this search.", PrismType.LabelSm, c.onSurfaceVariant)
            }
            visibleCloudFaces.forEach { face ->
                val faceColor = listOf(
                    Color(0xFF6B91A8), Color(0xFF8D6FAE), Color(0xFF8ABEB0), Color(0xFFB8C5D4),
                    Color(0xFFD19BC8), Color(0xFF68C5D5), Color(0xFFE1A878), Color(0xFF8AA5E8),
                    Color(0xFF9CE8D8), Color(0xFF8B93A7), Color(0xFFF0B6C8), Color(0xFFB7E6F5),
                    Color(0xFFE5A7D4), Color(0xFFE7D6A0), Color(0xFFC1D0D7), Color(0xFFF2B18B)
                )[face.palette.coerceIn(0, 15)]
                Column(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(Space.Sm)) {
                    Box(
                        Modifier.fillMaxWidth().height(82.dp).clip(PrismShapes.Default)
                            .background(Brush.linearGradient(listOf(Color(0xFF080C18), faceColor.copy(alpha = 0.78f), faceColor))),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            PText(face.name.uppercase(), PrismType.LabelSm, Color.White.copy(alpha = 0.8f))
                            PText("10:08", PrismType.DisplayLgMobile, Color.White)
                            PText("68 BPM  ·  84%", PrismType.LabelSm, Color.White.copy(alpha = 0.8f))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            PText(face.name, PrismType.TitleMd)
                            PText("${face.category} · ${face.subtitle}", PrismType.LabelSm, c.onSurfaceVariant)
                        }
                        PrismButton("Use", {
                            vm.faceDraft = f.copy(name = face.name, background = face.palette, glassOpacity = face.opacity, style = "Digital")
                        }, kind = ButtonKind.Secondary)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
                        PrismButton("Save to My Faces", { vm.saveCloudFace(face) }, Modifier.weight(1f), kind = ButtonKind.Secondary)
                        PrismButton("Install on watch", { vm.createAndUploadCloudFace(face) }, Modifier.weight(1f), enabled = canApply && vm.ca3TemplateImported)
                    }
                }
                RowDivider()
            }
            if (!canApply) PText("Connect your WA37V1 watch and complete the BLE handshake to install a cloud design.", PrismType.LabelSm, c.onSurfaceVariant)
            else if (!vm.ca3TemplateImported) PText("The WA37V1 CA3 engine is still preparing. Install boAt Crest and reopen PRISM if setup does not finish.", PrismType.LabelSm, c.onSurfaceVariant)
        }
        PrismButton("Open official boAt Cloud Watch Faces", {
            val launch = context.packageManager.getLaunchIntentForPackage("com.coveiot.android.boat")
            if (launch != null) {
                context.startActivity(launch)
                Toast.makeText(context, "Open My Watch → Change Watch Face in boAt Crest.", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "Install boAt Crest to access its authenticated cloud watch-face catalogue.", Toast.LENGTH_LONG).show()
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.coveiot.android.boat")))
            }
        }, kind = ButtonKind.Secondary, icon = PIcon.Language)
        PText("Official cloud catalogue opens in boAt Crest because its face library is tied to your Crest account session. PRISM does not extract or reuse private login tokens.", PrismType.LabelSm, c.onSurfaceVariant)
        PrismButton("Explore Liquid Glass design inspiration", {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://liquidglassdesign.com/ui")))
        }, kind = ButtonKind.Secondary, icon = PIcon.Language)
        PText("Web galleries are used for visual inspiration. PRISM creates its own WA37V1-compatible CA3 artwork; third-party Wear OS or Zepp face packages cannot be installed on this watch.", PrismType.LabelSm, c.onSurfaceVariant)
        PText("The Ultima Prism uses its own fixed CA3 clock and data layout. Photo crop, brightness, contrast, saturation, glass finish, background artwork and supported digit tint are baked into the installed face. Clock layout and telemetry placement cannot be changed by this CA3 template.", PrismType.LabelSm, c.onSurfaceVariant)
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                PText("Official CA3 engine", PrismType.TitleMd)
                StatusPill(if (vm.ca3TemplateImported) "Auto-detected · Ready" else "Crest needed", if (vm.ca3TemplateImported) Tone.Success else Tone.Warning)
            }
            PText("PRISM automatically checks for the official WA37V1 CA3 template inside the installed boAt Crest app, validates it and saves it privately. You do not need to browse for or import a file.", PrismType.BodyMd, c.onSurfaceVariant)
        }
        if (!canApply) UnavailableBanner("Connect to a WA37V1 and wait for its Nordic UART handshake before installing a face.")
        else if (!vm.ca3TemplateImported) UnavailableBanner("Install or update the official boAt Crest app, then reopen PRISM. PRISM will look for its CA3 template automatically; no manual file import is needed.")
        Row(horizontalArrangement = Arrangement.spacedBy(Space.Md)) {
            PrismButton("Save to My Faces", { vm.saveFace(true) }, Modifier.weight(1f), icon = PIcon.Heart, kind = ButtonKind.Secondary)
            PrismButton("Create from photo", { imagePicker.launch(arrayOf("image/*")) }, Modifier.weight(1f), icon = PIcon.Sync, enabled = canApply && vm.ca3TemplateImported)
        }
        PrismButton("Install selected photo face", {
            selectedPhotoBytes?.let { vm.createAndUploadFace(it, f.imageBrightness, f.imageContrast, f.imageSaturation) }
            Toast.makeText(context, "Building and transferring your custom CA3 photo face. Check Diagnostics.", Toast.LENGTH_LONG).show()
        }, enabled = canApply && vm.ca3TemplateImported && selectedPhotoBytes != null, icon = PIcon.Watch)
        PrismButton("Install selected WA37V1 face", {
            when (f.name) {
                "Cricket Theme" -> vm.createAndUploadCrestFace("cricket_bg_ca3.bmp")
                "Football Theme" -> vm.createAndUploadCrestFace("football_ca3.bmp")
                else -> vm.createAndUploadPresetFace()
            }
            Toast.makeText(context, "Building and transferring the selected WA37V1 CA3 face. Check Diagnostics.", Toast.LENGTH_LONG).show()
        }, enabled = canApply && vm.ca3TemplateImported, icon = PIcon.Watch)
        PrismButton("Install existing CA3 .bin", { faceFilePicker.launch(arrayOf("application/octet-stream", "application/x-binary", "*/*")) }, enabled = canApply, kind = ButtonKind.Secondary)
    }
}

@Composable
fun DropdownField(value: String, options: List<String>, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = Prism.colors
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(Modifier.fillMaxWidth().clip(PrismShapes.Default).background(c.surfaceLow).border(1.dp, c.outlineVariant, PrismShapes.Default).clickable { open = true }.padding(horizontal = Space.Md, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            PText(value, PrismType.BodyMd, modifier = Modifier.weight(1f), maxLines = 1); PIconView(PIcon.Chevron, c.outline, 18.dp)
        }
        DropdownMenu(open, { open = false }) {
            options.forEach { o -> DropdownMenuItem(text = { Text(o, style = PrismType.BodyMd) }, onClick = { onSelect(o); open = false }) }
        }
    }
}

// 8 ─────────────────────────────────────────────────── Boot animation studio
@Composable
fun BootStudioScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    val prismVerified = s.protocolReady && s.profile == DeviceProfile.KAHA_WA37V1_CANDIDATE
    val caps by vm.capabilities.collectAsStateWithLifecycle()
    val b = vm.bootDraft
    var playing by remember { mutableStateOf(true) }
    val canTransfer = caps.firstOrNull { it.id == CapabilityId.BOOT_ANIMATION_TRANSFER }?.usable == true
    PrismScreen("Boot Studio", nav, route = Routes.BOOT_STUDIO, showBack = false, showPrismStudio = prismVerified, trailing = {
        RoundIconButton(PIcon.Palette, "Appearance", { nav.go(Routes.APPEARANCE) })
    }) {
        if (!prismVerified) {
            UnavailableBanner("Boot animation tools are reserved for a verified WA37V1 command channel. Connect your PRISM watch first.")
            return@PrismScreen
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            WatchBezel(size = 240.dp) { BootAnimationPreview(b, vm.bootPlayKey, playing, 240.dp) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.Sm, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(if (playing) PIcon.Pause else PIcon.Play, if (playing) "Pause" else "Play", { playing = !playing }, filled = true)
            RoundIconButton(PIcon.Replay, "Replay", { vm.bootPlayKey++; playing = true })
            RoundIconButton(PIcon.Fullscreen, "Full-screen preview", { nav.go(Routes.ANIM_PREVIEW) })
        }
        GlassCard {
            PText("Custom startup text", PrismType.TitleMd)
            PrismTextField(b.text, { vm.bootDraft = b.copy(text = it.take(16)); vm.bootPlayKey++ }, "Name, word or sentence")
            PText("Typography", PrismType.LabelMd, c.onSurfaceVariant)
            DropdownField(b.font, BootFonts, { vm.bootDraft = b.copy(font = it) })
            PText("Animation style", PrismType.LabelMd, c.onSurfaceVariant)
            DropdownField(b.animation, BootAnimationStyles, { vm.bootDraft = b.copy(animation = it); vm.bootPlayKey++; playing = true })
            LabeledSlider("Font size", "${b.sizePx}px", b.sizePx.toFloat(), 14f..34f) { vm.bootDraft = b.copy(sizePx = it.toInt()) }
            LabeledSlider("Letter spacing", "${b.spacingPx}px", b.spacingPx.toFloat(), 0f..10f) { vm.bootDraft = b.copy(spacingPx = it.toInt()) }
            PText("Alignment", PrismType.LabelMd, c.onSurfaceVariant)
            PillChoice(listOf("L", "C", "R"), b.align, { vm.bootDraft = b.copy(align = it) })
            LabeledSlider("Speed", String.format("%.1fx", b.speed), b.speed, 0.5f..2f) { vm.bootDraft = b.copy(speed = Math.round(it * 10) / 10f) }
            PText("Surface theme", PrismType.LabelMd, c.onSurfaceVariant)
            PillChoice(BootThemes, b.theme, { vm.bootDraft = b.copy(theme = it) })
            PrismTextField(b.name, { vm.bootDraft = b.copy(name = it.take(32)) }, "Preset name")
        }
        UnavailableBanner(if (canTransfer) "Transfer is available." else "Persistent boot flash is a prototype: updating the watch is unavailable because no verified PRISM OS handshake or boot-animation transfer exists. Presets are saved on this phone only.")
        Row(horizontalArrangement = Arrangement.spacedBy(Space.Md)) {
            PrismButton("Save Preset", { vm.saveBoot() }, Modifier.weight(1f), kind = ButtonKind.Secondary)
            PrismButton("Update Watch", { }, Modifier.weight(1f), icon = PIcon.Update, enabled = canTransfer)
        }
    }
}

@Composable
fun LabeledSlider(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val c = Prism.colors
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { PText(label, PrismType.LabelMd, c.onSurfaceVariant); PText(valueText, PrismType.MonoSm) }
        PrismSlider(value, onChange, range)
    }
}

// 9 ─────────────────────────────────────────────────── Full-screen animation preview
@Composable
fun AnimPreviewScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    val prismVerified = s.protocolReady && s.profile == DeviceProfile.KAHA_WA37V1_CANDIDATE
    val caps by vm.capabilities.collectAsStateWithLifecycle()
    val canTransfer = caps.firstOrNull { it.id == CapabilityId.BOOT_ANIMATION_TRANSFER }?.usable == true
    var playing by remember { mutableStateOf(true) }
    PrismScreen("Full-Screen Preview", nav, showPrismStudio = prismVerified, trailing = { PText("Edit", PrismType.LabelLg, modifier = Modifier.clickable { nav.back() }.padding(Space.Sm)) }, subtitle = "Preview · on this phone only") {
        if (!prismVerified) {
            UnavailableBanner("This PRISM-only preview is available after the WA37V1 command handshake is verified.")
            return@PrismScreen
        }
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val size = minOf(maxWidth, 320.dp)
            WatchBezel(size = size) { BootAnimationPreview(vm.bootDraft, vm.bootPlayKey, playing, size) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.Sm, Alignment.CenterHorizontally)) {
            RoundIconButton(if (playing) PIcon.Pause else PIcon.Play, if (playing) "Pause" else "Play", { playing = !playing }, filled = true)
            RoundIconButton(PIcon.Replay, "Replay", { vm.bootPlayKey++; playing = true })
        }
        PrismButton("Save Preset", { vm.saveBoot() }, kind = ButtonKind.Secondary)
        PrismButton("Apply When Supported", { }, enabled = canTransfer)
        if (!canTransfer) PText("Apply is disabled until the watch exposes a verified boot-animation transfer.", PrismType.LabelSm, c.onSurfaceVariant)
    }
}

// 10 ────────────────────────────────────────────────── Appearance studio
@Composable
fun AppearanceScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val d by vm.data.collectAsStateWithLifecycle()
    var t by remember { mutableFloatStateOf(vm.data.value.glassTransparency.toFloat()) }
    var bl by remember { mutableFloatStateOf(vm.data.value.glassBlur.toFloat()) }
    var br by remember { mutableFloatStateOf(vm.data.value.glassBrightness.toFloat()) }
    LaunchedEffect(t, bl, br) { delay(350); vm.setGlass(t.toInt(), bl.toInt(), br.toInt()) }
    PrismScreen("Appearance Studio", nav, trailing = { StatusPill("Saved locally", Tone.Success) }) {
        SectionLabel("Theme system")
        Row(horizontalArrangement = Arrangement.spacedBy(Space.Md)) {
            ThemeCard("White Liquid Glass", "Primary OS identity", false, !d.darkTheme, Modifier.weight(1f)) { vm.setDark(false) }
            ThemeCard("Obsidian Glass", "Optional dark variant", true, d.darkTheme, Modifier.weight(1f)) { vm.setDark(true) }
        }
        GlassCard {
            PText("Optical surface controls", PrismType.TitleMd)
            LabeledSlider("Glass transparency", "${t.toInt()}%", t, 40f..95f) { t = it }
            LabeledSlider("Blur intensity", "${bl.toInt()}px", bl, 8f..40f) { bl = it }
            LabeledSlider("Interface brightness", "${br.toInt()}%", br, 20f..100f) { br = it }
            PText("Transparency applies to every glass surface in this app now. Blur and brightness are stored for the watch-side preview.", PrismType.LabelSm, c.onSurfaceVariant)
        }
        GlassCard(padding = 0.dp) {
            ListRow(PIcon.Palette, "Icon style", "Minimal outlined"); RowDivider()
            ListRow(PIcon.Studio, "Typography", "Wix Display + Instrument (system fallback fonts until font files are added)"); RowDivider()
            ListRow(PIcon.Sync, "Animation smoothness", "120 / 180 / 280 ms motion curves")
        }
        UnavailableBanner("Presets are applied to this app only. Pushing an appearance to the watch is unavailable until PRISM OS is verified.")
        PrismButton("Save as preset", { vm.savePreset(AppearancePreset(AppViewModel.newId(), if (d.darkTheme) "Obsidian Glass" else "White Liquid Glass", d.darkTheme, t.toInt(), bl.toInt(), br.toInt())); nav.go(Routes.SAVED) })
    }
}

@Composable
private fun ThemeCard(title: String, sub: String, dark: Boolean, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Prism.colors
    val bg = if (dark) Color(0xFF121214) else Color.White
    val fg = if (dark) Color(0xFFF5F5F7) else Color(0xFF171717)
    Column(modifier.clip(PrismShapes.Md).background(bg).border(if (selected) 2.dp else 1.dp, if (selected) c.primary else c.outlineVariant, PrismShapes.Md).clickable(onClick = onClick).padding(Space.Md), verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { PIconView(PIcon.Palette, fg, 20.dp); if (selected) PIconView(PIcon.CheckCircle, fg, 18.dp) }
        PText(title, PrismType.TitleMd, fg); PText(sub, PrismType.LabelSm, fg.copy(alpha = 0.7f))
    }
}

/** Live weather and score cards use public feeds; no demo scores are shown. */
@Composable
private fun PrismLivePanel(vm: AppViewModel) {
    val bleState by vm.bleState.collectAsStateWithLifecycle()
    val watchConnected = bleState.isConnected && bleState.protocolReady
    var city by remember { mutableStateOf("") }
    var weather by remember { mutableStateOf<WeatherNow?>(null) }
    var weatherError by remember { mutableStateOf<String?>(null) }
    var matches by remember { mutableStateOf<List<LiveMatch>>(emptyList()) }
    var scoresError by remember { mutableStateOf<String?>(null) }
    var loadingWeather by remember { mutableStateOf(false) }
    var loadingScores by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        loadingScores = true
        runCatching { PrismLiveData.scores() }
            .onSuccess { matches = it; scoresError = if (it.isEmpty()) "No current matches returned by the provider." else null }
            .onFailure { scoresError = "Live scores are temporarily unavailable." }
        loadingScores = false
    }

    SectionLabel("Weather")
    GlassCard {
        PText("Local forecast", PrismType.TitleMd)
        OutlinedTextField(value = city, onValueChange = { city = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Enter your city") }, singleLine = true)
        Button(onClick = {
            scope.launch {
                loadingWeather = true
                weatherError = null
                runCatching { PrismLiveData.weather(city) }
                    .onSuccess { weather = it }
                    .onFailure { weatherError = it.message ?: "Weather is unavailable." }
                loadingWeather = false
            }
        }, enabled = city.trim().length >= 2 && !loadingWeather) {
            Text(if (loadingWeather) "Loading…" else "Get weather")
        }
        weather?.let {
            PText("${it.city} · ${it.temperatureC}°C · ${it.condition}", PrismType.TitleMd)
            PText("Feels like ${it.feelsLikeC}°C · Humidity ${it.humidity}% · Wind ${it.windKph} km/h", PrismType.LabelSm)
        }
        weather?.let { current ->
            Button(
                onClick = {
                    vm.sendWatchNotification(
                        "Weather · ${current.city}",
                        "${current.temperatureC}°C ${current.condition}. Feels ${current.feelsLikeC}°C. Humidity ${current.humidity}%. Wind ${current.windKph} km/h."
                    )
                },
                enabled = watchConnected
            ) { Text("Send weather to watch") }
            if (!watchConnected) PText("Connect the WA37V1 watch to send this as a watch notification.", PrismType.LabelSm, Prism.colors.onSurfaceVariant)
        }
        weatherError?.let { PText(it, PrismType.LabelSm, Prism.colors.error) }
        PText("Weather is fetched from Open-Meteo for the city you enter. No GPS permission is needed.", PrismType.LabelSm, Prism.colors.onSurfaceVariant)
    }

    SectionLabel("Live sports scores")
    GlassCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            PText("Cricket & football", PrismType.TitleMd)
            Button(onClick = {
                scope.launch {
                    loadingScores = true
                    runCatching { PrismLiveData.scores() }
                        .onSuccess { matches = it; scoresError = if (it.isEmpty()) "No current matches returned by the provider." else null }
                        .onFailure { scoresError = "Live scores are temporarily unavailable." }
                    loadingScores = false
                }
            }, enabled = !loadingScores) { Text(if (loadingScores) "Refreshing…" else "Refresh") }
        }
        if (matches.isEmpty()) PText(scoresError ?: "Loading live fixtures…", PrismType.LabelSm, Prism.colors.onSurfaceVariant)
        else matches.forEach { match ->
            Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                PText("${match.sport} · ${match.competition}", PrismType.LabelSm, Prism.colors.onSurfaceVariant)
                PText("${match.home}  ${match.homeScore}", PrismType.BodyMd)
                PText("${match.away}  ${match.awayScore}", PrismType.BodyMd)
                PText(match.status, PrismType.LabelSm, Prism.colors.primary)
            }
            RowDivider()
        }
        if (matches.isNotEmpty()) {
            Button(
                onClick = {
                    val summary = matches.take(2).joinToString(" | ") { m ->
                        "${m.sport}: ${m.home} ${m.homeScore} - ${m.awayScore} ${m.away} (${m.status})"
                    }
                    vm.sendWatchNotification("Live sports scores", summary)
                },
                enabled = watchConnected
            ) { Text("Send scores to watch") }
            if (!watchConnected) PText("Connect the WA37V1 watch to send these as watch notifications.", PrismType.LabelSm, Prism.colors.onSurfaceVariant)
        }
        scoresError?.let { PText(it, PrismType.LabelSm, Prism.colors.onSurfaceVariant) }
        PText("Scores come from public ESPN feeds. Sending uses the existing watch notification channel; this is not a native sports widget.", PrismType.LabelSm, Prism.colors.onSurfaceVariant)
    }
}
