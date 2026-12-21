@file:OptIn(ExperimentalFoundationApi::class)

package com.hibr.design.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.IconButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.hibr.design.R
import com.hibr.design.data.BillingManager
import com.hibr.design.data.Services
import com.hibr.design.engine.IconStore
import com.hibr.design.engine.Renderer
import com.hibr.design.model.Doc
import com.hibr.design.model.DocSizes
import com.hibr.design.model.Templates
import com.hibr.design.model.blankDoc
import com.hibr.design.ui.theme.HibrGradient
import com.hibr.design.ui.theme.HibrGradientSoft
import com.hibr.design.ui.theme.Ink0
import com.hibr.design.ui.theme.Ink1
import com.hibr.design.ui.theme.Rose
import com.hibr.design.ui.theme.TextHi
import com.hibr.design.ui.theme.TextLo
import com.hibr.design.ui.theme.Violet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(onOpen: (Doc) -> Unit, refreshKey: Int, onSettings: () -> Unit, onPremium: () -> Unit) {
    val isArabic = LocalConfiguration.current.locales[0].language != "en"
    var projects by remember { mutableStateOf<List<Doc>>(emptyList()) }
    var toDelete by remember { mutableStateOf<Doc?>(null) }
    var tplCat by remember { mutableStateOf("") }
    var showCustom by remember { mutableStateOf(false) }
    LaunchedEffect(refreshKey) {
        projects = withContext(Dispatchers.IO) { Services.projects.list() }
    }
    val untitled = stringResource(R.string.untitled)

    Box(Modifier.fillMaxSize()) {
        Backdrop()
        LazyColumn(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        ) {
            item { Header(onSettings, onPremium) }
            item {
                HeroCard(onClick = { onOpen(blankDoc(untitled, DocSizes.STORY)) })
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.new_design), style = MaterialTheme.typography.titleLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Column(
                                Modifier
                                    .width(112.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(HibrGradient)
                                    .clickable { showCustom = true }
                                    .padding(vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Add, null, tint = Color(0xFF17143A), modifier = Modifier.size(46.dp))
                                Text(stringResource(R.string.custom_size), color = Color(0xFF17143A), style = MaterialTheme.typography.labelLarge)
                                Text("W × H", color = Color(0xFF17143A).copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        items(DocSizes.presets, key = { it.id }) { pr ->
                            SizeCard(
                                Modifier.width(112.dp),
                                if (isArabic) pr.ar else pr.en,
                                "${pr.w}×${pr.h}",
                                pr.w to pr.h,
                            ) { onOpen(blankDoc(if (isArabic) pr.ar else pr.en, pr.w to pr.h)) }
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.templates), style = MaterialTheme.typography.titleLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { CatChip(stringResource(R.string.cat_all_templates), tplCat.isEmpty()) { tplCat = "" } }
                        items(Templates.categories, key = { it.id }) { c ->
                            CatChip(if (isArabic) c.ar else c.en, tplCat == c.id) { tplCat = c.id }
                        }
                    }
                    val shown = remember(tplCat) { Templates.all.filter { tplCat.isEmpty() || it.cat == tplCat } }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(shown.take(3), key = { it.nameEn }) { t -> TemplateCard(t, isArabic, onOpen) }
                        if (!BillingManager.isPremium) item(key = "native_ad") { NativeAdCard() }
                        items(shown.drop(3), key = { it.nameEn }) { t -> TemplateCard(t, isArabic, onOpen) }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.my_projects), style = MaterialTheme.typography.titleLarge)
                    if (projects.isEmpty()) {
                        Text(stringResource(R.string.no_projects), color = TextLo, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(projects, key = { it.id }) { p ->
                                Column(
                                    Modifier.combinedClickable(
                                        onClick = { onOpen(p) },
                                        onLongClick = { toDelete = p },
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    DocThumb(p, Modifier.height(170.dp))
                                    Text(p.name, color = TextHi, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustom) {
        CustomSizeDialog(
            onDismiss = { showCustom = false },
            onCreate = { w, h ->
                showCustom = false
                onOpen(blankDoc(untitled, w to h))
            },
        )
    }

    val d = toDelete
    if (d != null) {
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = Ink1,
            title = { Text(stringResource(R.string.delete_project), color = TextHi) },
            text = { Text(d.name, color = TextLo) },
            confirmButton = {
                TextButton(onClick = {
                    Services.projects.delete(d.id)
                    projects = projects.filterNot { it.id == d.id }
                    toDelete = null
                }) { Text(stringResource(R.string.yes_delete), color = Rose) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel), color = TextLo) } },
        )
    }
}

@Composable
private fun CatChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Violet else Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) { Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge) }
}

@Composable
private fun Backdrop() {
    Canvas(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Ink0, Ink1)))) {
        val r = size.width * 0.9f
        drawCircle(
            Brush.radialGradient(listOf(Violet.copy(alpha = 0.40f), Color.Transparent), Offset(size.width * 0.95f, size.height * 0.04f), r),
            radius = r, center = Offset(size.width * 0.95f, size.height * 0.04f),
        )
        drawCircle(
            Brush.radialGradient(listOf(Rose.copy(alpha = 0.22f), Color.Transparent), Offset(size.width * 0.05f, size.height * 0.75f), r),
            radius = r, center = Offset(size.width * 0.05f, size.height * 0.75f),
        )
    }
}

@Composable
private fun TemplateCard(t: com.hibr.design.model.TemplateDef, isArabic: Boolean, onOpen: (Doc) -> Unit) {
    val doc = remember(t.nameEn) { t.build() }
    Column(
        Modifier.clickable { onOpen(t.build()) },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DocThumb(doc, Modifier.height(210.dp))
        Text(if (isArabic) t.nameAr else t.nameEn, color = TextHi, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Header(onSettings: () -> Unit, onPremium: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.ic_logo), null, Modifier.size(58.dp))
        Column(Modifier.padding(horizontal = 14.dp).weight(1f)) {
            Text(
                stringResource(R.string.app_name),
                style = TextStyle(brush = HibrGradient, fontSize = MaterialTheme.typography.headlineLarge.fontSize * 1.1f,
                    fontFamily = MaterialTheme.typography.headlineLarge.fontFamily,
                    fontWeight = MaterialTheme.typography.headlineLarge.fontWeight),
            )
            Text(stringResource(R.string.tagline), color = TextLo, style = MaterialTheme.typography.bodyMedium)
        }
        if (!BillingManager.isPremium) {
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(HibrGradient).clickable(onClick = onPremium)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Star, null, tint = Color(0xFF17143A), modifier = Modifier.size(16.dp))
                Text(
                    stringResource(R.string.premium_short), Modifier.padding(start = 4.dp),
                    color = Color(0xFF17143A), style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, null, tint = TextHi) }
    }
}

@Composable
private fun HeroCard(onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF5B3BFF), Color(0xFFFF4F9A), Color(0xFFFF9A3D))))
            .clickable(onClick = onClick)
            .padding(24.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.hero_title), color = Color.White, style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.hero_sub), color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(Color.White).padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Add, null, tint = Color(0xFF17143A), modifier = Modifier.size(20.dp))
                Text(
                    stringResource(R.string.start_blank),
                    Modifier.padding(start = 6.dp), color = Color(0xFF17143A),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun SizeCard(modifier: Modifier, label: String, dims: String, size: Pair<Int, Int>, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.height(46.dp), contentAlignment = Alignment.Center) {
            val ratio = size.first.toFloat() / size.second
            val m = if (ratio >= 1f) Modifier.width(46.dp).aspectRatio(ratio) else Modifier.height(46.dp).aspectRatio(ratio)
            Box(m.clip(RoundedCornerShape(5.dp)).background(HibrGradientSoft))
        }
        Text(label, color = TextHi, style = MaterialTheme.typography.labelLarge)
        Text(dims, color = TextLo, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun DocThumb(doc: Doc, modifier: Modifier = Modifier) {
    val renderer = remember { Renderer(Services.fonts) { Services.images.get(thumbOf(it)) } }
    val shape = RoundedCornerShape(14.dp)
    Canvas(
        modifier
            .aspectRatio(doc.width.toFloat() / doc.height)
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
    ) {
        Services.images.version
        IconStore.version
        val s = size.width / doc.width
        drawIntoCanvas { c ->
            val nc = c.nativeCanvas
            nc.save()
            nc.scale(s, s)
            nc.clipRect(0f, 0f, doc.width.toFloat(), doc.height.toFloat())
            renderer.draw(nc, doc)
            nc.restore()
        }
    }
}

/** للمصغّرات: نستخدم نسخة الصورة الصغيرة إن وُجدت بدل فك الصورة الكاملة. */
private fun thumbOf(path: String): String =
    if (path.startsWith("asset:images/") && path.endsWith(".jpg") && !path.endsWith("_t.jpg"))
        path.removeSuffix(".jpg") + "_t.jpg"
    else path

@Composable
private fun CustomSizeDialog(onDismiss: () -> Unit, onCreate: (Int, Int) -> Unit) {
    var w by remember { mutableStateOf("1080") }
    var h by remember { mutableStateOf("1080") }
    val wi = w.toIntOrNull()
    val hi = h.toIntOrNull()
    val valid = wi != null && hi != null && wi in 100..8000 && hi in 100..8000
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ink1,
        title = { Text(stringResource(R.string.custom_size), color = TextHi) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.custom_size_hint), color = TextLo, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = w, onValueChange = { w = it.filter(Char::isDigit).take(4) },
                        label = { Text(stringResource(R.string.width_px)) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = h, onValueChange = { h = it.filter(Char::isDigit).take(4) },
                        label = { Text(stringResource(R.string.height_px)) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (!valid) Text(stringResource(R.string.custom_size_range), color = Rose, style = MaterialTheme.typography.labelSmall)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (valid) onCreate(wi!!, hi!!) }, enabled = valid) { Text(stringResource(R.string.create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = TextLo) } },
    )
}
