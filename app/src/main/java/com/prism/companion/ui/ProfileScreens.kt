package com.prism.companion.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import java.io.File
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import com.prism.companion.update.AppUpdateInfo
import com.prism.companion.update.AppUpdater

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prism.companion.AppViewModel
import com.prism.companion.BuildConfig
import com.prism.companion.capabilities.DeviceProfile
import com.prism.companion.designsystem.*
import com.prism.companion.navigation.Nav
import com.prism.companion.navigation.Routes

// 19 ─────────────────────────────────────────────────── Saved customizations
@Composable
fun SavedScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    val prismVerified = s.protocolReady && s.profile == DeviceProfile.KAHA_WA37V1_CANDIDATE
    val d by vm.data.collectAsStateWithLifecycle()
    PrismScreen("Saved Customizations", nav, subtitle = "Stored on this phone only") {
        SectionLabel("Saved watch faces")
        if (d.faces.isEmpty()) GlassCard { PText("No saved faces yet. Save one from Watch Face Studio.", PrismType.BodyMd, c.onSurfaceVariant) }
        else GlassCard(padding = 0.dp) {
            d.faces.forEachIndexed { i, f ->
                if (i > 0) RowDivider()
                ListRow(PIcon.Watch, f.name, "${f.style}${if (f.favourite) " · Favourite" else ""} · not applied to a watch") {
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.Xs)) {
                        RoundIconButton(PIcon.Edit, "Edit", { vm.faceDraft = f; nav.tab(Routes.FACE_STUDIO) })
                        RoundIconButton(PIcon.Copy, "Duplicate", { vm.duplicateFace(f) })
                        RoundIconButton(PIcon.Delete, "Delete", { vm.deleteFace(f.id) })
                    }
                }
            }
        }
        if (prismVerified) {
            SectionLabel("Saved boot animations")
            if (d.boots.isEmpty()) GlassCard { PText("No saved boot animations yet.", PrismType.BodyMd, c.onSurfaceVariant) }
            else GlassCard(padding = 0.dp) {
                d.boots.forEachIndexed { i, b ->
                    if (i > 0) RowDivider()
                    ListRow(PIcon.Studio, b.name, "${b.animation} · ${b.speed}x · \"${b.text}\"${if (b.favourite) " · Favourite" else ""}") {
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.Xs)) {
                            RoundIconButton(PIcon.Edit, "Edit", { vm.bootDraft = b; vm.bootPlayKey++; nav.tab(Routes.BOOT_STUDIO) })
                            RoundIconButton(PIcon.Copy, "Duplicate", { vm.duplicateBoot(b) })
                            RoundIconButton(PIcon.Delete, "Delete", { vm.deleteBoot(b.id) })
                        }
                    }
                }
            }
        }
        SectionLabel("Saved themes")
        if (d.presets.isEmpty()) GlassCard { PText("No saved appearance presets.", PrismType.BodyMd, c.onSurfaceVariant) }
        else GlassCard(padding = 0.dp) {
            d.presets.forEachIndexed { i, p ->
                if (i > 0) RowDivider()
                ListRow(PIcon.Palette, p.name, "${p.transparency}% opacity · blur ${p.blur}px") {
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.Xs)) {
                        RoundIconButton(PIcon.Check, "Use preset", { vm.setDark(p.dark); vm.setGlass(p.transparency, p.blur, p.brightness) })
                        RoundIconButton(PIcon.Delete, "Delete", { vm.deletePreset(p.id) })
                    }
                }
            }
        }
    }
}

// 20 ─────────────────────────────────────────────────── Profile & settings
@Composable
fun ProfileScreen(vm: AppViewModel, nav: Nav) {
    val c = Prism.colors
    val s by vm.bleState.collectAsStateWithLifecycle()
    val prismVerified = s.protocolReady && s.profile == DeviceProfile.KAHA_WA37V1_CANDIDATE
    val d by vm.data.collectAsStateWithLifecycle()
    var editName by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf("") }
    val context = LocalContext.current
    val activity = context as? Activity
    val updateScope = rememberCoroutineScope()
    var updateChecking by remember { mutableStateOf(false) }
    var updateDownloading by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var downloadedUpdate by remember { mutableStateOf<File?>(null) }
    var updateStatus by remember { mutableStateOf("Check GitHub for the latest signed PRISM release.") }
    val initials = d.displayName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "P" }
    PrismScreen("Profile & Settings", nav, route = Routes.PROFILE, showBack = false, showPrismStudio = prismVerified, trailing = { StatusPill("v${BuildConfig.VERSION_NAME}") }) {
        GlassCard(onClick = { nameDraft = d.displayName; editName = true }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.Lg)) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) { PText(initials, PrismType.TitleLg, c.onPrimary) }
                Column(Modifier.weight(1f)) { PText(d.displayName, PrismType.TitleLg); PText(d.devices.firstOrNull()?.name?.let { "Last watch: $it" } ?: "No saved watch", PrismType.BodyMd, c.onSurfaceVariant) }
                PIconView(PIcon.Edit, c.outline, 18.dp)
            }
        }
        GlassCard(padding = 0.dp) {
            ListRow(PIcon.Palette, "Application theme", if (d.darkTheme) "Obsidian Glass" else "White Liquid Glass", onClick = { nav.go(Routes.APPEARANCE) }); RowDivider()
            ListRow(PIcon.Lock, "Permissions", "Bluetooth and notifications", onClick = { nav.go(Routes.PERMISSIONS) }); RowDivider()
            ListRow(PIcon.Bell, "Notifications", "Local preferences", onClick = { nav.go(Routes.NOTIFICATIONS) }); RowDivider()
            ListRow(PIcon.Language, "Language", "English"); RowDivider()
            ListRow(PIcon.Privacy, "Privacy & telemetry", "Local-first: no analytics or account; network is used only when you check for updates")
        }
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { PText("Demo mode", PrismType.TitleMd); PText("Shows labelled sample values instead of device data.", PrismType.BodyMd, c.onSurfaceVariant) }
                PrismToggle(d.demoMode, { vm.setDemo(it) })
            }
        }
        GlassCard {
            PText("PRISM app updates", PrismType.TitleMd)
            PText(updateStatus, PrismType.BodyMd, c.onSurfaceVariant)
            PrismButton("Check for updates", {
                if (activity != null) updateScope.launch {
                    updateChecking = true
                    updateStatus = "Checking the latest GitHub release…"
                    runCatching { AppUpdater.checkLatest(activity) }
                        .onSuccess { found ->
                            updateInfo = found
                            updateStatus = if (found == null) "No signed release is available yet. This is a GitHub setup step, not an app error: add the four PRISM_RELEASE signing secrets in the repository, then publish a v1.0.x tag. Open the setup guide below for the exact Windows and GitHub steps." else "Version ${found.versionName} is available."
                        }
                        .onFailure { updateStatus = "Update check failed: ${it.message}" }
                    updateChecking = false
                }
            }, enabled = activity != null && !updateChecking)
            if (updateInfo != null) {
                if (updateInfo!!.notes.isNotBlank()) PText(updateInfo!!.notes.take(1200), PrismType.LabelSm, c.onSurfaceVariant)
            }
            if (updateInfo != null && downloadedUpdate == null) {
                PrismButton("Download update", {
                    if (activity != null) updateScope.launch {
                        updateDownloading = true
                        updateStatus = "Downloading and validating the update APK…"
                        runCatching { AppUpdater.download(activity, updateInfo!!) }
                            .onSuccess { apk -> downloadedUpdate = apk; updateStatus = "Update downloaded and package identity verified. Tap Install to continue." }
                            .onFailure { updateStatus = "Download failed: ${it.message}" }
                        updateDownloading = false
                    }
                }, enabled = activity != null && !updateDownloading, kind = ButtonKind.Secondary)
            }
            if (downloadedUpdate != null) {
                PrismButton("Install downloaded update", {
                    if (activity != null) runCatching { AppUpdater.install(activity, downloadedUpdate!!) }
                        .onFailure { updateStatus = "Installer could not be opened: ${it.message}" }
                }, enabled = activity != null, kind = ButtonKind.Secondary)
                PText("If Android asks, allow PRISM to install unknown apps, return here, and tap Install again. The APK must use the same signing key as the installed app.", PrismType.LabelSm, c.onSurfaceVariant)
            }
            PrismButton("Open update setup guide", {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/scrolltrapsboy-commits/PRISM/blob/main/docs/IN_APP_UPDATES.md")))
            }, kind = ButtonKind.Secondary)
            PrismButton("Open PRISM build history", {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/scrolltrapsboy-commits/PRISM/actions")))
            }, kind = ButtonKind.Secondary)
        }
        GlassCard(padding = 0.dp) {
            if (prismVerified) {
                ListRow(PIcon.Screen, "PRISM OS watch UI prototype", "Preview of the six watch-side designs", onClick = { nav.go(Routes.WATCH_UI) }); RowDivider()
            }
            ListRow(PIcon.Info, "About PRISM Companion", "Companion for supported BLE watches · independent project"); RowDivider()
            ListRow(PIcon.Diagnostics, "Support & diagnostics", onClick = { nav.go(Routes.DIAGNOSTICS) })
        }
    }
    if (editName) AlertDialog(
        onDismissRequest = { editName = false },
        title = { Text("Display name", style = PrismType.TitleLg) },
        text = { PrismTextField(nameDraft, { nameDraft = it.take(40) }, "Your name") },
        confirmButton = { TextButton({ if (nameDraft.isNotBlank()) vm.setDisplayName(nameDraft.trim()); editName = false }) { Text("Save") } },
        dismissButton = { TextButton({ editName = false }) { Text("Cancel") } },
    )
}
