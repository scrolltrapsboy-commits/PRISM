package com.prism.companion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.prism.companion.designsystem.GlassCard
import com.prism.companion.designsystem.PText
import com.prism.companion.designsystem.PrismType
import com.prism.companion.storage.WatchFaceDesign

/**
 * CA3-compatible gallery. The two sports designs use model-matched artwork
 * from the supplied Crest APK. All other designs are generated locally into
 * the validated WA37V1 CA3 template; unrelated Crest model binaries are not sent.
 */
data class FacePreset(
    val name: String,
    val style: String,
    val background: Int,
    val subtitle: String,
    val assetFileName: String? = null
)

private val PrismFacePaletteColors = listOf(
    Color(0xFF6B91A8), Color(0xFF8D6FAE), Color(0xFF8ABEB0), Color(0xFFB8C5D4),
    Color(0xFFD19BC8), Color(0xFF68C5D5), Color(0xFFE1A878), Color(0xFF8AA5E8),
    Color(0xFF9CE8D8), Color(0xFF8B93A7), Color(0xFFF0B6C8), Color(0xFFB7E6F5),
    Color(0xFFE5A7D4), Color(0xFFE7D6A0), Color(0xFFC1D0D7), Color(0xFFF2B18B)
)

val PrismFacePresets = listOf(
    FacePreset("Cricket Theme", "Digital", 0, "Original boAt Crest CA3 cricket artwork", "cricket_bg_ca3.bmp"),
    FacePreset("Football Theme", "Digital", 5, "Original boAt Crest CA3 football artwork", "football_ca3.bmp"),
    FacePreset("Arctic Veil", "Digital", 11, "Icy cyan glass and midnight depth"),
    FacePreset("Obsidian Flow", "Digital", 9, "Smoked black glass with silver refraction"),
    FacePreset("Aurora Prism", "Digital", 8, "Teal aurora layers and luminous glass"),
    FacePreset("Rose Opal", "Digital", 10, "Pearlescent rose glass and soft reflections"),
    FacePreset("Solar Chrome", "Digital", 13, "Champagne chrome with warm refracted light"),
    FacePreset("Violet Nebula", "Digital", 1, "Deep violet haze and orbital rings"),
    FacePreset("Glacier Pulse", "Digital", 5, "Cool blue luminous geometry"),
    FacePreset("Mint Circuit", "Digital", 2, "Fresh mint glass with flowing lines"),
    FacePreset("Titanium Mist", "Digital", 3, "Brushed titanium and soft silver"),
    FacePreset("Ruby Mirage", "Digital", 4, "Ruby glass with a soft luminous core"),
    FacePreset("Oceanic Halo", "Digital", 11, "Ocean blue refraction and halo rings"),
    FacePreset("Emerald Orbit", "Digital", 8, "Emerald glow and orbital detailing"),
    FacePreset("Copper Horizon", "Digital", 6, "Warm copper gradient and chrome highlights"),
    FacePreset("Pearl Matrix", "Digital", 14, "Pearl silver with geometric layers"),
    FacePreset("Sunset Glass", "Digital", 15, "Sunset coral and translucent glass")
)

@Composable
fun WatchFaceCatalog(current: WatchFaceDesign, onSelect: (FacePreset) -> Unit) {
    Column {
        PText("${PrismFacePresets.size} watch-face designs", PrismType.TitleMd)
        PText("Choose a CA3-compatible design. Sports artwork comes from boAt Crest; other designs are generated on your phone for Ultima Prism.", PrismType.LabelSm)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            PrismFacePresets.forEach { preset ->
                val accent = PrismFacePaletteColors[preset.background.coerceIn(0, PrismFacePaletteColors.lastIndex)]
                GlassCard(
                    onClick = { onSelect(preset) },
                    modifier = Modifier.width(184.dp).padding(end = 8.dp),
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(96.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF080C18), accent.copy(alpha = 0.72f), accent)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            PText("TUE · DEC 03", PrismType.LabelSm, Color.White.copy(alpha = 0.78f))
                            PText("10:08", PrismType.DisplayLgMobile, Color.White)
                            PText("68 BPM  ·  84%", PrismType.LabelSm, Color.White.copy(alpha = 0.82f))
                        }
                    }
                    PText(
                        if (current.name == preset.name) "SELECTED" else if (preset.assetFileName != null) "BOAT CREST CA3" else "PRISM CA3",
                        PrismType.LabelSm
                    )
                    PText(preset.name, PrismType.TitleMd)
                    PText(preset.subtitle, PrismType.LabelSm)
                }
            }
        }
    }
}
