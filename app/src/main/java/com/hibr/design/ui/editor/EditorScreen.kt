package com.hibr.design.ui.editor

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaPlayer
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AlignHorizontalCenter
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FlipToBack
import androidx.compose.material.icons.rounded.FlipToFront
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Flip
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import com.hibr.design.data.AdManager
import com.hibr.design.data.Entitlements
import com.hibr.design.data.ImageCache
import com.hibr.design.data.PhotoLibrary
import com.hibr.design.data.Services
import com.hibr.design.engine.ElementDef
import com.hibr.design.engine.Exporter
import com.hibr.design.engine.IconStore
import com.hibr.design.engine.ImageTools
import com.hibr.design.engine.MediaSaver
import com.hibr.design.engine.Renderer
import com.hibr.design.engine.VideoExporter
import com.hibr.design.engine.VideoOptions
import com.hibr.design.model.Doc
import com.hibr.design.model.Layer
import com.hibr.design.model.LayerType
import com.hibr.design.model.ShapeKind
import com.hibr.design.model.newId
import com.hibr.design.ui.findActivity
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
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.math.min

private enum class Sheet {
    ELEMENTS, ICONS, PHOTOS, MUSIC, FONTS, COLOR, BG, EXPORT, ANIM, LAYERS, STYLE, ADJUST, REMOVE_BG, ALIGN,
}

private class SavedInfo(val uri: Uri, val mime: String, val note: String)
private class FallbackInfo(val file: File, val mime: String, val error: String)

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
    var renaming by remember { mutableStateOf(false) }
    var previewing by remember { mutableStateOf(false) }
    var previewT by remember { mutableFloatStateOf(0f) }
    var previewLoop by remember { mutableIntStateOf(0) }
    var exporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var saved by remember { mutableStateOf<SavedInfo?>(null) }
    var fallback by remember { mutableStateOf<FallbackInfo?>(null) }
    var colorTarget by remember { mutableStateOf(ColorTarget.FILL) }
    var eyeTarget by remember { mutableStateOf<ColorTarget?>(null) }
    var bgBusy by remember { mutableStateOf(false) }
    val cancelFlag = remember { AtomicBoolean(false) }

    // ---------- معاينة الحركة + الموسيقى ----------
    LaunchedEffect(previewing) {
        if (previewing) {
            state.select(null)
            var base = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                var t = (now - base) / 1_000_000_000f
                if (t > state.doc.durationSec) {
                    base = now
                    t = 0f
                    previewLoop++
                }
                previewT = t
            }
        }
    }
    DisposableEffect(previewing, previewLoop, state.doc.musicId) {
        var mp: MediaPlayer? = null
        if (previewing && state.doc.musicId.isNotEmpty()) {
            mp = Services.music.createPlayer(state.doc.musicId)
            val vol = state.doc.musicVolume
            mp?.setVolume(vol, vol)
            mp?.start()
        }
        onDispose {
            try { mp?.stop() } catch (_: Exception) {}
            mp?.release()
        }
    }

    // ---------- حفظ تلقائي ----------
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
    LaunchedEffect(initial.id) {
        fonts.ensure(initial.layers.filter { it.type == LayerType.TEXT }.map { it.fontId })
    }

    fun toast(res: Int) = Toast.makeText(context, res, Toast.LENGTH_SHORT).show()

    // ---------- منتقيات الملفات ----------
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val imp = withContext(Dispatchers.IO) { images.import(uri) }
                if (imp != null) state.addLayer(imageLayer(state.doc, imp))
            }
        }
    }
    val pickBg = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val imp = withContext(Dispatchers.IO) { images.import(uri) }
                if (imp != null) state.act { it.copy(bgImage = imp.path) } else toast(R.string.save_failed)
            }
        }
    }
    val pickFont = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { fonts.importFont(uri) }
                toast(if (ok) R.string.font_imported else R.string.font_invalid)
            }
        }
    }
    val pickMusic = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { Services.music.importTrack(uri) }
                toast(if (ok) R.string.music_added else R.string.music_invalid)
            }
        }
    }

    // ---------- الألوان ----------
    fun colorOf(t: ColorTarget): Long {
        val l = state.selected
        val d = state.doc
        return when (t) {
            ColorTarget.FILL -> l?.color ?: 0xFFFFFFFF
            ColorTarget.FILL2 -> l?.color2 ?: 0xFFFF4F9A
            ColorTarget.STROKE -> l?.strokeColor ?: 0xFF000000
            ColorTarget.SHADOW -> (l?.shadowColor ?: 0x99000000) or 0xFF000000L
            ColorTarget.TEXT_BG -> if (l != null && (l.textBg ushr 24) > 0L) l.textBg else 0xFFFFC857
            ColorTarget.BG1 -> d.bg1
            ColorTarget.BG2 -> d.bg2 ?: 0xFF7B5CFF
        }
    }

    fun applyColor(t: ColorTarget, c: Long) {
        val id = state.selectedId
        when (t) {
            ColorTarget.FILL -> if (id != null) state.updateLive(id) { it.copy(color = c) }
            ColorTarget.FILL2 -> if (id != null) state.updateLive(id) { it.copy(color2 = c) }
            ColorTarget.STROKE -> if (id != null) state.updateLive(id) { it.copy(strokeColor = c) }
            ColorTarget.SHADOW -> if (id != null) state.updateLive(id) { it.copy(shadowColor = (c and 0xFFFFFFL) or 0xAA000000L) }
            ColorTarget.TEXT_BG -> if (id != null) state.updateLive(id) { it.copy(textBg = c) }
            ColorTarget.BG1 -> state.live { it.copy(bg1 = c) }
            ColorTarget.BG2 -> state.live { it.copy(bg2 = c) }
        }
    }

    fun docColors(): List<Long> {
        val d = state.doc
        val set = LinkedHashSet<Long>()
        set += d.bg1
        d.bg2?.let { set += it }
        for (l in d.layers) {
            if (l.type != LayerType.IMAGE) set += l.color
            l.color2?.let { set += it }
            if (l.strokeW > 0f) set += l.strokeColor
            if ((l.textBg ushr 24) > 0L) set += l.textBg
        }
        return set.map { (it and 0xFFFFFFL) or 0xFF000000L }.distinct().take(16)
    }

    fun sampleColor(x: Float, y: Float): Long {
        val bmp = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.translate(-x, -y)
        renderer.draw(c, state.doc)
        val px = bmp.getPixel(0, 0)
        bmp.recycle()
        return (px.toLong() and 0xFFFFFFL) or 0xFF000000L
    }

    fun openColor(t: ColorTarget) {
        colorTarget = t
        sheet = Sheet.COLOR
    }

    // ---------- التصدير ----------
    fun finalize(file: File, mime: String, note: String) {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                when (mime) {
                    "video/mp4" -> MediaSaver.saveVideo(context, file)
                    "image/png" -> MediaSaver.savePng(context, file)
                    else -> MediaSaver.savePdf(context, file)
                }
            }
            val uri = res.uri
            if (uri != null) {
                file.delete()
                saved = SavedInfo(uri, mime, note)
            } else {
                fallback = FallbackInfo(file, mime, res.error ?: "")
            }
        }
    }

    fun runSimple(kind: String) {
        sheet = null
        scope.launch {
            if (!fonts.ensure(state.doc.layers.filter { it.type == LayerType.TEXT }.map { it.fontId })) toast(R.string.font_download_failed)
            val d = state.doc
            val file = withContext(Dispatchers.Default) { if (kind == "pdf") Exporter.pdfFile(context, d) else Exporter.pngFile(context, d) }
            if (file == null) toast(R.string.export_failed)
            else finalize(file, if (kind == "pdf") "application/pdf" else "image/png", "")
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
            val res = r.getOrNull()
            if (res != null) {
                val note = if (res.width != res.requestedW || res.height != res.requestedH)
                    context.getString(R.string.export_reduced, res.width, res.height)
                else "${res.width}×${res.height}"
                finalize(res.file, "video/mp4", note)
            } else if (r.exceptionOrNull() !is VideoExporter.Cancelled) {
                toast(R.string.export_failed)
            }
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
                if (act == null || !AdManager.isOnline(context)) toast(R.string.need_internet_ad)
                else AdManager.showRewarded(act, onEarned = { runVideo(opt) }, onFail = { toast(R.string.ad_unavailable) })
            }
        }
    }

    // ---------- إزالة الخلفية ----------
    fun removeBg(layer: Layer, auto: Boolean, tol: Int) {
        val act = context.findActivity()
        val proceed = {
            bgBusy = true
            scope.launch {
                val src = withContext(Dispatchers.IO) { images.getBlocking(layer.imagePath) }
                val out: Bitmap? = when {
                    src == null -> null
                    auto -> suspendCancellableCoroutine { cont -> ImageTools.removeBackgroundAuto(src) { cont.resume(it) } }
                    else -> withContext(Dispatchers.Default) { ImageTools.removeBackgroundByColor(src, tol) }
                }
                val imp = if (out != null) withContext(Dispatchers.IO) { images.saveBitmap(out) } else null
                bgBusy = false
                if (imp != null) {
                    state.update(layer.id) { it.copy(imagePath = imp.path) }
                    sheet = null
                } else {
                    toast(if (auto) R.string.remove_bg_failed_auto else R.string.remove_bg_failed)
                }
            }
            Unit
        }
        when {
            Entitlements.hasFullAccess -> proceed()
            act == null || !AdManager.isOnline(context) -> toast(R.string.need_internet_ad)
            else -> AdManager.showRewarded(act, onEarned = { proceed() }, onFail = { toast(R.string.ad_unavailable) })
        }
    }

    // ================================================================= الواجهة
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
            onRename = { renaming = true },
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
                pickMode = eyeTarget != null,
                onPickPoint = { x, y ->
                    val t = eyeTarget
                    if (t != null) {
                        val c = sampleColor(x, y)
                        applyColor(t, c)
                        state.finish()
                        RecentColors.add(context, c)
                        eyeTarget = null
                        colorTarget = t
                        sheet = Sheet.COLOR
                    }
                },
            )
            if (state.doc.layers.isEmpty() && eyeTarget == null) {
                Text(
                    stringResource(R.string.tap_to_start),
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
                    color = TextLo, style = MaterialTheme.typography.labelMedium,
                )
            }
            if (state.dragging) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .size(width = TRASH_W_DP.dp, height = (TRASH_H_DP - 16f).dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(if (state.overTrash) Rose else Ink2.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Delete, null, tint = Color.White, modifier = Modifier.size(if (state.overTrash) 34.dp else 28.dp)) }
            }
            if (eyeTarget != null) {
                Row(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Ink1.copy(alpha = 0.95f))
                        .padding(start = 16.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.eyedropper_hint), color = TextHi, style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = {
                        val t = eyeTarget
                        eyeTarget = null
                        if (t != null) { colorTarget = t; sheet = Sheet.COLOR }
                    }) { Text(stringResource(R.string.cancel), color = Rose) }
                }
            }
            if (bgBusy) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinearProgressIndicator(Modifier.width(180.dp), color = Rose, trackColor = Ink2)
                        Text(stringResource(R.string.processing), color = Color.White)
                    }
                }
            }
        }
        val sel = state.selected
        if (sel != null && eyeTarget == null) {
            PropertiesPanel(
                state = state,
                layer = sel,
                onEditText = { editingText = true },
                onFont = { sheet = Sheet.FONTS },
                onColor = { openColor(ColorTarget.FILL) },
                onGradient = { openColor(ColorTarget.FILL2) },
                onStyle = { sheet = Sheet.STYLE },
                onAdjust = { sheet = Sheet.ADJUST },
                onRemoveBg = { sheet = Sheet.REMOVE_BG },
                onAnim = { sheet = Sheet.ANIM },
                onLayers = { sheet = Sheet.LAYERS },
                onAlign = { sheet = Sheet.ALIGN },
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
            onLayers = { sheet = Sheet.LAYERS },
            onMusic = { sheet = Sheet.MUSIC },
        )
    }

    // ================================================================= الحوارات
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
    if (renaming) {
        TextEditDialog(
            initial = state.doc.name,
            title = stringResource(R.string.rename),
            singleLine = true,
            onDone = { t ->
                state.rename(t)
                renaming = false
            },
            onCancel = { renaming = false },
        )
    }
    if (exporting) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = Ink1,
            title = { Text(stringResource(R.string.exporting), color = TextHi) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LinearProgressIndicator(progress = { exportProgress }, modifier = Modifier.fillMaxWidth(), color = Rose, trackColor = Ink2)
                    Text("${(exportProgress * 100).toInt()}%", color = TextLo)
                }
            },
            confirmButton = { TextButton(onClick = { cancelFlag.set(true) }) { Text(stringResource(R.string.cancel), color = Rose) } },
        )
    }
    val savedNow = saved
    if (savedNow != null) {
        AlertDialog(
            onDismissRequest = { saved = null },
            containerColor = Ink1,
            title = { Text(stringResource(R.string.export_done), color = TextHi) },
            text = {
                Column {
                    Text(stringResource(R.string.export_done_hint), color = TextLo)
                    if (savedNow.note.isNotEmpty()) Text(savedNow.note, color = TextHi, modifier = Modifier.padding(top = 8.dp))
                }
            },
            confirmButton = {
                if (savedNow.uri.scheme == "content") {
                    TextButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = savedNow.mime
                            putExtra(Intent.EXTRA_STREAM, savedNow.uri)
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
    val fb = fallback
    if (fb != null) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = Ink1,
            title = { Text(stringResource(R.string.save_failed), color = TextHi) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.save_failed_hint), color = TextLo)
                    if (fb.error.isNotEmpty()) Text(fb.error, color = Rose, style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { MediaSaver.shareTempFile(context, fb.file, fb.mime) }) { Text(stringResource(R.string.share_file)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    fb.file.delete()
                    fallback = null
                }) { Text(stringResource(R.string.close), color = TextLo) }
            },
        )
    }

    // ================================================================= النوافذ السفلية
    when (sheet) {
        null -> Unit
        Sheet.ELEMENTS -> HibrSheet(onDismiss = { sheet = null }) {
            ElementsSheetContent(
                onShape = { kind -> state.addLayer(shapeLayer(state.doc, kind)); sheet = null },
                onElement = { d -> state.addLayer(elementLayer(state.doc, d)); sheet = null },
            )
        }
        Sheet.ICONS -> HibrSheet(onDismiss = { sheet = null }) {
            IconsSheetContent(onPick = { ic -> state.addLayer(iconLayer(state.doc, ic)); sheet = null })
        }
        Sheet.PHOTOS -> HibrSheet(onDismiss = { sheet = null }) {
            PhotosSheetContent(
                onGallery = {
                    sheet = null
                    pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onPick = { ph -> state.addLayer(photoLayer(state.doc, ph)); sheet = null },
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
        Sheet.FONTS -> HibrSheet(onDismiss = { sheet = null }, fullHeight = true) {
            val id = state.selected?.id
            FontsSheetContent(
                current = state.selected?.fontId ?: "",
                onPick = { f -> if (id != null) state.update(id) { it.copy(fontId = f) } },
                onImport = { pickFont.launch(arrayOf("*/*")) },
            )
        }
        Sheet.COLOR -> HibrSheet(onDismiss = { sheet = null }, fullHeight = true) {
            val t = colorTarget
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.color), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    if (t == ColorTarget.FILL2 && state.selected?.color2 != null) {
                        TextButton(onClick = {
                            val id = state.selectedId
                            if (id != null) state.update(id) { it.copy(color2 = null) }
                            sheet = null
                        }) { Text(stringResource(R.string.remove_gradient), color = Rose) }
                    }
                    if (t == ColorTarget.BG2 && state.doc.bg2 != null) {
                        TextButton(onClick = { state.act { it.copy(bg2 = null) }; sheet = null }) {
                            Text(stringResource(R.string.remove_gradient), color = Rose)
                        }
                    }
                }
                key(t) {
                    ColorPickerPanel(
                        color = colorOf(t),
                        onColor = { c -> applyColor(t, c) },
                        onFinish = state::finish,
                        docColors = docColors(),
                        onEyedropper = {
                            eyeTarget = t
                            sheet = null
                        },
                    )
                }
            }
        }
        Sheet.BG -> HibrSheet(onDismiss = { sheet = null }, fullHeight = true) {
            val d = state.doc
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.background), Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleLarge)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SheetAction(Icons.Rounded.Palette, stringResource(R.string.color_1)) { openColor(ColorTarget.BG1) }
                    SheetAction(Icons.Rounded.Gradient, stringResource(R.string.color_2)) { openColor(ColorTarget.BG2) }
                    SheetAction(Icons.Rounded.Image, stringResource(R.string.from_gallery)) {
                        pickBg.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
                BackgroundImagesRow(current = d.bgImage, onPick = { path -> state.act { it.copy(bgImage = path) } })
            }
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
        Sheet.LAYERS -> HibrSheet(onDismiss = { sheet = null }) { LayersSheetContent(state) }
        Sheet.STYLE -> HibrSheet(onDismiss = { sheet = null }, fullHeight = true) {
            val l = state.selected
            if (l != null) StyleSheetContent(state, l, onColor = { openColor(it) })
        }
        Sheet.ADJUST -> HibrSheet(onDismiss = { sheet = null }) {
            val l = state.selected
            if (l != null) ImageAdjustContent(state, l, onRemoveBg = { sheet = Sheet.REMOVE_BG }, onFlip = { state.flipSelected() })
        }
        Sheet.REMOVE_BG -> HibrSheet(onDismiss = { if (!bgBusy) sheet = null }) {
            val l = state.selected
            if (l != null) {
                RemoveBgContent(
                    busy = bgBusy,
                    isPremium = Entitlements.hasFullAccess,
                    onAuto = { removeBg(l, true, 0) },
                    onColor = { tol -> removeBg(l, false, tol) },
                )
            }
        }
        Sheet.ALIGN -> HibrSheet(onDismiss = { sheet = null }) {
            AlignContent(onAlign = { h, v -> state.alignSelected(h, v) })
        }
    }
}

// ================================================================= إنشاء العناصر

private fun textLayer(doc: Doc, text: String): Layer {
    val light = android.graphics.Color.luminance(doc.bg1.toInt()) > 0.6f && doc.bgImage.isEmpty()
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
    val solid = d.cat == "frames" || d.cat == "lines" || d.cat == "ornaments"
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

// ================================================================= مكوّنات الواجهة

@Composable
private fun TopBar(
    title: String, canUndo: Boolean, canRedo: Boolean, playing: Boolean,
    onBack: () -> Unit, onRename: () -> Unit, onUndo: () -> Unit, onRedo: () -> Unit, onPlay: () -> Unit, onExport: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = TextHi) }
        Text(
            title,
            Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable(onClick = onRename).padding(horizontal = 6.dp, vertical = 6.dp),
            maxLines = 1, overflow = TextOverflow.Ellipsis, color = TextHi,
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
    onText: () -> Unit, onElements: () -> Unit, onIcons: () -> Unit, onPhotos: () -> Unit,
    onBackground: () -> Unit, onLayers: () -> Unit, onMusic: () -> Unit,
) {
    Surface(color = Ink1, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp, horizontal = 8.dp)) {
            val m = Modifier.width(76.dp)
            ToolButton(Icons.Rounded.TextFields, stringResource(R.string.add_text), m, onText)
            ToolButton(Icons.Rounded.Category, stringResource(R.string.elements), m, onElements)
            ToolButton(Icons.Rounded.EmojiEmotions, stringResource(R.string.icons), m, onIcons)
            ToolButton(Icons.Rounded.Image, stringResource(R.string.photos), m, onPhotos)
            ToolButton(Icons.Rounded.Palette, stringResource(R.string.background), m, onBackground)
            ToolButton(Icons.Rounded.Layers, stringResource(R.string.layers), m, onLayers)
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
        Text(label, color = TextHi, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun SheetAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(16.dp)).background(Ink2).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = TextHi, modifier = Modifier.size(20.dp))
        Text(label, Modifier.padding(start = 8.dp), color = TextHi, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun PropertiesPanel(
    state: EditorState,
    layer: Layer,
    onEditText: () -> Unit,
    onFont: () -> Unit,
    onColor: () -> Unit,
    onGradient: () -> Unit,
    onStyle: () -> Unit,
    onAdjust: () -> Unit,
    onRemoveBg: () -> Unit,
    onAnim: () -> Unit,
    onLayers: () -> Unit,
    onAlign: () -> Unit,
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
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (layer.type) {
                    LayerType.TEXT -> {
                        PropChip(Icons.Rounded.Edit, stringResource(R.string.edit_text), onClick = onEditText)
                        PropChip(Icons.Rounded.FontDownload, stringResource(R.string.font), onClick = onFont)
                        PropChip(null, stringResource(R.string.color), swatch = Color(layer.color), onClick = onColor)
                        PropChip(Icons.Rounded.Tune, stringResource(R.string.style), onClick = onStyle)
                    }
                    LayerType.SHAPE -> {
                        PropChip(null, stringResource(R.string.color), swatch = Color(layer.color), onClick = onColor)
                        PropChip(Icons.Rounded.Gradient, stringResource(R.string.gradient), onClick = onGradient)
                        PropChip(Icons.Rounded.Tune, stringResource(R.string.style), onClick = onStyle)
                    }
                    LayerType.IMAGE -> {
                        PropChip(Icons.Rounded.Tune, stringResource(R.string.adjust), onClick = onAdjust)
                        if (!layer.imagePath.startsWith("asset:")) {
                            PropChip(Icons.Rounded.AutoFixHigh, stringResource(R.string.remove_bg), onClick = onRemoveBg)
                        }
                        PropChip(Icons.Rounded.Flip, stringResource(R.string.flip)) { state.flipSelected() }
                        PropChip(Icons.Rounded.Palette, stringResource(R.string.style), onClick = onStyle)
                    }
                }
                PropChip(Icons.Rounded.Movie, stringResource(R.string.anim), onClick = onAnim)
                PropChip(Icons.Rounded.AlignHorizontalCenter, stringResource(R.string.align_page), onClick = onAlign)
                PropChip(Icons.Rounded.Layers, stringResource(R.string.layers), onClick = onLayers)
                if (layer.type == LayerType.SHAPE) PropChip(Icons.Rounded.Flip, stringResource(R.string.flip)) { state.flipSelected() }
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
            Box(Modifier.size(18.dp).clip(androidx.compose.foundation.shape.CircleShape).background(swatch))
        } else if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Text(label, Modifier.padding(start = 7.dp), color = tint, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
private fun TextEditDialog(
    initial: String,
    title: String = stringResource(R.string.edit_text),
    singleLine: Boolean = false,
    onDone: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = Ink1,
        title = { Text(title, color = TextHi) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = singleLine,
                minLines = if (singleLine) 1 else 3,
                maxLines = if (singleLine) 1 else 8,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onDone(value) }) { Text(stringResource(R.string.done)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel), color = TextLo) } },
    )
}
