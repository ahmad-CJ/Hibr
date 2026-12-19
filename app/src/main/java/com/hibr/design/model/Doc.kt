package com.hibr.design.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class LayerType { TEXT, SHAPE, IMAGE }

@Serializable
enum class ShapeKind { RECT, ROUND_RECT, ELLIPSE, TRIANGLE, DIAMOND, STAR, HEART, HEXAGON }

/** عنصر واحد في التصميم. الإحداثيات بوحدات التصميم (بكسل المستند) ومركز العنصر هو نقطة الارتكاز. */
@Serializable
data class Layer(
    val id: String,
    val type: LayerType,
    val cx: Float,
    val cy: Float,
    val w: Float,
    val h: Float,
    val rotation: Float = 0f,
    val opacity: Float = 1f,
    val color: Long = 0xFFFFFFFF,
    val color2: Long? = null,
    val text: String = "",
    val fontId: String = "asset:Tajawal-Bold.ttf",
    val fontSize: Float = 80f,
    /** 0 = بداية، 1 = وسط، 2 = نهاية */
    val align: Int = 1,
    val shape: ShapeKind = ShapeKind.RECT,
    /** عنصر من المكتبة: معرّف من Elements أو "ic:<icon>" للأيقونات. فارغ = شكل أساسي. */
    val element: String = "",
    /** نسبة انحناء الزوايا من 0 إلى 0.5 */
    val corner: Float = 0.12f,
    val imagePath: String = "",
    /** حركة الدخول: none, fade, slideUp, slideDown, slideLeft, slideRight, zoom, pop, rotate */
    val animIn: String = "none",
    /** حركة مستمرة: none, float, pulse, spin, swing, blink */
    val animLoop: String = "none",
    val animDelay: Float = 0f,
    val animDur: Float = 0.8f,
)

@Serializable
data class Doc(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val bg1: Long = 0xFFFFFFFF,
    val bg2: Long? = null,
    val layers: List<Layer> = emptyList(),
    /** صورة خلفية من المكتبة ("asset:images/..") أو مسار ملف. */
    val bgImage: String = "",
    /** موسيقى: "asset:music/x.ogg" أو "user:<file>" أو فارغ. */
    val musicId: String = "",
    val musicVolume: Float = 0.8f,
    /** مدة الفيديو بالثواني عند التصدير. */
    val durationSec: Float = 8f,
    val updatedAt: Long = 0L,
)

fun newId(): String = UUID.randomUUID().toString().take(10)

object DocSizes {
    val STORY = 1080 to 1920
    val POST = 1080 to 1080
    val LANDSCAPE = 1920 to 1080
    val A4 = 1240 to 1754
}

fun blankDoc(name: String, size: Pair<Int, Int>): Doc =
    Doc(id = newId(), name = name, width = size.first, height = size.second, bg1 = 0xFFFFFFFF)
