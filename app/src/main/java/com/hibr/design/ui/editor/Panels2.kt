package com.hibr.design.ui.editor

import android.media.MediaPlayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.hibr.design.R
import com.hibr.design.data.Entitlements
import com.hibr.design.engine.Anim
import com.hibr.design.engine.VideoExporter
import com.hibr.design.engine.VideoOptions
import com.hibr.design.engine.VideoTier
import com.hibr.design.model.Doc
import com.hibr.design.model.Layer
import kotlinx.coroutines.launch
import com.hibr.design.data.FontStore
import com.hibr.design.data.PhotoLibrary
import com.hibr.design.data.Services
import com.hibr.design.engine.ElementDef
import com.hibr.design.engine.Elements
import com.hibr.design.engine.IconStore
import com.hibr.design.engine.ShapePaths
import com.hibr.design.model.ShapeKind
import com.hibr.design.ui.theme.HibrGradient
import com.hibr.design.ui.theme.HibrGradientSoft
import com.hibr.design.ui.theme.Ink2
import com.hibr.design.ui.theme.Rose
import com.hibr.design.ui.theme.TextHi
import com.hibr.design.ui.theme.TextLo
import com.hibr.design.ui.theme.Violet

@Composable
private fun isArabicUi(): Boolean = LocalConfiguration.current.locales[0].language != "en"

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Violet else Ink2)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) { Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge) }
}

@Composable
private fun GradientButton(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(HibrGradient)
            .clickable { onClick() }
            .padding(14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color(0xFF17143A))
        Text(text, Modifier.padding(start = 8.dp), color = Color(0xFF17143A), style = MaterialTheme.typography.labelLarge)
    }
}

// ---------------------------------------------------------------- العناصر

@Composable
private fun ElementThumb(def: ElementDef, modifier: Modifier = Modifier) {
    val path = remember(def.id) {
        val p = android.graphics.Path()
        val s = 100f
        val w = if (def.aspect >= 1f) s else s * def.aspect
        val h = if (def.aspect >= 1f) s / def.aspect else s
        def.build(p, w, h)
        p
    }
    Canvas(modifier.fillMaxSize().padding(14.dp)) {
        val k = size.width / 100f
        val p = android.graphics.Path(path)
        val m = android.graphics.Matrix()
        m.setScale(k, k)
        m.postTranslate(size.width / 2f, size.height / 2f)
        p.transform(m)
        p.fillType = path.fillType
        drawPath(p.asComposePath(), HibrGradientSoft)
    }
}

@Composable
private fun ShapeThumb(kind: ShapeKind, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize().padding(16.dp)) {
        val p = android.graphics.Path()
        ShapePaths.build(p, kind, size.width, size.height, 0.2f)
        p.offset(size.width / 2f, size.height / 2f)
        drawPath(p.asComposePath(), HibrGradientSoft)
    }
}

@Composable
fun ElementsSheetContent(onShape: (ShapeKind) -> Unit, onElement: (ElementDef) -> Unit) {
    val ar = isArabicUi()
    var cat by remember { mutableStateOf("basic") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            stringResource(R.string.add_shape), Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.titleLarge,
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Chip(stringResource(R.string.cat_basic), cat == "basic") { cat = "basic" }
            for (c in Elements.categories) Chip(if (ar) c.ar else c.en, cat == c.id) { cat = c.id }
        }
        val list = remember(cat) { Elements.all.filter { it.cat == cat } }
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxWidth().height(420.dp).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (cat == "basic") {
                items(ShapeKind.entries.toList(), key = { it.name }) { k ->
                    Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Ink2).clickable { onShape(k) }) {
                        ShapeThumb(k)
                    }
                }
            } else {
                items(list, key = { it.id }) { d ->
                    Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Ink2).clickable { onElement(d) }) {
                        ElementThumb(d)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- الأيقونات

@Composable
fun IconsSheetContent(onPick: (IconStore.Icon) -> Unit) {
    var query by remember { mutableStateOf("") }
    val version = IconStore.version // اشتراك: إعادة التركيب عند اكتمال التحميل
    val list = remember(query, version) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) IconStore.all() else IconStore.all().filter { it.name.contains(q) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            placeholder = { Text(stringResource(R.string.search_icons)) },
            keyboardOptions = KeyboardOptions.Default,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        if (!IconStore.ready) {
            Text(stringResource(R.string.loading), Modifier.padding(16.dp), color = TextLo)
        }
        Text(
            "${list.size}", Modifier.padding(horizontal = 20.dp), color = TextLo,
            style = MaterialTheme.typography.labelSmall,
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            modifier = Modifier.fillMaxWidth().height(400.dp).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(list, key = { it.id }) { ic ->
                Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(Ink2).clickable { onPick(ic) }) {
                    Canvas(Modifier.fillMaxSize()) {
                        val src = IconStore.pathFor(ic) ?: return@Canvas
                        val p = android.graphics.Path(src)
                        val sc = size.width * 0.58f / ic.view
                        val m = android.graphics.Matrix()
                        m.setScale(sc, sc)
                        m.postTranslate((size.width - ic.view * sc) / 2f, (size.height - ic.view * sc) / 2f)
                        p.transform(m)
                        p.fillType = if (ic.evenOdd) android.graphics.Path.FillType.EVEN_ODD else android.graphics.Path.FillType.WINDING
                        drawPath(p.asComposePath(), Color.White)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- الصور

@Composable
fun AssetImage(path: String, modifier: Modifier = Modifier) {
    val images = Services.images
    images.version
    val bmp = images.get(path)
    if (bmp != null) {
        val ib: ImageBitmap = remember(bmp) { bmp.asImageBitmap() }
        Image(ib, null, modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier.background(Ink2))
    }
}

@Composable
fun PhotosSheetContent(onGallery: () -> Unit, onPick: (PhotoLibrary.Photo) -> Unit) {
    val ctx = LocalContext.current
    val ar = isArabicUi()
    val photos = remember { PhotoLibrary.all(ctx) }
    var cat by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GradientButton(Icons.Rounded.FileUpload, stringResource(R.string.from_gallery), onGallery)
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Chip(stringResource(R.string.all), cat == "") { cat = "" }
            for (c in PhotoLibrary.categories) Chip(if (ar) c.ar else c.en, cat == c.id) { cat = c.id }
        }
        val list = remember(cat) { photos.filter { cat.isEmpty() || it.cat == cat } }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxWidth().height(430.dp).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(list, key = { it.id }) { ph ->
                AssetImage(
                    ph.thumb,
                    Modifier.aspectRatio(9f / 16f).clip(RoundedCornerShape(14.dp)).clickable { onPick(ph) },
                )
            }
        }
    }
}

@Composable
fun BackgroundImagesRow(current: String, onPick: (String) -> Unit) {
    val ctx = LocalContext.current
    val photos = remember { PhotoLibrary.all(ctx) }
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.bg_images), Modifier.padding(horizontal = 20.dp),
            color = TextLo, style = MaterialTheme.typography.labelMedium,
        )
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Box(
                    Modifier.height(130.dp).aspectRatio(9f / 16f).clip(RoundedCornerShape(12.dp)).background(Ink2)
                        .border(if (current.isEmpty()) 2.dp else 0.dp, Rose, RoundedCornerShape(12.dp))
                        .clickable { onPick("") },
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(R.string.none), color = TextHi, style = MaterialTheme.typography.labelMedium) }
            }
            items(photos, key = { it.id }) { ph ->
                AssetImage(
                    ph.thumb,
                    Modifier.height(130.dp).aspectRatio(9f / 16f).clip(RoundedCornerShape(12.dp))
                        .border(if (current == ph.full) 2.dp else 0.dp, Rose, RoundedCornerShape(12.dp))
                        .clickable { onPick(ph.full) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- الموسيقى

private class Previewer {
    var playing by mutableStateOf("")
    private var mp: MediaPlayer? = null

    fun toggle(id: String) {
        val wasPlaying = playing == id
        stop()
        if (wasPlaying) return
        val p = Services.music.createPlayer(id) ?: return
        mp = p
        p.start()
        playing = id
    }

    fun stop() {
        try { mp?.stop() } catch (_: Exception) {}
        mp?.release()
        mp = null
        playing = ""
    }
}

@Composable
fun MusicSheetContent(
    current: String,
    volume: Float,
    onPick: (String) -> Unit,
    onVolume: (Float) -> Unit,
    onVolumeDone: () -> Unit,
    onImport: () -> Unit,
) {
    val ar = isArabicUi()
    val store = Services.music
    val prev = remember { Previewer() }
    DisposableEffect(Unit) { onDispose { prev.stop() } }
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item { GradientButton(Icons.Rounded.FileUpload, stringResource(R.string.import_music), onImport) }
        item {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.volume), color = TextLo, style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = volume, onValueChange = onVolume, onValueChangeFinished = onVolumeDone,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = Rose, activeTrackColor = Violet, inactiveTrackColor = Ink2),
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                )
            }
        }
        item {
            TrackRow(
                title = stringResource(R.string.no_music), sub = "", selected = current.isEmpty(),
                playing = false, showPlay = false, onSelect = { onPick("") }, onPlay = {},
            )
        }
        val tracks = store.appTracks + store.userTracks
        items(tracks, key = { it.id }) { t ->
            TrackRow(
                title = if (ar) t.ar else t.en,
                sub = if (t.user) stringResource(R.string.my_music) else t.mood,
                selected = current == t.id,
                playing = prev.playing == t.id,
                showPlay = true,
                onSelect = { onPick(t.id) },
                onPlay = { prev.toggle(t.id) },
            )
        }
    }
}

@Composable
private fun TrackRow(
    title: String, sub: String, selected: Boolean, playing: Boolean, showPlay: Boolean,
    onSelect: () -> Unit, onPlay: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onSelect).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showPlay) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(HibrGradient).clickable(onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color(0xFF17143A))
            }
        } else {
            Box(Modifier.size(42.dp).clip(CircleShape).background(Ink2), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.MusicNote, null, tint = TextLo)
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, color = TextHi, style = MaterialTheme.typography.titleSmall)
            if (sub.isNotEmpty()) Text(sub, color = TextLo, style = MaterialTheme.typography.labelSmall)
        }
        if (selected) Icon(Icons.Rounded.Check, null, tint = Rose)
    }
}

// ---------------------------------------------------------------- الخطوط

@Composable
fun FontsSheetContent(current: String, onPick: (String) -> Unit, onImport: () -> Unit) {
    val store = Services.fonts
    val ar = isArabicUi()
    var lang by remember { mutableStateOf("ar") }   // ar | en | user
    var cat by remember { mutableStateOf("") }
    val cats = listOf(
        "" to (if (ar) "الكل" else "All"),
        "sans" to (if (ar) "سانس" else "Sans"),
        "serif" to (if (ar) "سيريف" else "Serif"),
        "display" to (if (ar) "عناوين" else "Display"),
        "script" to (if (ar) "مخطوط" else "Script"),
        "kufi" to (if (ar) "كوفي" else "Kufi"),
        "naskh" to (if (ar) "نسخ" else "Naskh"),
        "mono" to (if (ar) "أحادي" else "Mono"),
    )
    val list: List<FontStore.Item> = when (lang) {
        "user" -> store.userFonts
        "ar" -> store.appFonts.filter { it.arabic && (cat.isEmpty() || it.cat == cat) }
        else -> store.appFonts.filter { !it.arabic && (cat.isEmpty() || it.cat == cat) }
    }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val pick: (FontStore.Item) -> Unit = { item ->
        if (store.isAvailable(item.id)) {
            onPick(item.id)
        } else if (!store.downloading.containsKey(item.file)) {
            scope.launch {
                if (store.download(item)) onPick(item.id)
                else Toast.makeText(ctx, R.string.font_download_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GradientButton(Icons.Rounded.FileUpload, stringResource(R.string.import_font), onImport)
        Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(stringResource(R.string.fonts_arabic), lang == "ar") { lang = "ar" }
            Chip(stringResource(R.string.fonts_english), lang == "en") { lang = "en" }
            Chip(stringResource(R.string.my_fonts), lang == "user") { lang = "user" }
        }
        if (lang != "user") {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) { for ((id, label) in cats) Chip(label, cat == id) { cat = id } }
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(list, key = { it.id }) { f -> FontRow(f, current, pick) }
        }
    }
}

@Composable
private fun FontRow(item: FontStore.Item, current: String, onPick: (FontStore.Item) -> Unit) {
    val store = Services.fonts
    val available = store.isAvailable(item.id)
    val progress = store.downloading[item.file]
    val family = remember(item.id, store.version, available) { FontFamily(store.typeface(item.id)) }
    Row(
        Modifier.fillMaxWidth().clickable { onPick(item) }.padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.font_sample),
                fontFamily = if (available) family else FontFamily.Default,
                fontSize = 26.sp,
                color = if (available) TextHi else TextLo,
            )
            Text(item.name, color = TextLo, style = MaterialTheme.typography.labelSmall)
        }
        if (progress != null) {
            CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(22.dp), color = Rose, strokeWidth = 2.5.dp)
        } else if (!available) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.size > 0) Text("${(item.size / 1024).coerceAtLeast(1)} KB", color = TextLo, style = MaterialTheme.typography.labelSmall)
                Icon(Icons.Rounded.CloudDownload, null, tint = TextLo, modifier = Modifier.padding(start = 6.dp).size(22.dp))
            }
        } else if (item.id == current) {
            Icon(Icons.Rounded.Check, null, tint = Rose, modifier = Modifier.size(22.dp))
        }
    }
}

// ---------------------------------------------------------------- التصدير

@Composable
fun ExportSheetContent(
    doc: Doc,
    onDuration: (Float) -> Unit,
    onDurationDone: () -> Unit,
    onImage: () -> Unit,
    onPdf: () -> Unit,
    onVideo: (VideoOptions) -> Unit,
) {
    val ctx = LocalContext.current
    var fmt by remember { mutableStateOf("video") }
    var tier by remember { mutableStateOf(VideoTier.HD) }
    var fps by remember { mutableStateOf(30) }
    val allowed = Entitlements.allowed(ctx, tier)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.export_title), style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(stringResource(R.string.fmt_video), fmt == "video") { fmt = "video" }
            Chip(stringResource(R.string.fmt_image), fmt == "image") { fmt = "image" }
            Chip(stringResource(R.string.fmt_pdf), fmt == "pdf") { fmt = "pdf" }
        }
        when (fmt) {
            "image" -> {
                Text("PNG · ${doc.width}×${doc.height}", color = TextLo, style = MaterialTheme.typography.bodyMedium)
                GradientButton(Icons.Rounded.Check, stringResource(R.string.export_title), onImage)
            }
            "pdf" -> {
                Text(stringResource(R.string.pdf_hint), color = TextLo, style = MaterialTheme.typography.bodyMedium)
                GradientButton(Icons.Rounded.Check, stringResource(R.string.export_title), onPdf)
            }
            else -> {
                Text(stringResource(R.string.quality), color = TextLo, style = MaterialTheme.typography.labelMedium)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (t in VideoTier.entries) {
                        val gate = Entitlements.gateFor(t)
                        val locked = !Entitlements.allowed(ctx, t)
                        val name = when (t) { VideoTier.HD -> "HD"; VideoTier.FHD -> "Full HD"; VideoTier.QHD -> "2K"; VideoTier.UHD -> "4K" }
                        val tag = when (gate) {
                            Entitlements.Gate.FREE -> ""
                            Entitlements.Gate.AD -> " · " + stringResource(R.string.gate_ad)
                            Entitlements.Gate.PREMIUM -> " · " + stringResource(R.string.gate_premium)
                        }
                        Chip(name + tag + if (locked) " 🔒" else "", tier == t) { tier = t }
                    }
                }
                Text(stringResource(R.string.fps), color = TextLo, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("30 fps", fps == 30) { fps = 30 }
                    Chip("60 fps", fps == 60) { fps = 60 }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.duration), color = TextLo, style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = doc.durationSec, onValueChange = onDuration, onValueChangeFinished = onDurationDone,
                        valueRange = 3f..60f,
                        colors = SliderDefaults.colors(thumbColor = Rose, activeTrackColor = Violet, inactiveTrackColor = Ink2),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    )
                    Text("${doc.durationSec.toInt()}s", color = TextHi, style = MaterialTheme.typography.labelLarge)
                }
                val (ow, oh) = VideoExporter.outputSize(doc.width, doc.height, tier)
                Text("$ow×$oh · $fps fps · ${doc.durationSec.toInt()}s", color = TextLo, style = MaterialTheme.typography.bodyMedium)
                val gateNow = Entitlements.gateFor(tier)
                if (!allowed) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, null, tint = Rose, modifier = Modifier.size(18.dp))
                        Text(
                            stringResource(if (gateNow == Entitlements.Gate.AD) R.string.tier_ad_hint else R.string.tier_premium_hint),
                            Modifier.padding(start = 6.dp),
                            color = TextLo, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                val label = when {
                    allowed -> R.string.export_title
                    gateNow == Entitlements.Gate.AD -> R.string.watch_ad_export
                    else -> R.string.unlock_premium_export
                }
                GradientButton(Icons.Rounded.Check, stringResource(label)) {
                    onVideo(VideoOptions(tier, fps, doc.durationSec))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- الحركة

@Composable
fun AnimSheetContent(
    layer: Layer,
    onIn: (String) -> Unit,
    onLoop: (String) -> Unit,
    onDelay: (Float) -> Unit,
    onDur: (Float) -> Unit,
    onFinish: () -> Unit,
) {
    val ar = isArabicUi()
    val inLabels = mapOf(
        "none" to ("بدون" to "None"), "fade" to ("ظهور تدريجي" to "Fade"), "slideUp" to ("انزلاق للأعلى" to "Slide up"),
        "slideDown" to ("انزلاق للأسفل" to "Slide down"), "slideLeft" to ("من اليمين" to "From right"),
        "slideRight" to ("من اليسار" to "From left"), "zoom" to ("تكبير" to "Zoom"),
        "pop" to ("نبضة دخول" to "Pop"), "rotate" to ("دوران" to "Spin in"),
    )
    val loopLabels = mapOf(
        "none" to ("بدون" to "None"), "float" to ("طفو" to "Float"), "pulse" to ("نبض" to "Pulse"),
        "spin" to ("دوران مستمر" to "Spin"), "swing" to ("تأرجح" to "Swing"), "blink" to ("وميض" to "Blink"),
    )
    val sliderColors = SliderDefaults.colors(thumbColor = Rose, activeTrackColor = Violet, inactiveTrackColor = Ink2)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.anim_in), color = TextLo, style = MaterialTheme.typography.labelMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (k in Anim.ins) {
                val l = inLabels[k]!!
                Chip(if (ar) l.first else l.second, layer.animIn == k) { onIn(k) }
            }
        }
        Text(stringResource(R.string.anim_loop), color = TextLo, style = MaterialTheme.typography.labelMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (k in Anim.loops) {
                val l = loopLabels[k]!!
                Chip(if (ar) l.first else l.second, layer.animLoop == k) { onLoop(k) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.delay), color = TextLo, style = MaterialTheme.typography.labelMedium)
            Slider(
                value = layer.animDelay, onValueChange = onDelay, onValueChangeFinished = onFinish,
                valueRange = 0f..6f, colors = sliderColors, modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Text("%.1fs".format(layer.animDelay), color = TextHi, style = MaterialTheme.typography.labelLarge)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.anim_duration), color = TextLo, style = MaterialTheme.typography.labelMedium)
            Slider(
                value = layer.animDur, onValueChange = onDur, onValueChangeFinished = onFinish,
                valueRange = 0.2f..3f, colors = sliderColors, modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Text("%.1fs".format(layer.animDur), color = TextHi, style = MaterialTheme.typography.labelLarge)
        }
    }
}
