package com.prism.companion.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.prism.companion.designsystem.GlassCard
import com.prism.companion.designsystem.PText
import com.prism.companion.designsystem.PrismType
import com.prism.companion.storage.WatchFaceDesign

data class FacePreset(val name: String, val style: String, val background: Int, val subtitle: String)

val PrismFacePresets = listOf(
    FacePreset("Pure Glass Digital", "Digital", 0, "Transparent digital typography"),
    FacePreset("Liquid Orb", "Minimal", 1, "Orbital minimal composition"),
    FacePreset("Aurora Glass", "Digital", 2, "Soft luminous layers"),
    FacePreset("Silver Horizon", "Minimal", 3, "Metallic minimalism"),
    FacePreset("Crystal Time", "Digital", 4, "Bright crystalline contrast"),
    FacePreset("Chrono Flow", "Analog", 5, "Precision analog markers"),
    FacePreset("Monochrome Studio", "Minimal", 6, "Restrained black and white"),
    FacePreset("Orbit Glass", "Analog", 7, "Balanced orbital dial"),
    FacePreset("Liquid Silver", "Digital", 8, "Fluid silver surface"),
    FacePreset("Deep Space Glass", "Digital", 9, "Quiet midnight atmosphere"),
    FacePreset("Minimal Essence", "Minimal", 0, "Essential time display"),
    FacePreset("Digital Architecture", "Digital", 3, "Structured digital layout"),
    FacePreset("Floating Numerals", "Digital", 4, "Oversized floating time"),
    FacePreset("Prism Spectrum", "Analog", 2, "Prismatic accent palette"),
    FacePreset("Frosted Glass", "Minimal", 1, "Soft frosted surface"),
    FacePreset("Modern Analog", "Analog", 0, "Classic modern dial"),
    FacePreset("Skeleton Chrono", "Analog", 8, "Mechanical-inspired dial"),
    FacePreset("Gradient Flow", "Digital", 5, "Smooth gradient character"),
    FacePreset("Pure White Studio", "Minimal", 0, "Bright luxury minimal"),
    FacePreset("Midnight Liquid", "Digital", 9, "Dark liquid-glass character"),
    FacePreset("Neon Aurora", "Digital", 7, "Electric aurora glass layers"),
    FacePreset("Arctic Crystal", "Minimal", 3, "Iced crystal and silver"),
    FacePreset("Violet Nebula", "Digital", 4, "Deep violet orbital glow"),
    FacePreset("Oceanic Chrome", "Digital", 5, "Blue chrome liquid surface"),
    FacePreset("Emerald Mirage", "Minimal", 2, "Emerald glass reflections"),
    FacePreset("Solar Flare", "Digital", 8, "Warm metallic solar glow"),
    FacePreset("Sapphire Halo", "Analog", 7, "Layered sapphire rings"),
    FacePreset("Obsidian Prism", "Minimal", 9, "Black glass with spectral light"),
)

/** On-phone preset gallery. Selecting a preset changes the editable draft only. */
@Composable
fun WatchFaceCatalog(current: WatchFaceDesign, onSelect: (FacePreset) -> Unit) {
    Column {
        PText("28 installable signature faces", PrismType.TitleMd)
        PText("Choose a CA3-ready liquid-glass artwork, then install it on your WA37V1 watch.", PrismType.LabelSm)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            PrismFacePresets.forEach { preset ->
                GlassCard(
                    onClick = { onSelect(preset) },
                    modifier = Modifier.width(172.dp).padding(end = 8.dp),
                ) {
                    PText(if (current.name == preset.name) "SELECTED" else preset.style.uppercase(), PrismType.LabelSm)
                    PText(preset.name, PrismType.TitleMd)
                    PText(preset.subtitle, PrismType.LabelSm)
                }
            }
        }
    }
}
