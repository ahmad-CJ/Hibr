package com.hibr.design.ui.editor

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.FlipToBack
import androidx.compose.material.icons.rounded.FlipToFront
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hibr.design.R
import com.hibr.design.data.ImageCache
import com.hibr.design.data.Services
import com.hibr.design.data.AdManager
import com.hibr.design.data.Entitlements
import com.hibr.design.data.PhotoLibrary
import com.hibr.design.ui.findActivity
import com.hibr.design.engine.ElementDef
import com.hibr.design.engine.Exporter
import com.hibr.design.engine.IconStore
import com.hibr.design.engine.MediaSaver
import com.hibr.design.engine.VideoExporter
import com.hibr.design.engine.VideoOptions
import java.util.concurrent.atomic.AtomicBoolean
import com.hibr.design.engine.Renderer
import com.hibr.design.model.Doc
import com.hibr.design.model.Layer
import com.hibr.design.model.LayerType
import com.hibr.design.model.ShapeKind
import com.hibr.design.model.newId
import com.hibr.design.ui.theme.HibrGradient
import com.hibr.design.ui.theme.Ink0
import com.hibr.design.ui.theme.Ink1
import com.hibr.design.ui.theme.Ink2
import com.hibr.design.ui.theme.Rose
import com.hibr.design.ui.theme.TextHi
import com.hibr.design.ui.theme.TextLo
import com.hibr.design.ui.theme.Violet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min

private enum class Sheet { ELEMENTS, ICONS, PHOTOS, MUSIC, FONTS, COLOR, COLOR2, BG, EXPORT, ANIM }

@Composable
fun EditorScreen(initial: Doc, onClose: () -> Unit, onPaywall: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fonts = Services.fonts
    val images = Services.images
    val renderer = remember { Renderer(fonts) { images.get(it) } }
    val state = remember(initial.id) { EditorState(initial, renderer::textHeight) }

    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var editingText by remember { mutableStateOf(false) }
    var bgTarget by remember { mutableIntStateOf(0) }
    var previewing by remember { mutableStateOf(false) }
    var previewT by remember { mutableFloatStateOf(0f) }
    var exporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var saved by remember { mutableStateOf<Pair<Uri, String>?>(null) }
    val cancelFlag = remember { AtomicBoolean(false) }

    LaunchedEffect(previewing) {
        if (previewing) {
            state.select(null)
            var base = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                var t = (now - base) / 1_000_000_000f
                if (t > state.doc.durationSec) { base = now; t = 0f }
                previewT = t
            }
        }
    }

    // تأكد من تحميل الخطوط المستخدمة في المشروع (قد تكون على Cloudflare)
    LaunchedEffect(initial.id) {
        fonts.ensure(initial.layers.filter { it.type == LayerType.TEXT }.map { it.fontId })
    }

    fun toast(res: Int) = Toast.makeText(context, res, Toast.LENGTH_SHORT).show()

    fun runSimple(kind: String) {
        sheet = null
        scope.launch {
            if (!fonts.ensure(state.doc.layers.filter { it.type == LayerType.TEXT }.map { it.fontId })) toast(R.string.font_download_failed)
            val d = state.doc
            val uri = withContext(Dispatchers.Default) {
                if (kind == "pdf") Exporter.exportPdf(context, d) else Exporter.exportPng(context, d)
            }
            if (uri != null) saved = uri to (if (kind == "pdf") "application/pdf" else "image/png") else toast(R.string.save_failed)
        }
    }

    fun requestVideo(opt: VideoOptions) {
        val gate = Entitlements.gateFor(opt.tier)
        when {
            gate == Entitlements.Gate.FREE || Entitlements.hasFullAccess -> runVideo(opt)
            gate == Entitlements.Gate.PREMIUM -> {
                sheet = null
                onPaywall()
            }
            else -> {
                val act = context.findActivity()
                if (act == null || !AdManager.isOnline(context)) {
                    toast(R.string.need_internet_ad)
                } else {
                    AdManager.showRewarded(act, onEarned = { runVideo(opt) }, onFail = { toast(R.string.ad_unavailable) })
                }
            }
        }
    }

    fun runVideo(opt: VideoOptions) {
        sheet = null
        previewing = false
        cancelFlag.set(false)
        exportProgress = 0f
        exporting = true
        scope.launch {
            if (!fonts.ensure(state.doc.layers.filter { it.type == LayerType.TEXT }.map { it.fontId })) toast(R.string.font_download_failed)
            val d = state.doc
            val r = withContext(Dispatchers.Default) {
                runCatching { VideoExporter.export(context, d, opt, { cancelFlag.get() }, { p -> exportProgress = p }) }
            }
            exporting = false
            val file = r.getOrNull()
            if (file != null) {
                val uri = withContext(Dispatchers.IO) { val u = MediaSaver.saveVideo(context, file); file.delete(); u }
                if (uri != null) saved = uri to "video/mp4" else toast(R.string.save_failed)
            } else if (r.exceptionOrNull() !is VideoExporter.Cancelled) {
                toast(R.string.export_failed)
            }
        }
    }

    LaunchedEffect(state.doc) {
        if (state.isModified) {
            delay(600)
            val d = state.doc
            withContext(Dispatchers.IO) { Services.projects.save(d) }
        }
    }
    DisposableEffect(state) {
        onDispose { if (state.isModified) Services.projects.save(state.doc) }
    }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val imp = withContext(Dispatchers.IO) { images.import(uri) }
                if (imp != null) state.addLayer(imageLayer(state.doc, imp))
            }
        }
    }
    val pickFont = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { fonts.importFont(uri) }
                Toast.makeText(
                    context, if (ok) R.string.font_imported else R.string.font_invalid, Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val pickMusic = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { Services.music.importTrack(uri) }
                Toast.makeText(
                    context, if (ok) R.string.music_added else R.string.music_invalid, Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Ink0)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        TopBar(
            title = state.doc.name,
            canUndo = state.canUndo,
            canRedo = state.canRedo,
            playing = previewing,
            onBack = onClose,
            onUndo = state::undo,
            onRedo = state::redo,
            onPlay = { previewing = !previewing },
            onExport = {
                previewing = false
                sheet = Sheet.EXPORT
            },
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            DesignCanvas(
                state, renderer,
                time = if (previewing) previewT else Float.MAX_VALUE,
                previewing = previewing,
            )
            if (state.doc.layers.isEmpty()) {
                Text(
                    stringResource(R.string.tap_to_start),
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
                    color = TextLo,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        val sel = state.selected
        if (sel != null) {
            PropertiesPanel(
                state = state,
                layer = sel,
                onEditText = { editingText = true },
                onFont = { sheet = Sheet.FONTS },
                onColor = { sheet = Sheet.COLOR },
                onGradient = { sheet = Sheet.COLOR2 },
                onAnim = { sheet = Sheet.ANIM },
            )
        }
        MainToolbar(
            onText = {
                state.addLayer(textLayer(state.doc, context.getString(R.string.default_text)))
                editingText = true
            },
            onElements = { sheet = Sheet.ELEMENTS },
            onIcons = { sheet = Sheet.ICONS },
            onPhotos = { sheet = Sheet.PHOTOS },
            onBackground = { sheet = Sheet.BG },
            onMusic = { sheet = Sheet.MUSIC },
        )
    }

    if (editingText) {
        val l = state.selected
        if (l != null && l.type == LayerType.TEXT) {
            TextEditDialog(
                initial = l.text,
                onDone = { t ->
                    state.update(l.id) { it.copy(text = t) }
                    editingText = false
                },
                onCancel = { editingText = false },
            )
        } else {
            editingText = false
        }
    }

    if (exporting) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = Ink1,
            title = { Text(stringResource(R.string.exporting), color = TextHi) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LinearProgressIndicator(
                        progress = { exportProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = Rose,
                        trackColor = Ink2,
                    )
                    Text("${(exportProgress * 100).toInt()}%", color = TextLo)
                }
            },
            confirmButton = {
                TextButton(onClick = { cancelFlag.set(true) }) { Text(stringResource(R.string.cancel), color = Rose) }
            },
        )
    }
    val savedNow = saved
    if (savedNow != null) {
        AlertDialog(
            onDismissRequest = { saved = null },
            containerColor = Ink1,
            title = { Text(stringResource(R.string.export_done), color = TextHi) },
            text = { Text(stringResource(R.string.export_done_hint), color = TextLo) },
            confirmButton = {
                if (savedNow.first.scheme == "content") {
                    TextButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = savedNow.second
                            putExtra(Intent.EXTRA_STREAM, savedNow.first)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(send, null))
                        saved = null
                    }) { Text(stringResource(R.string.share)) }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    saved = null
                    context.findActivity()?.let { AdManager.maybeShowInterstitial(it) }
                }) { Text(stringResource(R.string.done), color = TextLo) }
            },
        )
    }

    when (sheet) {
        null -> Unit
        Sheet.ELEMENTS -> HibrSheet(onDismiss = { sheet = null }) {
            ElementsSheetContent(
                onShape = { kind ->
                    state.addLayer(shapeLayer(state.doc, kind))
                    sheet = null
                },
                onElement = { d ->
                    state.addLayer(elementLayer(state.doc, d))
                    sheet = null
                },
            )
        }
        Sheet.ICONS -> HibrSheet(onDismiss = { sheet = null }) {
            IconsSheetContent(onPick = { ic ->
                state.addLayer(iconLayer(state.doc, ic))
                sheet = null
            })
        }
        Sheet.PHOTOS -> HibrSheet(onDismiss = { sheet = null }) {
            PhotosSheetContent(
                onGallery = {
                    sheet = null
                    pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onPick = { ph ->
                    state.addLayer(photoLayer(state.doc, ph))
                    sheet = null
                },
            )
        }
        Sheet.MUSIC -> HibrSheet(onDismiss = { sheet = null }, fullHeight = true) {
            MusicSheetContent(
                current = state.doc.musicId,
                volume = state.doc.musicVolume,
                onPick = { id -> state.act { it.copy(musicId = id) } },
                onVolume = { v -> state.live { it.copy(musicVolume = v) } },
                onVolumeDone = state::finish,
                onImport = { pickMusic.launch(arrayOf("audio/*")) },
            )
        }
        Sheet.EXPORT -> HibrSheet(onDismiss = { sheet = null }, fullHeight = true) {
            ExportSheetContent(
                doc = state.doc,
                onDuration = { v -> state.live { it.copy(durationSec = v) } },
                onDurationDone = state::finish,
                onImage = { runSimple("png") },
                onPdf = { runSimple("pdf") },
                onVideo = { requestVideo(it) },
            )
        }
        Sheet.ANIM -> HibrSheet(onDismiss = { sheet = null; previewing = false }) {
            val l = state.selected
            if (l != null) {
                AnimSheetContent(
                    layer = l,
                    onIn = { v -> state.update(l.id) { it.copy(animIn = v) }; previewing = true },
                    onLoop = { v -> state.update(l.id) { it.copy(animLoop = v) }; previewing = true },
                    onDelay = { v -> state.updateLive(l.id) { it.copy(animDelay = v) } },
                    onDur = { v -> state.updateLive(l.id) { it.copy(animDur = v) } },
                    onFinish = state::finish,
                )
            }
        }
        Sheet.FONTS -> HibrSheet(onDismiss = { sheet = null }, fullHeight = true) {
            val id = state.selected?.id
            FontsSheetContent(
                current = state.selected?.fontId ?: "",
                onPick = { f -> if (id != null) state.update(id) { it.copy(fontId = f) } },
                onImport = { pickFont.launch(arrayOf("*/*")) },
            )
        }
        Sheet.COLOR -> HibrSheet(onDismiss = { sheet = null }) {
            val l = state.selected
            if (l != null) {
                ColorPickerPanel(
                    color = l.color,
                    onColor = { c -> state.updateLive(l.id) { it.copy(color = c) } },
                    onFinish = state::finish,
                )
            }
        }
        Sheet.COLOR2 -> HibrSheet(onDismiss = { sheet = null }) {
            val l = state.selected
            if (l != null) {
                if (l.color2 != null) {
                    TextButton(
                        onClick = { state.update(l.id) { it.copy(color2 = null) }; sheet = null },
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) { Text(stringResource(R.string.remove_gradient), color = Rose) }
                }
                ColorPickerPanel(
                    color = l.color2 ?: 0xFFFF4F9A,
                    onColor = { c -> state.updateLive(l.id) { it.copy(color2 = c) } },
                    onFinish = state::finish,
                )
            }
        }
        Sheet.BG -> HibrSheet(onDismiss = { sheet = null }, fullHeight = true) {
            val d = state.doc
            Column(Modifier.verticalScroll(rememberScrollState())) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SegChip(stringResource(R.string.color_1), bgTarget == 0) { bgTarget = 0 }
                SegChip(stringResource(R.string.color_2), bgTarget == 1) { bgTarget = 1 }
                if (d.bg2 != null) {
                    TextButton(onClick = {
                        state.act { it.copy(bg2 = null) }
                        bgTarget = 0
                    }) { Text(stringResource(R.string.remove_gradient), color = Rose) }
                }
            }
            androidx.compose.runtime.key(bgTarget) {
                ColorPickerPanel(
                    color = if (bgTarget == 0) d.bg1 else (d.bg2 ?: 0xFF7B5CFF),
                    onColor = { c ->
                        if (bgTarget == 0) state.live { it.copy(bg1 = c) } else state.live { it.copy(bg2 = c) }
                    },
                    onFinish = state::finish,
                )
            }
            BackgroundImagesRow(current = d.bgImage, onPick = { path -> state.act { it.copy(bgImage = path) } })
            }
        }
    }
}

// ---------- إنشاء العناصر ----------

private fun textLayer(doc: Doc, text: String): Layer {
    val light = android.graphics.Color.luminance(doc.bg1.toInt()) > 0.6f
    return Layer(
        id = newId(), type = LayerType.TEXT,
        cx = doc.width / 2f, cy = doc.height / 2f,
        w = doc.width * 0.7f, h = 100f,
        text = text, fontSize = doc.width * 0.1f,
        color = if (light) 0xFF17143A else 0xFFFFFFFF,
    )
}

private fun shapeLayer(doc: Doc, kind: ShapeKind): Layer {
    val wide = kind == ShapeKind.RECT || kind == ShapeKind.ROUND_RECT
    val w = doc.width * if (wide) 0.5f else 0.35f
    val h = if (wide) w * 0.65f else w
    return Layer(
        id = newId(), type = LayerType.SHAPE,
        cx = doc.width / 2f, cy = doc.height / 2f, w = w, h = h,
        shape = kind, color = 0xFF7B5CFF, color2 = 0xFFFF4F9A, corner = 0.16f,
    )
}

private fun elementLayer(doc: Doc, d: ElementDef): Layer {
    val w: Float
    val h: Float
    if (d.aspect >= 1f) { w = doc.width * 0.55f; h = w / d.aspect } else { h = doc.width * 0.45f; w = h * d.aspect }
    val solid = d.cat == "frames" || d.cat == "lines"
    return Layer(
        id = newId(), type = LayerType.SHAPE,
        cx = doc.width / 2f, cy = doc.height / 2f, w = w, h = h,
        element = d.id,
        color = if (solid) 0xFFFFC857 else 0xFF7B5CFF,
        color2 = if (solid) null else 0xFFFF4F9A,
    )
}

private fun iconLayer(doc: Doc, ic: IconStore.Icon): Layer {
    val light = android.graphics.Color.luminance(doc.bg1.toInt()) > 0.6f && doc.bgImage.isEmpty()
    val s = doc.width * 0.22f
    return Layer(
        id = newId(), type = LayerType.SHAPE,
        cx = doc.width / 2f, cy = doc.height / 2f, w = s, h = s,
        element = "ic:" + ic.id,
        color = if (light) 0xFF17143A else 0xFFFFFFFF,
    )
}

private fun photoLayer(doc: Doc, ph: PhotoLibrary.Photo): Layer {
    val w = doc.width * 0.7f
    return Layer(
        id = newId(), type = LayerType.IMAGE,
        cx = doc.width / 2f, cy = doc.height / 2f, w = w, h = w * 16f / 9f,
        imagePath = ph.full, corner = 0.04f,
    )
}

private fun imageLayer(doc: Doc, imp: ImageCache.Imported): Layer {
    val k = min(doc.width * 0.7f / imp.width, doc.height * 0.7f / imp.height)
    return Layer(
        id = newId(), type = LayerType.IMAGE,
        cx = doc.width / 2f, cy = doc.height / 2f,
        w = imp.width * k, h = imp.height * k,
        imagePath = imp.path, corner = 0f,
    )
}

// ---------- الواجهة ----------

@Composable
private fun TopBar(
    title: String, canUndo: Boolean, canRedo: Boolean, playing: Boolean,
    onBack: () -> Unit, onUndo: () -> Unit, onRedo: () -> Unit, onPlay: () -> Unit, onExport: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = TextHi) }
        Text(
            title,
            Modifier.weight(1f).padding(horizontal = 4.dp),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
        )
        IconButton(onClick = onPlay) {
            Icon(if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null, tint = TextHi)
        }
        IconButton(onClick = onUndo, enabled = canUndo) {
            Icon(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.undo), tint = TextHi, modifier = Modifier.alpha(if (canUndo) 1f else 0.35f))
        }
        IconButton(onClick = onRedo, enabled = canRedo) {
            Icon(Icons.AutoMirrored.Rounded.Redo, stringResource(R.string.redo), tint = TextHi, modifier = Modifier.alpha(if (canRedo) 1f else 0.35f))
        }
        Row(
            Modifier
                .padding(horizontal = 6.dp)
                .clip(RoundedCornerShape(50))
                .background(HibrGradient)
                .clickable(onClick = onExport)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Download, null, tint = Color(0xFF17143A), modifier = Modifier.size(18.dp))
            Text(
                stringResource(R.string.export_title),
                Modifier.padding(start = 6.dp),
                color = Color(0xFF17143A),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun MainToolbar(
    onText: () -> Unit, onElements: () -> Unit, onIcons: () -> Unit,
    onPhotos: () -> Unit, onBackground: () -> Unit, onMusic: () -> Unit,
) {
    Surface(color = Ink1, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp, horizontal = 8.dp)) {
            val m = Modifier.width(78.dp)
            ToolButton(Icons.Rounded.TextFields, stringResource(R.string.add_text), m, onText)
            ToolButton(Icons.Rounded.Category, stringResource(R.string.elements), m, onElements)
            ToolButton(Icons.Rounded.EmojiEmotions, stringResource(R.string.icons), m, onIcons)
            ToolButton(Icons.Rounded.Image, stringResource(R.string.photos), m, onPhotos)
            ToolButton(Icons.Rounded.Palette, stringResource(R.string.background), m, onBackground)
            ToolButton(Icons.Rounded.MusicNote, stringResource(R.string.music), m, onMusic)
        }
    }
}

@Composable
private fun ToolButton(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = TextHi, modifier = Modifier.size(26.dp))
        Text(label, color = TextHi, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun SegChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Violet else Ink2)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) { Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge) }
}

@Composable
private fun PropertiesPanel(
    state: EditorState,
    layer: Layer,
    onEditText: () -> Unit,
    onFont: () -> Unit,
    onColor: () -> Unit,
    onGradient: () -> Unit,
    onAnim: () -> Unit,
) {
    val sliderColors = SliderDefaults.colors(thumbColor = Rose, activeTrackColor = Violet, inactiveTrackColor = Ink2)
    Surface(color = Ink1.copy(alpha = 0.98f), shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Column(Modifier.padding(top = 8.dp)) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.opacity), color = TextLo, style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = layer.opacity,
                    onValueChange = { v -> state.updateLive(layer.id) { it.copy(opacity = v) } },
                    onValueChangeFinished = state::finish,
                    valueRange = 0.05f..1f,
                    colors = sliderColors,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                )
                Text("${(layer.opacity * 100).toInt()}%", color = TextLo, style = MaterialTheme.typography.labelMedium)
            }
            val roundable = (layer.type == LayerType.SHAPE && layer.shape == ShapeKind.ROUND_RECT) ||
                layer.type == LayerType.IMAGE
            if (roundable) {
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.corner), color = TextLo, style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = layer.corner,
                        onValueChange = { v -> state.updateLive(layer.id) { it.copy(corner = v) } },
                        onValueChangeFinished = state::finish,
                        valueRange = 0f..0.5f,
                        colors = sliderColors,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                }
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (layer.type == LayerType.TEXT) {
                    PropChip(Icons.Rounded.Edit, stringResource(R.string.edit_text), onClick = onEditText)
                    PropChip(Icons.Rounded.FontDownload, stringResource(R.string.font), onClick = onFont)
                    val alignLabel = when (layer.align) {
                        0 -> R.string.align_start
                        2 -> R.string.align_end
                        else -> R.string.align_center
                    }
                    PropChip(Icons.Rounded.FormatAlignCenter, stringResource(alignLabel)) {
                        state.update(layer.id) { it.copy(align = (it.align + 1) % 3) }
                    }
                }
                if (layer.type != LayerType.IMAGE) {
                    PropChip(null, stringResource(R.string.color), swatch = Color(layer.color), onClick = onColor)
                }
                if (layer.type == LayerType.SHAPE) {
                    PropChip(Icons.Rounded.Gradient, stringResource(R.string.gradient), onClick = onGradient)
                }
                PropChip(Icons.Rounded.Movie, stringResource(R.string.anim), onClick = onAnim)
                PropChip(Icons.Rounded.ContentCopy, stringResource(R.string.duplicate)) { state.duplicateSelected() }
                PropChip(Icons.Rounded.FlipToFront, stringResource(R.string.front)) { state.moveSelected(1) }
                PropChip(Icons.Rounded.FlipToBack, stringResource(R.string.back)) { state.moveSelected(-1) }
                PropChip(Icons.Rounded.Delete, stringResource(R.string.delete), tint = Rose) { state.deleteSelected() }
            }
        }
    }
}

@Composable
private fun PropChip(
    icon: ImageVector?,
    label: String,
    tint: Color = TextHi,
    swatch: Color? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Ink2)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (swatch != null) {
            Box(
                Modifier.size(18.dp).clip(CircleShape).background(swatch)
                    .background(Color.Transparent)
            )
        } else if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Text(label, Modifier.padding(start = 7.dp), color = tint, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun TextEditDialog(initial: String, onDone: (String) -> Unit, onCancel: () -> Unit) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = Ink1,
        title = { Text(stringResource(R.string.edit_text), color = TextHi) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                minLines = 2,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onDone(value) }) { Text(stringResource(R.string.done)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel), color = TextLo) } },
    )
}
