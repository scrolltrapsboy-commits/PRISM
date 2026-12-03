package com.prism.companion.ui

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
    val initials = d.displayName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "P" }
    PrismScreen("Profile & Settings", nav, route = Routes.PROFILE, showBack = false, showPrismStudio = prismVerified, trailing = { StatusPill("v1.0.0") }) {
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
            ListRow(PIcon.Privacy, "Privacy & telemetry", "Local-first: no analytics, no account, no network use")
        }
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { PText("Demo mode", PrismType.TitleMd); PText("Shows labelled sample values instead of device data.", PrismType.BodyMd, c.onSurfaceVariant) }
                PrismToggle(d.demoMode, { vm.setDemo(it) })
            }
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
