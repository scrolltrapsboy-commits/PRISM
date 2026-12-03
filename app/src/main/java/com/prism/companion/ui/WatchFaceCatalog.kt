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

/**
 * Curated WA37V1-only studio choices. Sport entries use the exact CA3-sized
 * backgrounds shipped inside the user's supplied boAt Crest APK. Liquid Glass
 * entries are original artwork generated locally into the validated CA3 template.
 */
data class FacePreset(
    val name: String,
    val style: String,
    val background: Int,
    val subtitle: String,
    val assetFileName: String? = null
)

val PrismFacePresets = listOf(
    FacePreset("Cricket Theme", "Digital", 0, "Original boAt Crest CA3 cricket artwork", "cricket_bg_ca3.bmp"),
    FacePreset("Football Theme", "Digital", 5, "Original boAt Crest CA3 football artwork", "football_ca3.bmp"),
    FacePreset("Liquid Glass · Arctic Veil", "Digital", 11, "Cyan glass ribbons over midnight AMOLED"),
    FacePreset("Liquid Glass · Obsidian Flow", "Minimal", 9, "Smoked black glass with silver refraction"),
    FacePreset("Liquid Glass · Aurora Prism", "Digital", 8, "Teal aurora layers and luminous glass"),
    FacePreset("Liquid Glass · Rose Opal", "Minimal", 10, "Pearlescent rose glass and soft reflections"),
    FacePreset("Liquid Glass · Solar Chrome", "Digital", 13, "Champagne chrome with warm refracted light")
)

@Composable
fun WatchFaceCatalog(current: WatchFaceDesign, onSelect: (FacePreset) -> Unit) {
    Column {
        PText("7 WA37V1 studio designs", PrismType.TitleMd)
        PText("Two original boAt Crest CA3 sports backgrounds and five original Liquid Glass designs generated for the 368 × 448 WA37V1 face format.", PrismType.LabelSm)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            PrismFacePresets.forEach { preset ->
                GlassCard(
                    onClick = { onSelect(preset) },
                    modifier = Modifier.width(184.dp).padding(end = 8.dp),
                ) {
                    PText(if (current.name == preset.name) "SELECTED" else if (preset.assetFileName != null) "BOAT CREST CA3" else "LIQUID GLASS", PrismType.LabelSm)
                    PText(preset.name, PrismType.TitleMd)
                    PText(preset.subtitle, PrismType.LabelSm)
                }
            }
        }
    }
}
