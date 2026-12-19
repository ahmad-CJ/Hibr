package com.hibr.design.engine

import android.content.Context
import android.graphics.Path
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.graphics.PathParser
import org.json.JSONArray

/** أكثر من 4000 أيقونة مفتوحة الترخيص (Bootstrap Icons MIT + Material Icons Apache-2.0). */
object IconStore {
    class Icon(val id: String, val name: String, val view: Float, val evenOdd: Boolean, val d: String)

    /** يتغيّر عند اكتمال التحميل لتُعاد رسم الواجهة. */
    var version by mutableIntStateOf(0)
        private set

    @Volatile private var icons: List<Icon> = emptyList()
    @Volatile private var byId: Map<String, Icon> = emptyMap()
    @Volatile private var started = false
    private val paths = HashMap<String, Path>()

    val ready: Boolean get() = icons.isNotEmpty()
    fun all(): List<Icon> = icons

    /** يُستدعى من خيط خلفي عند بدء التطبيق. */
    fun load(ctx: Context) {
        if (started) return
        started = true
        try {
            val text = ctx.assets.open("icons/icons.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(text)
            val list = ArrayList<Icon>(arr.length())
            for (i in 0 until arr.length()) {
                val a = arr.getJSONArray(i)
                val id = a.getString(0)
                list += Icon(id, id.substringAfter(':'), a.getInt(1).toFloat(), a.getInt(2) == 1, a.getString(3))
            }
            byId = list.associateBy { it.id }
            icons = list
        } catch (e: Throwable) {
            started = false
        }
        version++
    }

    fun get(id: String): Icon? = byId[id]

    fun pathFor(icon: Icon): Path? = synchronized(paths) {
        paths[icon.id] ?: try {
            PathParser.createPathFromPathData(icon.d).also { paths[icon.id] = it }
        } catch (e: Throwable) {
            null
        }
    }
}
