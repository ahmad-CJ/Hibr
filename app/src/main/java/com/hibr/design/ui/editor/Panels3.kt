package com.hibr.design.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hibr.design.R
import com.hibr.design.engine.Elements
import com.hibr.design.model.Layer
import com.hibr.design.model.LayerType
import com.hibr.design.model.ShapeKind
import com.hibr.design.ui.theme.HibrGradient
import com.hibr.design.ui.theme.Ink2
import com.hibr.design.ui.theme.Rose
import com.hibr.design.ui.theme.TextHi
import com.hibr.design.ui.theme.TextLo
import com.hibr.design.ui.theme.Violet

enum class ColorTarget { FILL, FILL2, STROKE, SHADOW, TEXT_BG, BG1, BG2 }

@Composable
private fun isAr(): Boolean = LocalConfiguration.current.locales[0].language != "en"

@Composable
private fun Pill(text: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Violet else Ink2)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) { Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge) }
}

@Composable
private fun LabeledSlider(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>, display: String,
    onChange: (Float) -> Unit, onDone: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextLo, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(end = 6.dp))
        Slider(
            value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, onValueChangeFinished = onDone,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = Rose, activeTrackColor = Violet, inactiveTrackColor = Ink2),
            modifier = Modifier.weight(1f),
        )
        Text(display, color = TextHi, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
private fun ColorChip(label: String, color: Long, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Ink2)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(18.dp).clip(CircleShape).background(Color(color)).border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape))
        Text(label, Modifier.padding(start = 7.dp), color = TextHi, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun SectionTitle(t: String) {
    Text(t, color = Rose, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp))
}

// ----------------------------------------------------------------- الطبقات

@Composable
fun LayersSheetContent(state: EditorState) {
    val ar = isAr()
    val layers = state.doc.layers
    Column {
        Text(stringResource(R.string.layers), Modifier.padding(horizontal = 20.dp, vertical = 4.dp), style = MaterialTheme.typography.titleLarge)
        if (layers.isEmpty()) {
            Text(stringResource(R.string.layers_empty), Modifier.padding(20.dp), color = TextLo)
            return@Column
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
            itemsIndexed(layers.reversed(), key = { _, l -> l.id }) { ri, l ->
                val index = layers.size - 1 - ri
                val selected = state.selectedId == l.id
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(if (selected) Ink2 else Color.Transparent)
                        .clickable { state.select(l.id) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Ink2),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            when (l.type) {
                                LayerType.TEXT -> Icons.Rounded.TextFields
                                LayerType.IMAGE -> Icons.Rounded.Image
                                else -> Icons.Rounded.Category
                            },
                            null, tint = if (selected) Rose else TextLo, modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        layerName(l, ar),
                        Modifier.weight(1f).padding(horizontal = 10.dp).alpha(if (l.hidden) 0.4f else 1f),
                        color = TextHi, maxLines = 1, style = MaterialTheme.typography.bodyMedium,
                    )
                    IconButton(onClick = { state.toggleHidden(l.id) }, modifier = Modifier.size(36.dp)) {
                        Icon(if (l.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null, tint = TextLo)
                    }
                    IconButton(onClick = { state.toggleLocked(l.id) }, modifier = Modifier.size(36.dp)) {
                        Icon(if (l.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen, null, tint = if (l.locked) Rose else TextLo)
                    }
                    IconButton(onClick = { state.moveLayerTo(l.id, index + 1) }, enabled = index < layers.size - 1, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.KeyboardArrowUp, null, tint = TextLo)
                    }
                    IconButton(onClick = { state.moveLayerTo(l.id, index - 1) }, enabled = index > 0, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = TextLo)
                    }
                    IconButton(onClick = { state.deleteLayer(l.id) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Delete, null, tint = Rose)
                    }
                }
            }
        }
    }
}

private fun layerName(l: Layer, ar: Boolean): String = when (l.type) {
    LayerType.TEXT -> l.text.replace("\n", " ").take(26).ifBlank { if (ar) "نص" else "Text" }
    LayerType.IMAGE -> if (ar) "صورة" else "Image"
    LayerType.SHAPE -> when {
        l.element.startsWith("ic:") -> (if (ar) "أيقونة · " else "Icon · ") + l.element.removePrefix("ic:").substringAfter(':')
        l.element.isNotEmpty() -> Elements.get(l.element)?.let { if (ar) it.ar else it.en } ?: l.element
        else -> shapeName(l.shape, ar)
    }
}

private fun shapeName(k: ShapeKind, ar: Boolean): String = when (k) {
    ShapeKind.RECT -> if (ar) "مستطيل" else "Rectangle"
    ShapeKind.ROUND_RECT -> if (ar) "مستطيل مدوّر" else "Rounded rectangle"
    ShapeKind.ELLIPSE -> if (ar) "دائرة" else "Circle"
    ShapeKind.TRIANGLE -> if (ar) "مثلث" else "Triangle"
    ShapeKind.DIAMOND -> if (ar) "معيّن" else "Diamond"
    ShapeKind.STAR -> if (ar) "نجمة" else "Star"
    ShapeKind.HEART -> if (ar) "قلب" else "Heart"
    ShapeKind.HEXAGON -> if (ar) "سداسي" else "Hexagon"
}

// ----------------------------------------------------------------- الأنماط (نص / شكل / صورة)

@Composable
fun StyleSheetContent(state: EditorState, layer: Layer, onColor: (ColorTarget) -> Unit) {
    val ar = isAr()
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(stringResource(R.string.style), style = MaterialTheme.typography.titleLarge)
        val id = layer.id
        val fin = state::finish

        if (layer.type == LayerType.TEXT) {
            SectionTitle(stringResource(R.string.text_section))
            LabeledSlider(stringResource(R.string.size), layer.fontSize, 12f..500f, "${layer.fontSize.toInt()}",
                { v -> state.updateLive(id) { it.copy(fontSize = v) } }, fin)
            LabeledSlider(stringResource(R.string.line_height), layer.lineHeight, 0.8f..2.4f, "%.2f".format(layer.lineHeight),
                { v -> state.updateLive(id) { it.copy(lineHeight = v) } }, fin)
            LabeledSlider(stringResource(R.string.letter_spacing), layer.letterSpacing, -0.05f..0.5f, "%.2f".format(layer.letterSpacing),
                { v -> state.updateLive(id) { it.copy(letterSpacing = v) } }, fin)
            Text(stringResource(R.string.letter_spacing_hint), color = TextLo, style = MaterialTheme.typography.labelSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(stringResource(R.string.align_start), layer.align == 0) { state.update(id) { it.copy(align = 0) } }
                Pill(stringResource(R.string.align_center), layer.align == 1) { state.update(id) { it.copy(align = 1) } }
                Pill(stringResource(R.string.align_end), layer.align == 2) { state.update(id) { it.copy(align = 2) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                ColorChip(stringResource(R.string.text_highlight), layer.textBg) { onColor(ColorTarget.TEXT_BG) }
                if ((layer.textBg ushr 24) > 0L) Pill(stringResource(R.string.remove)) { state.update(id) { it.copy(textBg = 0L) } }
            }
        }

        if (layer.type == LayerType.IMAGE || (layer.type == LayerType.SHAPE && layer.shape == ShapeKind.ROUND_RECT && layer.element.isEmpty())) {
            SectionTitle(stringResource(R.string.corner))
            LabeledSlider(stringResource(R.string.corner), layer.corner, 0f..0.5f, "${(layer.corner * 100).toInt()}%",
                { v -> state.updateLive(id) { it.copy(corner = v) } }, fin)
        }

        SectionTitle(stringResource(R.string.outline))
        LabeledSlider(stringResource(R.string.thickness), layer.strokeW, 0f..40f, "${layer.strokeW.toInt()}",
            { v -> state.updateLive(id) { it.copy(strokeW = v) } }, fin)
        if (layer.strokeW > 0f) ColorChip(stringResource(R.string.outline_color), layer.strokeColor) { onColor(ColorTarget.STROKE) }

        if (layer.type != LayerType.IMAGE) {
            SectionTitle(stringResource(R.string.shadow))
            LabeledSlider(stringResource(R.string.blur), layer.shadowBlur, 0f..80f, "${layer.shadowBlur.toInt()}",
                { v -> state.updateLive(id) { it.copy(shadowBlur = v) } }, fin)
            if (layer.shadowBlur > 0f) ColorChip(stringResource(R.string.shadow_color), layer.shadowColor) { onColor(ColorTarget.SHADOW) }
        }
    }
}

// ----------------------------------------------------------------- تعديل الصور

@Composable
fun ImageAdjustContent(state: EditorState, layer: Layer, onRemoveBg: () -> Unit, onFlip: () -> Unit) {
    val id = layer.id
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.adjust), style = MaterialTheme.typography.titleLarge)
        LabeledSlider(stringResource(R.string.brightness), layer.bright, -0.5f..0.5f, "%+.0f".format(layer.bright * 100),
            { v -> state.updateLive(id) { it.copy(bright = v) } }, state::finish)
        LabeledSlider(stringResource(R.string.contrast), layer.contrast, 0.5f..1.8f, "%.0f%%".format(layer.contrast * 100),
            { v -> state.updateLive(id) { it.copy(contrast = v) } }, state::finish)
        LabeledSlider(stringResource(R.string.saturation), layer.sat, 0f..2f, "%.0f%%".format(layer.sat * 100),
            { v -> state.updateLive(id) { it.copy(sat = v) } }, state::finish)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Pill(stringResource(R.string.reset)) { state.update(id) { it.copy(bright = 0f, contrast = 1f, sat = 1f) } }
            Pill(stringResource(R.string.flip)) { onFlip() }
            if (!layer.imagePath.startsWith("asset:")) {
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(HibrGradient).clickable(onClick = onRemoveBg)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoFixHigh, null, tint = Color(0xFF17143A), modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.remove_bg), Modifier.padding(start = 6.dp), color = Color(0xFF17143A), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------- إزالة الخلفية

@Composable
fun RemoveBgContent(busy: Boolean, isPremium: Boolean, onAuto: () -> Unit, onColor: (Int) -> Unit) {
    var tol by remember { mutableFloatStateOf(30f) }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.remove_bg), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.remove_bg_hint), color = TextLo, style = MaterialTheme.typography.bodyMedium)
        if (busy) {
            Text(stringResource(R.string.processing), color = Rose, style = MaterialTheme.typography.titleSmall)
        } else {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(HibrGradient).clickable(onClick = onAuto).padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(if (isPremium) R.string.remove_bg_auto else R.string.remove_bg_auto_ad),
                    color = Color(0xFF17143A), style = MaterialTheme.typography.labelLarge,
                )
            }
            Text(stringResource(R.string.remove_bg_color_title), color = Rose, style = MaterialTheme.typography.labelLarge)
            Text(stringResource(R.string.remove_bg_color_hint), color = TextLo, style = MaterialTheme.typography.labelSmall)
            LabeledSlider(stringResource(R.string.tolerance), tol, 5f..80f, "${tol.toInt()}", { tol = it }, {})
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink2).clickable { onColor(tol.toInt()) }.padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(if (isPremium) R.string.remove_bg_by_color else R.string.remove_bg_by_color_ad),
                    color = TextHi, style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

// ----------------------------------------------------------------- المحاذاة

@Composable
fun AlignContent(onAlign: (Int?, Int?) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.align_page), style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Pill(stringResource(R.string.page_left)) { onAlign(-1, null) }
            Pill(stringResource(R.string.page_hcenter)) { onAlign(0, null) }
            Pill(stringResource(R.string.page_right)) { onAlign(1, null) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Pill(stringResource(R.string.page_top)) { onAlign(null, -1) }
            Pill(stringResource(R.string.page_vcenter)) { onAlign(null, 0) }
            Pill(stringResource(R.string.page_bottom)) { onAlign(null, 1) }
            Pill(stringResource(R.string.page_center)) { onAlign(0, 0) }
        }
    }
}
