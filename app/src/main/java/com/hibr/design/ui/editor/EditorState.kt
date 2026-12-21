package com.hibr.design.ui.editor

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hibr.design.model.Doc
import com.hibr.design.model.Layer
import com.hibr.design.model.LayerType
import com.hibr.design.model.newId

/** حالة المحرّر: المستند، التحديد، والتراجع/الإعادة. */
@Stable
class EditorState(initial: Doc, private val measure: (Layer) -> Float) {

    private val start: Doc = initial.copy(layers = initial.layers.map { relayout(it) })

    var doc by mutableStateOf(start)
        private set
    var selectedId by mutableStateOf<String?>(null)
        private set
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    private val undoStack = ArrayList<Doc>()
    private val redoStack = ArrayList<Doc>()
    private var gestureBase: Doc? = null

    val isModified: Boolean get() = doc != start

    val selected: Layer?
        get() {
            val id = selectedId ?: return null
            return doc.layers.firstOrNull { it.id == id }
        }

    fun relayout(l: Layer): Layer = if (l.type == LayerType.TEXT) l.copy(h = measure(l)) else l

    private fun flags() {
        canUndo = undoStack.isNotEmpty()
        canRedo = redoStack.isNotEmpty()
    }

    private fun pushUndo(d: Doc) {
        undoStack.add(d)
        if (undoStack.size > 60) undoStack.removeAt(0)
    }

    private fun fixSelection() {
        val id = selectedId
        if (id != null && doc.layers.none { it.id == id }) selectedId = null
    }

    fun select(id: String?) {
        selectedId = id
    }

    // ---- تعديلات فورية داخل إيماءة واحدة (تُسجَّل كخطوة تراجع واحدة) ----
    fun beginGesture() {
        if (gestureBase == null) gestureBase = doc
    }

    fun live(f: (Doc) -> Doc) {
        beginGesture()
        doc = f(doc)
    }

    fun finish() {
        val b = gestureBase
        gestureBase = null
        if (b != null && b != doc) {
            pushUndo(b)
            redoStack.clear()
        }
        flags()
    }

    // ---- تعديل منفصل بخطوة تراجع مستقلة ----
    fun act(f: (Doc) -> Doc) {
        val nd = f(doc)
        if (nd == doc) return
        pushUndo(doc)
        redoStack.clear()
        doc = nd
        flags()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.add(doc)
        doc = undoStack.removeAt(undoStack.lastIndex)
        fixSelection()
        flags()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.add(doc)
        doc = redoStack.removeAt(redoStack.lastIndex)
        fixSelection()
        flags()
    }

    private fun Doc.mapLayer(id: String, f: (Layer) -> Layer): Doc =
        copy(layers = layers.map { if (it.id == id) relayout(f(it)) else it })

    fun updateLive(id: String, f: (Layer) -> Layer) = live { it.mapLayer(id, f) }

    fun update(id: String, f: (Layer) -> Layer) = act { it.mapLayer(id, f) }

    fun addLayer(l: Layer) {
        val laid = relayout(l)
        act { it.copy(layers = it.layers + laid) }
        selectedId = laid.id
    }

    fun deleteSelected() {
        val id = selectedId ?: return
        act { it.copy(layers = it.layers.filterNot { l -> l.id == id }) }
        selectedId = null
    }

    fun duplicateSelected() {
        val l = selected ?: return
        val copy = l.copy(id = newId(), cx = l.cx + 40f, cy = l.cy + 40f)
        addLayer(copy)
    }

    fun moveSelected(delta: Int) {
        val id = selectedId ?: return
        act { d ->
            val i = d.layers.indexOfFirst { it.id == id }
            val j = i + delta
            if (i < 0 || j < 0 || j >= d.layers.size) d
            else {
                val m = d.layers.toMutableList()
                val item = m.removeAt(i)
                m.add(j, item)
                d.copy(layers = m)
            }
        }
    }

    /** أدلة المحاذاة الظاهرة أثناء السحب (منتصف الصفحة). */
    var guideV by mutableStateOf(false)
    var guideH by mutableStateOf(false)

    /** السحب لسلة المحذوفات. */
    var dragging by mutableStateOf(false)
    var overTrash by mutableStateOf(false)

    fun transformSelected(dx: Float, dy: Float, zoom: Float, rotDeg: Float, snap: Float = 0f) {
        val id = selectedId ?: return
        val d = doc
        var gv = false
        var gh = false
        updateLive(id) {
            var l = it.copy(cx = it.cx + dx, cy = it.cy + dy, rotation = it.rotation + rotDeg)
            if (zoom != 1f) l = scaleLayer(l, zoom)
            if (snap > 0f && zoom == 1f && rotDeg == 0f) {
                if (kotlin.math.abs(l.cx - d.width / 2f) < snap) { l = l.copy(cx = d.width / 2f); gv = true }
                if (kotlin.math.abs(l.cy - d.height / 2f) < snap) { l = l.copy(cy = d.height / 2f); gh = true }
            }
            l
        }
        guideV = gv
        guideH = gh
    }

    /** حذف العنصر المسحوب إلى السلة كخطوة تراجع واحدة تعيده لمكانه الأصلي. */
    fun deleteSelectedAfterGesture() {
        val id = selectedId ?: return
        val base = gestureBase
        gestureBase = null
        if (base != null) {
            pushUndo(base)
            redoStack.clear()
        }
        doc = doc.copy(layers = doc.layers.filterNot { it.id == id })
        selectedId = null
        flags()
    }

    fun clearGuides() {
        guideV = false
        guideH = false
    }

    fun toggleHidden(id: String) = act { d -> d.copy(layers = d.layers.map { if (it.id == id) it.copy(hidden = !it.hidden) else it }) }

    fun toggleLocked(id: String) = act { d -> d.copy(layers = d.layers.map { if (it.id == id) it.copy(locked = !it.locked) else it }) }

    fun deleteLayer(id: String) {
        act { d -> d.copy(layers = d.layers.filterNot { it.id == id }) }
        if (selectedId == id) selectedId = null
    }

    /** ينقل طبقة إلى موضع جديد في الترتيب (0 = أسفل الكل). */
    fun moveLayerTo(id: String, newIndex: Int) {
        act { d ->
            val i = d.layers.indexOfFirst { it.id == id }
            val j = newIndex.coerceIn(0, d.layers.size - 1)
            if (i < 0 || i == j) d
            else {
                val m = d.layers.toMutableList()
                val item = m.removeAt(i)
                m.add(j, item)
                d.copy(layers = m)
            }
        }
    }

    fun flipSelected() {
        val id = selectedId ?: return
        update(id) { it.copy(flipX = !it.flipX) }
    }

    /** محاذاة العنصر المحدد إلى الصفحة. h: -1 بداية، 0 وسط، 1 نهاية. v: نفس الشيء. */
    fun alignSelected(h: Int?, v: Int?) {
        val id = selectedId ?: return
        val d = doc
        update(id) { l ->
            var x = l.cx
            var y = l.cy
            // نستخدم الصندوق غير المدوّر للتقريب
            if (h != null) x = when (h) { -1 -> l.w / 2f; 1 -> d.width - l.w / 2f; else -> d.width / 2f }
            if (v != null) y = when (v) { -1 -> l.h / 2f; 1 -> d.height - l.h / 2f; else -> d.height / 2f }
            l.copy(cx = x, cy = y)
        }
    }

    fun rename(name: String) = act { it.copy(name = name.ifBlank { it.name }) }

    fun resizeFrom(base: Layer, factor: Float) {
        updateLive(base.id) { cur -> scaleLayer(base, factor).copy(cx = cur.cx, cy = cur.cy, rotation = cur.rotation) }
    }

    fun rotateTo(id: String, deg: Float) = updateLive(id) { it.copy(rotation = deg) }

    private fun scaleLayer(l: Layer, f: Float): Layer =
        if (l.type == LayerType.TEXT) {
            l.copy(fontSize = (l.fontSize * f).coerceIn(8f, 1200f), w = (l.w * f).coerceIn(40f, 6000f))
        } else {
            l.copy(w = (l.w * f).coerceIn(24f, 6000f), h = (l.h * f).coerceIn(24f, 6000f))
        }
}
