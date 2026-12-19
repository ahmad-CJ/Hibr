package com.hibr.design.data

import android.content.Context
import org.json.JSONArray

/** مكتبة الصور الكبيرة المدمجة (خلفيات أصلية: تدرجات، زخارف، أمواج، بوكيه). */
object PhotoLibrary {
    class Photo(val id: String, val ar: String, val en: String, val cat: String) {
        val full: String get() = "asset:images/$id.jpg"
        val thumb: String get() = "asset:images/${id}_t.jpg"
    }

    class Cat(val id: String, val ar: String, val en: String)

    val categories = listOf(
        Cat("gradient", "تدرّجات", "Gradients"),
        Cat("pattern", "زخارف", "Patterns"),
        Cat("waves", "أمواج", "Waves"),
        Cat("bokeh", "بوكيه", "Bokeh"),
    )

    @Volatile private var cached: List<Photo>? = null

    fun all(ctx: Context): List<Photo> {
        cached?.let { return it }
        val list = try {
            val arr = JSONArray(ctx.assets.open("images/images.json").bufferedReader().use { it.readText() })
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                Photo(o.getString("id"), o.getString("ar"), o.getString("en"), o.getString("cat"))
            }
        } catch (e: Throwable) {
            emptyList()
        }
        cached = list
        return list
    }
}
