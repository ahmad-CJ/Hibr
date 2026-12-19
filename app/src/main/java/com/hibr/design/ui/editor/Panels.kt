@file:OptIn(ExperimentalMaterial3Api::class)

package com.hibr.design.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hibr.design.R
import com.hibr.design.data.Services
import com.hibr.design.engine.ShapePaths
import com.hibr.design.model.ShapeKind
import com.hibr.design.ui.theme.HibrGradient
import com.hibr.design.ui.theme.HibrGradientSoft
import com.hibr.design.ui.theme.Ink1
import com.hibr.design.ui.theme.Ink2
import com.hibr.design.ui.theme.Rose
import com.hibr.design.ui.theme.TextHi
import com.hibr.design.ui.theme.TextLo
import com.hibr.design.ui.theme.Violet

@Composable
fun HibrSheet(onDismiss: () -> Unit, fullHeight: Boolean = false, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = fullHeight),
        containerColor = Ink1,
        contentColor = TextHi,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) { content() }
    }
}

private val Palette: List<Long> = listOf(
    0xFFFFFFFF, 0xFFF3F1FF, 0xFFD9D6EE, 0xFF9B96C9, 0xFF4A4678, 0xFF17143A, 0xFF0E0B1F, 0xFF000000, 0xFFF6EFE3, 0xFFC9A24B,
    0xFFFF4F9A, 0xFFFF2D55, 0xFFFF6B35, 0xFFFF9A3D, 0xFFFFC857, 0xFFFFE29A, 0xFFFFF176, 0xFFC6F135, 0xFF4ADE80, 0xFF16A34A,
    0xFF0B4B4A, 0xFF14B8A6, 0xFF38BDF8, 0xFF2563EB, 0xFF2A1F6B, 0xFF7B5CFF, 0xFFA855F7, 0xFFD946EF, 0xFF8B5E3C, 0xFF7F1D1D,
)

@Composable
fun ColorPickerPanel(color: Long, onColor: (Long) -> Unit, onFinish: () -> Unit) {
    val init = remember {
        FloatArray(3).also { android.graphics.Color.colorToHSV(color.toInt(), it) }
    }
    var h by remember { mutableFloatStateOf(init[0]) }
    var s by remember { mutableFloatStateOf(init[1]) }
    var v by remember { mutableFloatStateOf(init[2]) }

    fun push() {
        val c = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)).toLong() and 0xFFFFFFFFL
        onColor(c)
    }

    fun pick(c: Long) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(c.toInt(), arr)
        h = arr[0]; s = arr[1]; v = arr[2]
        onColor(c)
        onFinish()
    }

    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in Palette.chunked(10)) {
            Row(Modifier.fillMaxWidth()) {
                for (c in row) {
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .clickable { pick(c) }
                    )
                }
            }
        }
        val colors = SliderDefaults.colors(thumbColor = Rose, activeTrackColor = Violet, inactiveTrackColor = Ink2)
        Slider(
            value = h, onValueChange = { h = it; push() }, onValueChangeFinished = onFinish,
            valueRange = 0f..360f, colors = colors,
        )
        Slider(
            value = s, onValueChange = { s = it; push() }, onValueChangeFinished = onFinish,
            valueRange = 0f..1f, colors = colors,
        )
        Slider(
            value = v, onValueChange = { v = it; push() }, onValueChangeFinished = onFinish,
            valueRange = 0f..1f, colors = colors,
        )
    }
}

@Composable
fun ShapesSheetContent(onPick: (ShapeKind) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.add_shape), style = MaterialTheme.typography.titleLarge)
        for (row in ShapeKind.entries.chunked(4)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (kind in row) {
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Ink2)
                            .clickable { onPick(kind) }
                    ) {
                        Canvas(Modifier.fillMaxSize().padding(20.dp)) {
                            val p = android.graphics.Path()
                            ShapePaths.build(p, kind, size.width, size.height, 0.2f)
                            p.offset(size.width / 2f, size.height / 2f)
                            drawPath(p.asComposePath(), HibrGradientSoft)
                        }
                    }
                }
                repeat(4 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}
