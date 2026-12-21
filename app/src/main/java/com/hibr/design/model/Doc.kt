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
    // ---- إدارة الطبقات ----
    val hidden: Boolean = false,
    val locked: Boolean = false,
    val flipX: Boolean = false,
    // ---- أدوات النص ----
    /** تباعد الحروف بوحدة em (للنص اللاتيني فقط حتى لا ينقطع اتصال الحروف العربية). */
    val letterSpacing: Float = 0f,
    val lineHeight: Float = 1.15f,
    /** 0 = بدون ظل. بخلاف ذلك نصف قطر التمويه بوحدات المستند. */
    val shadowBlur: Float = 0f,
    val shadowColor: Long = 0x99000000,
    /** سماكة الحدّ الخارجي للنص أو الشكل. 0 = بدون. */
    val strokeW: Float = 0f,
    val strokeColor: Long = 0xFF000000,
    /** خلفية خلف النص (0 = بدون) */
    val textBg: Long = 0x00000000,
    // ---- تعديلات الصور ----
    val bright: Float = 0f,
    val contrast: Float = 1f,
    val sat: Float = 1f,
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

    class Preset(val id: String, val ar: String, val en: String, val w: Int, val h: Int)

    /** مقاسات جاهزة شائعة للمصممين. */
    val presets = listOf(
        Preset("story", "ستوري / ريلز / تيك توك", "Story / Reels / TikTok", 1080, 1920),
        Preset("post", "منشور مربع", "Square post", 1080, 1080),
        Preset("portrait", "منشور إنستغرام عمودي", "Instagram portrait", 1080, 1350),
        Preset("landscape", "عرض أفقي 16:9", "Landscape 16:9", 1920, 1080),
        Preset("yt_thumb", "صورة يوتيوب المصغّرة", "YouTube thumbnail", 1280, 720),
        Preset("yt_banner", "غلاف قناة يوتيوب", "YouTube banner", 2560, 1440),
        Preset("fb_cover", "غلاف فيسبوك", "Facebook cover", 1640, 624),
        Preset("x_header", "غلاف X / تويتر", "X / Twitter header", 1500, 500),
        Preset("linkedin", "غلاف لينكدإن", "LinkedIn banner", 1584, 396),
        Preset("pin", "بنترست", "Pinterest pin", 1000, 1500),
        Preset("a4", "A4 عمودي", "A4 portrait", 1240, 1754),
        Preset("a4_land", "A4 أفقي (شهادة)", "A4 landscape (certificate)", 1754, 1240),
        Preset("a5", "A5 (فلاير)", "A5 (flyer)", 874, 1240),
        Preset("poster", "بوستر A3", "A3 poster", 1754, 2480),
        Preset("card", "بطاقة أعمال", "Business card", 1050, 600),
        Preset("invite", "بطاقة دعوة", "Invitation card", 1050, 1500),
        Preset("slide", "عرض تقديمي", "Presentation slide", 1920, 1080),
        Preset("logo", "شعار", "Logo", 1000, 1000),
    )
}

fun blankDoc(name: String, size: Pair<Int, Int>): Doc =
    Doc(id = newId(), name = name, width = size.first, height = size.second, bg1 = 0xFFFFFFFF)
