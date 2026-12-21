@file:OptIn(ExperimentalMaterial3Api::class)

package com.hibr.design.ui.editor

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.hibr.design.R
import com.hibr.design.ui.theme.Ink1
import com.hibr.design.ui.theme.TextHi
import com.hibr.design.ui.theme.TextLo

/** نافذة سفلية تتمدد حسب المحتوى (دون حالة نصف مفتوحة قد تُخفي المحتوى). */
@Composable
fun HibrSheet(onDismiss: () -> Unit, fullHeight: Boolean = false, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Ink1,
        contentColor = TextHi,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) { content() }
    }
}

/** الألوان الأخيرة المحفوظة على الجهاز. */
object RecentColors {
    private const val KEY = "recent_colors"
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("hibr_prefs", Context.MODE_PRIVATE)

    fun get(ctx: Context): List<Long> =
        (prefs(ctx).getString(KEY, "") ?: "").split(",").mapNotNull { it.toLongOrNull() }

    fun add(ctx: Context, c: Long) {
        val list = (listOf(c) + get(ctx).filter { it != c }).take(14)
        prefs(ctx).edit().putString(KEY, list.joinToString(",")).apply()
    }
}

private val Palette: List<Long> = listOf(
    0xFFFFFFFF, 0xFFF3F1FF, 0xFFD9D6EE, 0xFF9B96C9, 0xFF4A4678, 0xFF17143A, 0xFF0E0B1F, 0xFF000000, 0xFFF6EFE3, 0xFFC9A24B,
    0xFFFF4F9A, 0xFFFF2D55, 0xFFFF6B35, 0xFFFF9A3D, 0xFFFFC857, 0xFFFFE29A, 0xFFFFF176, 0xFFC6F135, 0xFF4ADE80, 0xFF16A34A,
    0xFF0B4B4A, 0xFF14B8A6, 0xFF38BDF8, 0xFF2563EB, 0xFF2A1F6B, 0xFF7B5CFF, 0xFFA855F7, 0xFFD946EF, 0xFF8B5E3C, 0xFF7F1D1D,
)

private fun hexOf(c: Long): String = "#%06X".format(c and 0xFFFFFFL)

@Composable
private fun SwatchRow(title: String, colors: List<Long>, onPick: (Long) -> Unit) {
    if (colors.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = TextLo, style = MaterialTheme.typography.labelMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (c in colors) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                        .clickable { onPick(c) }
                )
            }
        }
    }
}

/**
 * منتقي ألوان كامل: مربع تدرّج (إشباع/سطوع) + شريط الطيف + إدخال HEX + قطّارة (التقاط لون من التصميم)
 * + ألوان التصميم + الألوان الأخيرة + لوحة جاهزة.
 */
@Composable
fun ColorPickerPanel(
    color: Long,
    onColor: (Long) -> Unit,
    onFinish: () -> Unit,
    docColors: List<Long> = emptyList(),
    onEyedropper: (() -> Unit)? = null,
) {
    val ctx = LocalContext.current
    val init = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(color.toInt(), it) } }
    var h by remember { mutableFloatStateOf(init[0]) }
    var s by remember { mutableFloatStateOf(init[1]) }
    var v by remember { mutableFloatStateOf(init[2]) }
    var hex by remember { mutableStateOf(hexOf(color)) }
    var current by remember { mutableStateOf(color) }
    val recent = remember { RecentColors.get(ctx) }

    fun push() {
        val c = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)).toLong() and 0xFFFFFFFFL
        current = c
        hex = hexOf(c)
        onColor(c)
    }

    fun finish() {
        onFinish()
        RecentColors.add(ctx, current)
    }

    fun setColor(c: Long) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(c.toInt(), arr)
        h = arr[0]; s = arr[1]; v = arr[2]
        current = c
        hex = hexOf(c)
        onColor(c)
        finish()
    }

    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(Color(current))
                    .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape)
            )
            OutlinedTextField(
                value = hex,
                onValueChange = { t ->
                    val up = t.uppercase().take(7)
                    hex = up
                    val clean = up.removePrefix("#")
                    if (clean.length == 6 && clean.all { it in '0'..'9' || it in 'A'..'F' }) {
                        setColor(0xFF000000L or clean.toLong(16))
                    }
                },
                singleLine = true,
                label = { Text("HEX") },
                modifier = Modifier.weight(1f),
            )
            if (onEyedropper != null) {
                IconButton(onClick = onEyedropper) {
                    Icon(Icons.Rounded.Colorize, stringResource(R.string.eyedropper), tint = TextHi)
                }
            }
        }

        // مربع الإشباع/السطوع
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.7f)
                .clip(RoundedCornerShape(14.dp))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        s = (down.position.x / size.width).coerceIn(0f, 1f)
                        v = 1f - (down.position.y / size.height).coerceIn(0f, 1f)
                        push()
                        do {
                            val ev = awaitPointerEvent()
                            ev.changes.firstOrNull()?.let {
                                s = (it.position.x / size.width).coerceIn(0f, 1f)
                                v = 1f - (it.position.y / size.height).coerceIn(0f, 1f)
                                push()
                                it.consume()
                            }
                        } while (ev.changes.any { it.pressed })
                        finish()
                    }
                }
        ) {
            val hueColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(h, 1f, 1f)))
            drawRect(hueColor)
            drawRect(Brush.horizontalGradient(listOf(Color.White, Color.Transparent)))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            val c = Offset(s * size.width, (1f - v) * size.height)
            drawCircle(Color.White, radius = 11.dp.toPx(), center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
            drawCircle(Color(current), radius = 8.dp.toPx(), center = c)
        }

        // شريط الطيف
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        h = (down.position.x / size.width).coerceIn(0f, 1f) * 360f
                        push()
                        do {
                            val ev = awaitPointerEvent()
                            ev.changes.firstOrNull()?.let {
                                h = (it.position.x / size.width).coerceIn(0f, 1f) * 360f
                                push()
                                it.consume()
                            }
                        } while (ev.changes.any { it.pressed })
                        finish()
                    }
                }
        ) {
            val stops = (0..6).map { Color(android.graphics.Color.HSVToColor(floatArrayOf(it * 60f, 1f, 1f))) }
            drawRect(Brush.horizontalGradient(stops))
            val x = (h / 360f) * size.width
            drawCircle(Color.White, radius = 13.dp.toPx(), center = Offset(x, size.height / 2f), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
        }

        SwatchRow(stringResource(R.string.doc_colors), docColors) { setColor(it) }
        SwatchRow(stringResource(R.string.recent_colors), recent) { setColor(it) }
        SwatchRow(stringResource(R.string.palette_colors), Palette) { setColor(it) }
    }
}
