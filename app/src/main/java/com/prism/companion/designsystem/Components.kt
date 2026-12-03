package com.prism.companion.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Translucent glass surface: tinted fill, hairline border, inner top highlight, soft ambient shadow. */
@Composable
fun Modifier.glass(shape: Shape = PrismShapes.Xl, strong: Boolean = true): Modifier {
    val c = Prism.colors
    val alpha = if (strong) Prism.glass.transparency else Prism.glass.transparency * 0.8f
    val fill = (if (c.dark) c.surfaceContainer else c.surfaceLowest).copy(alpha = alpha)
    val highlight = if (c.dark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.9f)
    return this
        .shadow(8.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.05f), spotColor = Color.Black.copy(alpha = 0.06f))
        .clip(shape)
        .background(fill)
        .border(1.dp, c.outlineVariant.copy(alpha = 0.8f), shape)
        .drawBehind {
            drawLine(highlight, Offset(size.height * 0.15f, 1f), Offset(size.width - size.height * 0.15f, 1f), strokeWidth = 2f)
        }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = PrismShapes.Xl,
    onClick: (() -> Unit)? = null,
    padding: Dp = Space.Lg,
    content: @Composable ColumnScope.() -> Unit,
) {
    val base = modifier.fillMaxWidth().glass(shape)
    val m = if (onClick != null) base.clickable(onClick = onClick) else base
    Column(m.padding(padding), verticalArrangement = Arrangement.spacedBy(Space.Sm), content = content)
}

@Composable
fun PText(text: String, style: TextStyle = PrismType.BodyMd, color: Color = Prism.colors.onSurface, modifier: Modifier = Modifier, align: TextAlign? = null, maxLines: Int = Int.MAX_VALUE) {
    Text(text, modifier, color = color, style = style, textAlign = align, maxLines = maxLines)
}

@Composable
fun PIconView(icon: ImageVector, tint: Color = Prism.colors.onSurface, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Icon(icon, null, modifier.size(size), tint = tint)
}

enum class ButtonKind { Primary, Secondary }

@Composable
fun PrismButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, kind: ButtonKind = ButtonKind.Primary, enabled: Boolean = true, trailing: ImageVector? = null) {
    val c = Prism.colors
    val bg by animateColorAsState(
        when { !enabled -> c.surfaceHigh; kind == ButtonKind.Primary -> c.primary; else -> c.surfaceLowest.copy(alpha = 0.85f) },
        tween(Motion.StateMs, easing = Motion.StateEasing), label = "btn")
    val fg = when { !enabled -> c.onSurfaceVariant.copy(alpha = 0.7f); kind == ButtonKind.Primary -> c.onPrimary; else -> c.onSurface }
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp).clip(PrismShapes.Full).background(bg)
            .then(if (kind == ButtonKind.Secondary) Modifier.border(1.dp, c.outlineVariant, PrismShapes.Full) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Space.Xl, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(Space.Sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) PIconView(icon, fg, 18.dp)
        Text(text, color = fg, style = PrismType.LabelLg, maxLines = 1)
        if (trailing != null) PIconView(trailing, fg, 18.dp)
    }
}

@Composable
fun RoundIconButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, filled: Boolean = false) {
    val c = Prism.colors
    Box(
        modifier.size(40.dp).clip(CircleShape)
            .background(if (filled) c.primary else c.surfaceLowest.copy(alpha = 0.85f))
            .border(1.dp, c.outlineVariant, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, Modifier.size(20.dp), tint = if (filled) c.onPrimary else if (enabled) c.onSurface else c.outline) }
}

@Composable
fun PrismToggle(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = Prism.colors
    val track by animateColorAsState(if (checked) c.primary else c.surfaceHighest, tween(Motion.StateMs), label = "track")
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, tween(Motion.StateMs, easing = Motion.StateEasing), label = "thumb")
    Box(
        modifier.size(width = 48.dp, height = 28.dp).clip(PrismShapes.Full).background(track)
            .border(1.dp, c.outlineVariant, PrismShapes.Full)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(2.dp),
    ) {
        Box(Modifier.offset(x = x).size(24.dp).clip(CircleShape).background(if (checked) c.onPrimary else c.surfaceLowest)
            .border(1.dp, c.outlineVariant.copy(alpha = 0.6f), CircleShape))
    }
}

@Composable
fun PrismSlider(value: Float, onChange: (Float) -> Unit, range: ClosedFloatingPointRange<Float>, modifier: Modifier = Modifier, enabled: Boolean = true, steps: Int = 0) {
    val c = Prism.colors
    Slider(
        value, onChange, modifier, enabled = enabled, valueRange = range, steps = steps,
        colors = SliderDefaults.colors(
            thumbColor = c.primary, activeTrackColor = c.primary, inactiveTrackColor = c.surfaceHighest,
            disabledThumbColor = c.outline, disabledActiveTrackColor = c.outline, disabledInactiveTrackColor = c.surfaceHigh,
            activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent,
        ),
    )
}

enum class Tone { Neutral, Success, Warning, Error }

@Composable
fun StatusPill(text: String, tone: Tone = Tone.Neutral, modifier: Modifier = Modifier) {
    val c = Prism.colors
    val (bg, fg) = when (tone) {
        Tone.Success -> c.successContainer to c.onSuccessContainer
        Tone.Warning -> c.warningContainer to c.onWarningContainer
        Tone.Error -> c.errorContainer to c.onErrorContainer
        Tone.Neutral -> c.surfaceLow to c.onSurfaceVariant
    }
    Box(modifier.clip(PrismShapes.Full).background(bg).border(1.dp, c.outlineVariant.copy(alpha = 0.6f), PrismShapes.Full).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(text, color = fg, style = PrismType.LabelSm, maxLines = 1)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    PText(text.uppercase(), PrismType.LabelSm, Prism.colors.onSurfaceVariant, modifier.padding(start = Space.Xs, top = Space.Sm))
}

@Composable
fun UnavailableBanner(text: String, modifier: Modifier = Modifier, tone: Tone = Tone.Warning) {
    val c = Prism.colors
    val (bg, fg) = if (tone == Tone.Error) c.errorContainer to c.onErrorContainer else c.warningContainer to c.onWarningContainer
    Row(modifier.fillMaxWidth().clip(PrismShapes.Md).background(bg).padding(Space.Md), horizontalArrangement = Arrangement.spacedBy(Space.Sm), verticalAlignment = Alignment.Top) {
        PIconView(PIcon.Info, fg, 18.dp, Modifier.padding(top = 1.dp))
        Text(text, color = fg, style = PrismType.BodyMd)
    }
}

@Composable
fun TelemetryTile(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier, demo: Boolean = false, onClick: (() -> Unit)? = null) {
    val c = Prism.colors
    val base = modifier.glass(PrismShapes.Md, strong = true)
    Column((if (onClick != null) base.clickable(onClick = onClick) else base).padding(Space.Md), verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
        PIconView(icon, c.onSurfaceVariant, 20.dp)
        PText(value, PrismType.TitleLg, maxLines = 2)
        PText(if (demo) "$label · demo" else label, PrismType.LabelSm, c.onSurfaceVariant)
    }
}

@Composable
fun ListRow(icon: ImageVector?, title: String, subtitle: String? = null, onClick: (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null) {
    val c = Prism.colors
    val m = Modifier.fillMaxWidth().heightIn(min = 56.dp).let { if (onClick != null) it.clickable(onClick = onClick) else it }
    Row(m.padding(Space.Md), horizontalArrangement = Arrangement.spacedBy(Space.Md), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Box(Modifier.size(40.dp).clip(CircleShape).background(c.surfaceContainer), contentAlignment = Alignment.Center) { PIconView(icon, c.onSurface, 20.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PText(title, PrismType.TitleMd)
            if (subtitle != null) PText(subtitle, PrismType.BodyMd, c.onSurfaceVariant)
        }
        if (trailing != null) trailing() else if (onClick != null) PIconView(PIcon.Chevron, c.outline, 20.dp)
    }
}

@Composable
fun RowDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Prism.colors.outlineVariant.copy(alpha = 0.7f)))
}

@Composable
fun PillChoice(options: List<String>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = Prism.colors
    Row(modifier.fillMaxWidth().clip(PrismShapes.Full).background(c.surfaceContainer).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        options.forEach { o ->
            val sel = o == selected
            val bg by animateColorAsState(if (sel) c.primary else Color.Transparent, tween(Motion.StateMs), label = "pill")
            Box(Modifier.weight(1f).clip(PrismShapes.Full).background(bg).clickable(role = Role.Tab) { onSelect(o) }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                Text(o, color = if (sel) c.onPrimary else c.onSurfaceVariant, style = PrismType.LabelMd, maxLines = 1)
            }
        }
    }
}

/** Circular bezel used for every watch preview (never claims to be the physical watch). */
@Composable
fun WatchBezel(modifier: Modifier = Modifier, size: Dp = 240.dp, screenColor: Color = Prism.colors.surfaceLowest, content: @Composable BoxScope.() -> Unit) {
    val c = Prism.colors
    Box(modifier.size(size).clip(CircleShape).background(c.surfaceHigh).border(1.dp, c.outlineVariant, CircleShape).padding(size * 0.05f)) {
        Box(Modifier.fillMaxSize().clip(CircleShape).background(screenColor).border(1.dp, c.outlineVariant, CircleShape), contentAlignment = Alignment.Center, content = content)
    }
}

@Composable
fun PrismTextField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, singleLine: Boolean = true) {
    val c = Prism.colors
    androidx.compose.foundation.text.BasicTextField(
        value, onChange, modifier.fillMaxWidth().clip(PrismShapes.Default).background(c.surfaceLow).border(1.dp, c.outlineVariant, PrismShapes.Default).padding(horizontal = Space.Md, vertical = 12.dp),
        singleLine = singleLine, textStyle = PrismType.BodyLg.copy(color = c.onSurface),
        cursorBrush = Brush.verticalGradient(listOf(c.primary, c.primary)),
        decorationBox = { inner -> Box { if (value.isEmpty()) PText(placeholder, PrismType.BodyLg, c.outline); inner() } },
    )
}
