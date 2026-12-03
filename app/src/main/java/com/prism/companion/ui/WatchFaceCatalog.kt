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
    FacePreset("Aurora Tide", "Digital", 10, "Layered teal aurora with liquid highlights"),
    FacePreset("Opal Bloom", "Minimal", 11, "Pearlescent bloom beneath clear glass"),
    FacePreset("Celestial Pearl", "Analog", 12, "Luminous pearl with orbital rings"),
    FacePreset("Glacier Pulse", "Digital", 13, "Arctic blue refraction and ice shards"),
    FacePreset("Solar Glass", "Digital", 14, "Warm champagne light through smoked glass"),
    FacePreset("Rose Quartz", "Minimal", 15, "Soft rose crystal with polished edges"),
    FacePreset("Cobalt Mirage", "Digital", 5, "Deep cobalt waves and bright lens flares"),
    FacePreset("Jade Current", "Analog", 2, "Emerald current with layered glass discs"),
    FacePreset("Amber Halo", "Digital", 6, "Amber light rings on a dark metallic field"),
    FacePreset("Nebula Drift", "Digital", 4, "Violet nebula with floating glass particles"),
    FacePreset("Polar Bloom", "Minimal", 3, "Frosted silver petals and cool highlights"),
    FacePreset("Prism Rain", "Digital", 7, "Iridescent rain trails and spectral arcs"),
    FacePreset("Velvet Eclipse", "Analog", 9, "Black velvet depth with a luminous eclipse"),
    FacePreset("Moonlit Lagoon", "Minimal", 8, "Quiet aqua glow beneath translucent layers"),
    FacePreset("Titanium Wave", "Digital", 3, "Brushed titanium with fluid silver waves"),
    FacePreset("Holo Spectrum", "Digital", 1, "Holographic color bands with glass depth"),
    FacePreset("Prismatic Veil", "Digital", 12, "Layered iridescent glass with spectral edges"),
    FacePreset("Obsidian Ripple", "Minimal", 9, "Dark liquid-metal ripples and polished highlights"),
    FacePreset("Aurora Cathedral", "Analog", 10, "Tall aurora ribbons with crystalline refraction"),
    FacePreset("Satin Titanium", "Minimal", 14, "Satin metal gradients with a precision glass dial"),
    FacePreset("Iris Mirage", "Digital", 15, "Iridescent iris rings and translucent depth"),
    FacePreset("Blue Hour", "Digital", 11, "Twilight blue haze with floating luminous arcs"),
    FacePreset("Liquid Onyx", "Analog", 9, "Glossy black stone with a fluid glass lens"),
    FacePreset("Aurora Petals", "Minimal", 2, "Translucent petal geometry in cool green light"),
    FacePreset("Copper Nebula", "Digital", 6, "Copper stardust and smoked champagne glass"),
    FacePreset("Polar Refraction", "Digital", 3, "Ice-blue refracted planes and frosted layers"),
    FacePreset("Violet Circuit", "Digital", 4, "Violet neon traces beneath a clear glass surface"),
    FacePreset("Pearl Current", "Minimal", 11, "Pearlescent flowing bands with soft aqua reflections"),
)

/** On-phone preset gallery. Selecting a preset changes the editable draft only. */
@Composable
fun WatchFaceCatalog(current: WatchFaceDesign, onSelect: (FacePreset) -> Unit) {
    Column {
        PText("56 installable signature faces", PrismType.TitleMd)
        PText("56 original CA3-ready designs, including new liquid-glass palettes and depth patterns. Select one and install it on your WA37V1 watch.", PrismType.LabelSm)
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
