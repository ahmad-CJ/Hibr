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

    fun transformSelected(dx: Float, dy: Float, zoom: Float, rotDeg: Float) {
        val id = selectedId ?: return
        updateLive(id) {
            var l = it.copy(cx = it.cx + dx, cy = it.cy + dy, rotation = it.rotation + rotDeg)
            if (zoom != 1f) l = scaleLayer(l, zoom)
            l
        }
    }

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
