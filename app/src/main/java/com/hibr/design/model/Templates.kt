package com.hibr.design.model

/** قوالب البداية (المرحلة 1). تُوسَّع في المرحلة 2 بمئات القوالب والعناصر. */
class TemplateCat(val id: String, val ar: String, val en: String)

class TemplateDef(val nameAr: String, val nameEn: String, val cat: String, val build: () -> Doc)

object Templates {
    private const val TAJ_BLACK = "asset:Tajawal-Black.ttf"
    private const val TAJ_XB = "asset:Tajawal-ExtraBold.ttf"
    private const val TAJ_MED = "asset:Tajawal-Medium.ttf"
    private const val RUQAA = "asset:ArefRuqaa-Bold.ttf"
    private const val LALEZAR = "asset:Lalezar-Regular.ttf"
    private const val AMIRI = "asset:Amiri-Bold.ttf"
    private const val ALMARAI = "asset:Almarai-ExtraBold.ttf"
    private const val POPPINS = "asset:Poppins-Bold.ttf"

    private fun t(
        text: String, cx: Float, cy: Float, w: Float, size: Float, color: Long,
        font: String = TAJ_XB, align: Int = 1, rot: Float = 0f, op: Float = 1f,
    ) = Layer(
        id = newId(), type = LayerType.TEXT, cx = cx, cy = cy, w = w, h = size * 1.4f,
        text = text, fontId = font, fontSize = size, color = color, align = align, rotation = rot, opacity = op,
    )

    private fun s(
        kind: ShapeKind, cx: Float, cy: Float, w: Float, h: Float, color: Long,
        color2: Long? = null, rot: Float = 0f, op: Float = 1f, corner: Float = 0.12f,
    ) = Layer(
        id = newId(), type = LayerType.SHAPE, cx = cx, cy = cy, w = w, h = h, shape = kind,
        color = color, color2 = color2, rotation = rot, opacity = op, corner = corner,
    )

    private fun e(
        id: String, cx: Float, cy: Float, w: Float, h: Float, color: Long,
        color2: Long? = null, rot: Float = 0f, op: Float = 1f,
    ) = Layer(
        id = newId(), type = LayerType.SHAPE, cx = cx, cy = cy, w = w, h = h, element = id,
        color = color, color2 = color2, rotation = rot, opacity = op,
    )

    val categories = listOf(
        TemplateCat("ramadan", "رمضان والأعياد", "Ramadan & Eid"),
        TemplateCat("sale", "عروض", "Sales"),
        TemplateCat("quote", "اقتباسات", "Quotes"),
        TemplateCat("invite", "دعوات", "Invitations"),
        TemplateCat("business", "أعمال", "Business"),
        TemplateCat("celebrate", "مناسبات", "Celebrations"),
    )

    val all: List<TemplateDef> by lazy {
        (base + extra).map { d -> TemplateDef(d.nameAr, d.nameEn, d.cat) { autoAnimate(d.build()) } }
    }

    /** يضيف حركة دخول متتابعة لكل قالب، فيصلح مباشرة للفيديو. */
    private fun autoAnimate(doc: Doc): Doc = doc.copy(
        layers = doc.layers.mapIndexed { i, l ->
            if (l.animIn != "none") l
            else {
                val big = l.w > doc.width * 0.8f && l.h > doc.height * 0.5f
                val kind = when {
                    big || l.type == LayerType.IMAGE -> "fade"
                    l.type == LayerType.TEXT -> if (i % 2 == 0) "slideUp" else "fade"
                    l.element.isNotEmpty() -> "pop"
                    else -> "zoom"
                }
                l.copy(animIn = kind, animDelay = 0.12f * i.coerceAtMost(14), animDur = 0.7f)
            }
        },
    )

    private val base: List<TemplateDef> = listOf(
        TemplateDef("رمضان كريم", "Ramadan Kareem", "ramadan") {
            Doc(
                id = newId(), name = "رمضان كريم", width = 1080, height = 1920,
                bg1 = 0xFF0B4B4A, bg2 = 0xFF07162B,
                layers = listOf(
                    s(ShapeKind.ELLIPSE, 540f, 640f, 520f, 520f, 0xFFFFE29A, 0xFFFF9A3D, op = 0.95f),
                    s(ShapeKind.ELLIPSE, 540f, 640f, 700f, 700f, 0xFFFFC857, op = 0.12f),
                    s(ShapeKind.STAR, 180f, 330f, 70f, 70f, 0xFFFFE29A),
                    s(ShapeKind.STAR, 900f, 420f, 50f, 50f, 0xFFFFE29A, op = 0.8f),
                    s(ShapeKind.STAR, 840f, 1020f, 40f, 40f, 0xFFFFE29A, op = 0.7f),
                    s(ShapeKind.STAR, 230f, 1010f, 56f, 56f, 0xFFFFE29A, op = 0.9f),
                    t("رمضان كريم", 540f, 1190f, 900f, 200f, 0xFFFFE29A, RUQAA),
                    t("كل عام وأنتم بخير", 540f, 1390f, 800f, 70f, 0xFFFFFFFF, TAJ_MED, op = 0.9f),
                    s(ShapeKind.ROUND_RECT, 540f, 1640f, 620f, 110f, 0xFFFFC857, 0xFFFF9A3D, corner = 0.5f),
                    t("تقبّل الله طاعاتكم", 540f, 1640f, 600f, 52f, 0xFF07162B, TAJ_XB),
                ),
            )
        },
        TemplateDef("عرض خاص", "Special Offer", "sale") {
            Doc(
                id = newId(), name = "عرض خاص", width = 1080, height = 1080,
                bg1 = 0xFFFF4F9A, bg2 = 0xFF5B3BFF,
                layers = listOf(
                    s(ShapeKind.ELLIPSE, 900f, 160f, 520f, 520f, 0xFFFFFFFF, op = 0.10f),
                    s(ShapeKind.ELLIPSE, 120f, 960f, 420f, 420f, 0xFFFFFFFF, op = 0.10f),
                    s(ShapeKind.ROUND_RECT, 540f, 520f, 840f, 640f, 0xFFFFFFFF, corner = 0.08f, op = 0.96f),
                    t("خصم", 540f, 330f, 700f, 200f, 0xFF5B3BFF, LALEZAR),
                    t("50%", 540f, 560f, 700f, 230f, 0xFFFF4F9A, POPPINS),
                    t("على جميع المنتجات", 540f, 750f, 700f, 64f, 0xFF17143A, TAJ_XB),
                    s(ShapeKind.ROUND_RECT, 540f, 930f, 460f, 100f, 0xFFFFC857, corner = 0.5f),
                    t("تسوّق الآن", 540f, 930f, 440f, 52f, 0xFF17143A, TAJ_BLACK),
                ),
            )
        },
        TemplateDef("اقتباس", "Quote", "quote") {
            Doc(
                id = newId(), name = "اقتباس", width = 1080, height = 1080,
                bg1 = 0xFFF6EFE3, bg2 = 0xFFE6D6BC,
                layers = listOf(
                    t("”", 540f, 250f, 400f, 420f, 0xFFC9A24B, AMIRI, op = 0.55f),
                    t("من جدّ وجد\nومن زرع حصد", 540f, 560f, 860f, 110f, 0xFF2B2118, AMIRI),
                    s(ShapeKind.ROUND_RECT, 540f, 800f, 180f, 8f, 0xFFC9A24B, corner = 0.5f),
                    t("مثل عربي", 540f, 880f, 700f, 52f, 0xFF6B5A44, TAJ_MED),
                ),
            )
        },
        TemplateDef("دعوة", "Invitation", "invite") {
            Doc(
                id = newId(), name = "دعوة", width = 1080, height = 1920,
                bg1 = 0xFF14102E,
                layers = listOf(
                    s(ShapeKind.ROUND_RECT, 540f, 960f, 960f, 1760f, 0xFFFFC857, 0xFFFF9A3D, corner = 0.06f),
                    s(ShapeKind.ROUND_RECT, 540f, 960f, 936f, 1736f, 0xFF14102E, corner = 0.057f),
                    s(ShapeKind.DIAMOND, 540f, 330f, 90f, 90f, 0xFFFFC857),
                    t("دعوة", 540f, 600f, 800f, 240f, 0xFFFFC857, RUQAA),
                    t("يتشرّف بدعوتكم\nلحضور حفل زفاف", 540f, 980f, 800f, 68f, 0xFFFFFFFF, TAJ_MED),
                    t("أحمد & سارة", 540f, 1280f, 860f, 130f, 0xFFFFE29A, LALEZAR),
                    t("الخميس ٢٠ مايو · ٨:٠٠ مساءً", 540f, 1560f, 800f, 54f, 0xFFFFFFFF, TAJ_MED, op = 0.9f),
                ),
            )
        },
        TemplateDef("إعلان منتج", "Product Launch", "business") {
            Doc(
                id = newId(), name = "إعلان منتج", width = 1920, height = 1080,
                bg1 = 0xFF2A1F6B, bg2 = 0xFF0E0B1F,
                layers = listOf(
                    s(ShapeKind.ELLIPSE, 1380f, 540f, 860f, 860f, 0xFF7B5CFF, 0xFFFF4F9A, op = 0.9f),
                    s(ShapeKind.ELLIPSE, 1380f, 540f, 1100f, 1100f, 0xFF7B5CFF, op = 0.15f),
                    s(ShapeKind.HEXAGON, 1380f, 540f, 420f, 420f, 0xFFFFFFFF, op = 0.95f),
                    t("منتج جديد", 640f, 400f, 1000f, 190f, 0xFFFFFFFF, TAJ_BLACK, align = 0),
                    t("تجربة أسرع. تصميم أجمل.", 640f, 600f, 1000f, 72f, 0xFFB9B2FF, TAJ_MED, align = 0),
                    s(ShapeKind.ROUND_RECT, 420f, 800f, 380f, 100f, 0xFFFFC857, corner = 0.5f),
                    t("اكتشف الآن", 420f, 800f, 360f, 50f, 0xFF17143A, TAJ_BLACK),
                ),
            )
        },
        TemplateDef("مبروك", "Congrats", "celebrate") {
            Doc(
                id = newId(), name = "مبروك", width = 1080, height = 1080,
                bg1 = 0xFFFFE29A, bg2 = 0xFFFF9A3D,
                layers = listOf(
                    s(ShapeKind.STAR, 170f, 190f, 120f, 120f, 0xFFFF4F9A, rot = 15f),
                    s(ShapeKind.STAR, 920f, 260f, 90f, 90f, 0xFF7B5CFF, rot = -10f),
                    s(ShapeKind.HEART, 900f, 880f, 150f, 140f, 0xFFFF4F9A, rot = 12f),
                    s(ShapeKind.DIAMOND, 150f, 860f, 90f, 90f, 0xFF7B5CFF),
                    t("مبروك", 540f, 470f, 900f, 340f, 0xFF2A1F6B, LALEZAR),
                    t("ألف مبروك على هذا الإنجاز", 540f, 760f, 860f, 66f, 0xFF2A1F6B, ALMARAI),
                ),
            )
        },
    )

    private val extra: List<TemplateDef> = listOf(
        TemplateDef("رمضان – فانوس", "Ramadan Lantern", "ramadan") {
            Doc(
                id = newId(), name = "رمضان – فانوس", width = 1080, height = 1920,
                bg1 = 0xFF0B4B4A, bgImage = "asset:images/pt_emerald.jpg",
                layers = listOf(
                    s(ShapeKind.ELLIPSE, 540f, 560f, 760f, 760f, 0xFFFFC857, op = 0.10f),
                    e("lantern_1", 540f, 520f, 380f, 690f, 0xFFFFC857, 0xFFFF9A3D),
                    e("crescent_1", 860f, 240f, 190f, 190f, 0xFFFFE29A),
                    e("star_5_1", 200f, 300f, 60f, 60f, 0xFFFFE29A),
                    e("star_5_1", 130f, 760f, 40f, 40f, 0xFFFFE29A, op = 0.7f),
                    t("رمضان مبارك", 540f, 1130f, 920f, 190f, 0xFFFFE29A, RUQAA),
                    t("أسعد الله أوقاتكم بالخير والبركة", 540f, 1360f, 840f, 64f, 0xFFFFFFFF, TAJ_MED),
                    e("line_divider", 540f, 1480f, 520f, 64f, 0xFFFFC857),
                ),
            )
        },
        TemplateDef("عيد مبارك", "Eid Mubarak", "ramadan") {
            Doc(
                id = newId(), name = "عيد مبارك", width = 1080, height = 1080,
                bg1 = 0xFF2A1F6B, bgImage = "asset:images/bg_midnight.jpg",
                layers = listOf(
                    e("moonstar_1", 540f, 330f, 330f, 300f, 0xFFFFE29A, 0xFFFFC857),
                    e("spark_2", 180f, 220f, 70f, 70f, 0xFFFFFFFF, op = 0.9f),
                    e("spark_2", 900f, 420f, 50f, 50f, 0xFFFFFFFF, op = 0.8f),
                    e("spark_2", 250f, 700f, 40f, 40f, 0xFFFFFFFF, op = 0.7f),
                    t("عيد مبارك", 540f, 640f, 900f, 230f, 0xFFFFC857, LALEZAR),
                    t("كل عام وأنتم إلى الله أقرب", 540f, 860f, 860f, 62f, 0xFFFFFFFF, TAJ_MED),
                ),
            )
        },
        TemplateDef("جمعة مباركة", "Blessed Friday", "ramadan") {
            Doc(
                id = newId(), name = "جمعة مباركة", width = 1080, height = 1920,
                bg1 = 0xFFFF9A3D, bgImage = "asset:images/bg_sunset.jpg",
                layers = listOf(
                    s(ShapeKind.ELLIPSE, 540f, 1040f, 640f, 640f, 0xFFFFE29A, 0xFFFF9A3D, op = 0.9f),
                    e("mosque_1", 540f, 1500f, 1080f, 720f, 0xFF2A1F6B),
                    e("crescent_2", 540f, 330f, 150f, 150f, 0xFFFFFFFF, op = 0.95f),
                    t("جمعة مباركة", 540f, 560f, 920f, 190f, 0xFFFFFFFF, RUQAA),
                    t("اللهم اجعلها جمعة خير وبركة", 540f, 790f, 860f, 62f, 0xFFFFFFFF, TAJ_MED, op = 0.95f),
                ),
            )
        },
        TemplateDef("تخفيضات الجمعة", "Friday Sale", "sale") {
            Doc(
                id = newId(), name = "تخفيضات الجمعة", width = 1080, height = 1080,
                bg1 = 0xFF1B0505, bgImage = "asset:images/bg_lava.jpg",
                layers = listOf(
                    e("seal_zig_24", 540f, 500f, 760f, 760f, 0xFFFFE29A, 0xFFFFC857),
                    t("50%", 540f, 450f, 640f, 300f, 0xFFB91C1C, POPPINS),
                    t("خصم", 540f, 660f, 600f, 110f, 0xFF7F1D1D, LALEZAR),
                    t("تخفيضات الجمعة", 540f, 900f, 900f, 100f, 0xFFFFFFFF, TAJ_BLACK),
                    t("لفترة محدودة", 540f, 1000f, 700f, 48f, 0xFFFFE29A, TAJ_MED),
                ),
            )
        },
        TemplateDef("وصل حديثاً", "New Arrival", "sale") {
            Doc(
                id = newId(), name = "وصل حديثاً", width = 1920, height = 1080,
                bg1 = 0xFF0E0B1F, bgImage = "asset:images/bg_aurora.jpg",
                layers = listOf(
                    e("blob_7", 1400f, 540f, 800f, 800f, 0xFFFFFFFF, op = 0.14f),
                    e("blob_12", 1400f, 540f, 620f, 620f, 0xFF7B5CFF, 0xFFFF4F9A),
                    e("heart_1", 1400f, 540f, 260f, 260f, 0xFFFFFFFF),
                    t("وصل حديثاً", 560f, 420f, 1000f, 200f, 0xFFFFFFFF, TAJ_BLACK, align = 0),
                    t("تشكيلة جديدة بتصاميم عصرية", 560f, 620f, 1000f, 70f, 0xFFE0D9FF, TAJ_MED, align = 0),
                    s(ShapeKind.ROUND_RECT, 330f, 820f, 380f, 100f, 0xFFFFC857, corner = 0.5f),
                    t("تسوّق الآن", 330f, 820f, 360f, 50f, 0xFF17143A, TAJ_BLACK),
                ),
            )
        },
        TemplateDef("عرض الصيف", "Summer Deal", "sale") {
            Doc(
                id = newId(), name = "عرض الصيف", width = 1080, height = 1920,
                bg1 = 0xFFFF9A3D, bgImage = "asset:images/bg_sunset.jpg",
                layers = listOf(
                    e("seal_scal_20", 540f, 560f, 700f, 700f, 0xFFFFFFFF, op = 0.95f),
                    t("صيف", 540f, 470f, 600f, 230f, 0xFFFF4F9A, LALEZAR),
                    t("خصم 40%", 540f, 700f, 600f, 110f, 0xFF2A1F6B, TAJ_BLACK),
                    e("line_wave", 540f, 1280f, 960f, 150f, 0xFFFFFFFF, op = 0.9f),
                    e("line_wave", 540f, 1440f, 960f, 150f, 0xFFFFFFFF, op = 0.6f),
                    t("على كل الأقسام", 540f, 1000f, 800f, 70f, 0xFFFFFFFF, TAJ_XB),
                ),
            )
        },
        TemplateDef("اقتباس ليلي", "Night Quote", "quote") {
            Doc(
                id = newId(), name = "اقتباس ليلي", width = 1080, height = 1080,
                bg1 = 0xFF07061A, bgImage = "asset:images/bg_midnight.jpg",
                layers = listOf(
                    e("spark_1", 160f, 160f, 80f, 80f, 0xFFFFE29A, op = 0.9f),
                    e("spark_1", 930f, 900f, 60f, 60f, 0xFFFFE29A, op = 0.7f),
                    t("لا تؤجّل حلمك إلى الغد\nفالأيام لا تنتظر أحدًا", 540f, 500f, 880f, 100f, 0xFFFFFFFF, AMIRI),
                    e("line_divider", 540f, 760f, 420f, 52f, 0xFFFFC857),
                    t("حكمة", 540f, 860f, 600f, 52f, 0xFFB9B2FF, TAJ_MED),
                ),
            )
        },
        TemplateDef("اقتباس بإطار", "Framed Quote", "quote") {
            Doc(
                id = newId(), name = "اقتباس بإطار", width = 1080, height = 1080,
                bg1 = 0xFFF6EFE3, bgImage = "asset:images/pt_sand.jpg",
                layers = listOf(
                    e("frame_round_1", 540f, 540f, 940f, 940f, 0xFFC9A24B),
                    e("frame_double_0", 540f, 540f, 840f, 840f, 0xFFC9A24B, op = 0.6f),
                    t("العلم نور", 540f, 470f, 720f, 150f, 0xFF2B2118, AMIRI),
                    t("والجهل ظلام", 540f, 650f, 720f, 150f, 0xFF2B2118, AMIRI),
                ),
            )
        },
        TemplateDef("حكمة اليوم", "Daily Wisdom", "quote") {
            Doc(
                id = newId(), name = "حكمة اليوم", width = 1080, height = 1920,
                bg1 = 0xFFFFF1F8, bgImage = "asset:images/bg_candy.jpg",
                layers = listOf(
                    e("blob_21", 540f, 760f, 900f, 900f, 0xFFFFFFFF, op = 0.55f),
                    t("حكمة اليوم", 540f, 330f, 800f, 120f, 0xFF7B5CFF, TAJ_BLACK),
                    t("ابتسم فالحياة\nأجمل بابتسامتك", 540f, 760f, 740f, 100f, 0xFF2A1F6B, AMIRI),
                    e("heart_0", 540f, 1160f, 150f, 150f, 0xFFFF4F9A),
                ),
            )
        },
        TemplateDef("حفل تخرّج", "Graduation", "invite") {
            Doc(
                id = newId(), name = "حفل تخرّج", width = 1080, height = 1920,
                bg1 = 0xFF14102E, bgImage = "asset:images/pt_royal.jpg",
                layers = listOf(
                    e("frame_arch_1", 540f, 880f, 820f, 1380f, 0xFFFFC857),
                    e("star_8_1", 540f, 360f, 150f, 150f, 0xFFFFE29A),
                    t("حفل تخرّج", 540f, 700f, 700f, 150f, 0xFFFFC857, RUQAA),
                    t("يسعدنا حضوركم\nلمشاركتنا فرحة التخرّج", 540f, 960f, 640f, 60f, 0xFFFFFFFF, TAJ_MED),
                    t("الأحد · ٦:٠٠ مساءً", 540f, 1280f, 640f, 56f, 0xFFFFE29A, TAJ_XB),
                ),
            )
        },
        TemplateDef("عيد ميلاد", "Birthday", "invite") {
            Doc(
                id = newId(), name = "عيد ميلاد", width = 1080, height = 1080,
                bg1 = 0xFF14102E, bgImage = "asset:images/bk_party.jpg",
                layers = listOf(
                    e("seal_scal_16", 540f, 470f, 640f, 640f, 0xFFFFC857, 0xFFFF4F9A),
                    t("عيد ميلاد", 540f, 400f, 560f, 120f, 0xFFFFFFFF, TAJ_BLACK),
                    t("سعيد", 540f, 560f, 560f, 150f, 0xFF2A1F6B, LALEZAR),
                    e("star_5_0", 170f, 180f, 90f, 90f, 0xFFFFE29A, rot = 15f),
                    e("star_5_0", 910f, 880f, 100f, 100f, 0xFFFF4F9A, rot = -12f),
                    t("ندعوكم لمشاركتنا الفرحة", 540f, 900f, 860f, 62f, 0xFFFFFFFF, TAJ_MED),
                ),
            )
        },
        TemplateDef("مولود جديد", "New Baby", "invite") {
            Doc(
                id = newId(), name = "مولود جديد", width = 1080, height = 1080,
                bg1 = 0xFFECFDF5, bgImage = "asset:images/bg_mint.jpg",
                layers = listOf(
                    e("blob_5", 540f, 520f, 780f, 780f, 0xFFFFFFFF, op = 0.7f),
                    e("heart_2", 540f, 330f, 170f, 160f, 0xFFFF9AD5),
                    t("مولود جديد", 540f, 560f, 760f, 170f, 0xFF0B4B4A, RUQAA),
                    t("بارك الله لكم في الموهوب", 540f, 760f, 800f, 60f, 0xFF14B8A6, TAJ_XB),
                    e("spark_2", 180f, 200f, 70f, 70f, 0xFFFFC857),
                    e("spark_2", 900f, 860f, 60f, 60f, 0xFFFFC857),
                ),
            )
        },
        TemplateDef("قريباً", "Coming Soon", "business") {
            Doc(
                id = newId(), name = "قريباً", width = 1080, height = 1920,
                bg1 = 0xFF07061A, bgImage = "asset:images/bg_midnight.jpg",
                layers = listOf(
                    e("frame_ring_0", 540f, 800f, 820f, 820f, 0xFF7B5CFF, 0xFFFF4F9A),
                    e("frame_ring_2", 540f, 800f, 640f, 640f, 0xFFFFFFFF, op = 0.2f),
                    t("قريباً", 540f, 800f, 700f, 220f, 0xFFFFFFFF, TAJ_BLACK),
                    t("شيء مميّز في الطريق إليكم", 540f, 1400f, 840f, 66f, 0xFFB9B2FF, TAJ_MED),
                    e("line_dots", 540f, 1500f, 400f, 50f, 0xFFFFC857),
                ),
            )
        },
        TemplateDef("نحن نوظّف", "We're Hiring", "business") {
            Doc(
                id = newId(), name = "نحن نوظّف", width = 1080, height = 1080,
                bg1 = 0xFF06182F, bgImage = "asset:images/bg_ocean.jpg",
                layers = listOf(
                    e("ribbon_2", 540f, 330f, 900f, 300f, 0xFFFFC857, 0xFFFF9A3D),
                    t("نحن نوظّف", 540f, 330f, 760f, 120f, 0xFF17143A, TAJ_BLACK),
                    t("انضم إلى فريقنا المبدع", 540f, 600f, 860f, 90f, 0xFFFFFFFF, TAJ_XB),
                    t("أرسل سيرتك الذاتية الآن", 540f, 760f, 800f, 56f, 0xFFB9E6FF, TAJ_MED),
                    e("arrow_block", 540f, 940f, 220f, 110f, 0xFFFFC857, rot = 90f),
                ),
            )
        },
        TemplateDef("افتتاح جديد", "Grand Opening", "business") {
            Doc(
                id = newId(), name = "افتتاح جديد", width = 1080, height = 1080,
                bg1 = 0xFF1A1204, bgImage = "asset:images/bg_gold.jpg",
                layers = listOf(
                    e("seal_zig_32", 540f, 540f, 860f, 860f, 0xFF17143A),
                    e("frame_ring_0", 540f, 540f, 700f, 700f, 0xFFFFC857),
                    t("افتتاح", 540f, 450f, 560f, 150f, 0xFFFFC857, LALEZAR),
                    t("قريباً جداً", 540f, 620f, 560f, 80f, 0xFFFFFFFF, TAJ_XB),
                    e("star_5_1", 540f, 760f, 80f, 80f, 0xFFFFC857),
                ),
            )
        },
        TemplateDef("شكراً لكم", "Thank You", "celebrate") {
            Doc(
                id = newId(), name = "شكراً لكم", width = 1080, height = 1080,
                bg1 = 0xFF3A0B2B, bgImage = "asset:images/bg_rose.jpg",
                layers = listOf(
                    e("heart_1", 540f, 400f, 330f, 310f, 0xFFFFFFFF, op = 0.95f),
                    e("heart_0", 220f, 220f, 110f, 100f, 0xFFFFC857, rot = -15f),
                    e("heart_0", 880f, 760f, 140f, 130f, 0xFFFFC857, rot = 12f),
                    t("شكراً لكم", 540f, 760f, 880f, 190f, 0xFFFFFFFF, RUQAA),
                    t("على دعمكم الدائم", 540f, 930f, 760f, 60f, 0xFFFFE29A, TAJ_MED),
                ),
            )
        },
        TemplateDef("نصيحة اليوم", "Daily Tip", "celebrate") {
            Doc(
                id = newId(), name = "نصيحة اليوم", width = 1080, height = 1080,
                bg1 = 0xFF06201A, bgImage = "asset:images/bg_forest.jpg",
                layers = listOf(
                    e("leaf", 180f, 200f, 160f, 200f, 0xFFC6F135, rot = -25f),
                    e("leaf", 900f, 880f, 160f, 200f, 0xFF4ADE80, rot = 150f),
                    t("نصيحة اليوم", 540f, 330f, 800f, 120f, 0xFFC6F135, TAJ_BLACK),
                    t("اشرب الماء بانتظام\nجسمك يشكرك", 540f, 590f, 800f, 90f, 0xFFFFFFFF, TAJ_XB),
                    e("drop", 540f, 880f, 90f, 120f, 0xFF38BDF8),
                ),
            )
        },
        TemplateDef("مبروك النجاح", "Congrats on Success", "celebrate") {
            Doc(
                id = newId(), name = "مبروك النجاح", width = 1080, height = 1080,
                bg1 = 0xFFFFF1F8, bgImage = "asset:images/bg_candy.jpg",
                layers = listOf(
                    e("star_5_0", 540f, 300f, 250f, 250f, 0xFFFFC857, 0xFFFF9A3D),
                    e("star_5_0", 250f, 180f, 80f, 80f, 0xFF7B5CFF, rot = 20f),
                    e("star_5_0", 860f, 240f, 100f, 100f, 0xFFFF4F9A, rot = -20f),
                    t("مبروك النجاح", 540f, 640f, 900f, 190f, 0xFF2A1F6B, LALEZAR),
                    t("بالتوفيق دائماً في مشوارك", 540f, 860f, 820f, 60f, 0xFF7B5CFF, TAJ_XB),
                ),
            )
        },
    )
}
