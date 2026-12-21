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
        TemplateCat("social", "وسائل التواصل", "Social media"),
        TemplateCat("cards", "بطاقات وشهادات", "Cards & certificates"),
        TemplateCat("print", "مطبوعات", "Print"),
    )

    val all: List<TemplateDef> by lazy {
        (base + extra + more).map { d -> TemplateDef(d.nameAr, d.nameEn, d.cat) { autoAnimate(d.build()) } }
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

    private val more: List<TemplateDef> = listOf(
        TemplateDef("يوتيوب – تحدّي", "YouTube Challenge", "social") {
            Doc(
                id = newId(), name = "يوتيوب – تحدّي", width = 1280, height = 720,
                bg1 = 0xFF1B0505, bgImage = "asset:images/bg_lava.jpg",
                layers = listOf(
                    e("rays_24", 900f, 360f, 1300f, 1300f, 0xFFFFC857, op = 0.18f),
                    t("تحدّي", 360f, 250f, 640f, 190f, 0xFFFFFFFF, TAJ_BLACK, align = 0),
                    t("24 ساعة!", 360f, 440f, 640f, 150f, 0xFFFFC857, LALEZAR, align = 0),
                    e("arrow_block", 760f, 600f, 200f, 110f, 0xFFFFFFFF, rot = -20f),
                    e("seal_zig_24", 1040f, 200f, 300f, 300f, 0xFFFF2D55),
                    t("جديد", 1040f, 200f, 260f, 80f, 0xFFFFFFFF, TAJ_BLACK, rot = -8f),
                ),
            )
        },
        TemplateDef("يوتيوب – مراجعة", "YouTube Review", "social") {
            Doc(
                id = newId(), name = "يوتيوب – مراجعة", width = 1280, height = 720,
                bg1 = 0xFF06182F, bgImage = "asset:images/bg_ocean.jpg",
                layers = listOf(
                    e("blob_14", 1000f, 380f, 640f, 640f, 0xFFFFFFFF, op = 0.15f),
                    e("blob_23", 1000f, 380f, 500f, 500f, 0xFF7B5CFF, 0xFFFF4F9A),
                    t("مراجعة", 330f, 230f, 560f, 170f, 0xFFFFFFFF, TAJ_BLACK, align = 0),
                    t("هل يستحق؟", 330f, 420f, 560f, 120f, 0xFFFFC857, TAJ_XB, align = 0),
                    s(ShapeKind.ROUND_RECT, 260f, 590f, 420f, 90f, 0xFFFF4F9A, corner = 0.5f),
                    t("شاهد الآن", 260f, 590f, 400f, 46f, 0xFFFFFFFF, TAJ_BLACK),
                ),
            )
        },
        TemplateDef("إنستغرام – عرض عمودي", "Instagram Portrait Offer", "sale") {
            Doc(
                id = newId(), name = "إنستغرام – عرض عمودي", width = 1080, height = 1350,
                bg1 = 0xFFFFF1F8, bgImage = "asset:images/bg_candy.jpg",
                layers = listOf(
                    e("mandala_12_a", 540f, 480f, 780f, 780f, 0xFFFFFFFF, op = 0.5f),
                    e("blob_31", 540f, 480f, 560f, 560f, 0xFFFF4F9A, 0xFF7B5CFF),
                    t("عرض", 540f, 380f, 700f, 150f, 0xFFFFFFFF, TAJ_BLACK),
                    t("نهاية الأسبوع", 540f, 540f, 700f, 80f, 0xFFFFE29A, TAJ_XB),
                    e("frame_corners_1", 540f, 675f, 1000f, 1250f, 0xFF7B5CFF, op = 0.8f),
                    t("خصم يصل إلى", 540f, 900f, 800f, 56f, 0xFF2A1F6B, TAJ_MED),
                    t("70%", 540f, 1060f, 700f, 220f, 0xFFFF4F9A, POPPINS),
                    t("لفترة محدودة · تسوّق الآن", 540f, 1240f, 900f, 50f, 0xFF2A1F6B, TAJ_XB),
                ),
            )
        },
        TemplateDef("بطاقة أعمال – ذهبية", "Business Card – Gold", "cards") {
            Doc(
                id = newId(), name = "بطاقة أعمال – ذهبية", width = 1050, height = 600,
                bg1 = 0xFF14102E,
                layers = listOf(
                    e("pattern_octa_3", 800f, 300f, 600f, 600f, 0xFFFFC857, op = 0.08f),
                    e("frame_corners_2", 525f, 300f, 980f, 540f, 0xFFFFC857, op = 0.9f),
                    e("star_8_1", 150f, 170f, 110f, 110f, 0xFFFFC857),
                    t("محمد العلي", 640f, 200f, 560f, 78f, 0xFFFFFFFF, TAJ_BLACK, align = 0),
                    t("مصمم جرافيك", 640f, 285f, 560f, 40f, 0xFFFFC857, TAJ_MED, align = 0),
                    e("line_divider", 640f, 350f, 420f, 50f, 0xFFFFC857, op = 0.7f),
                    t("+966 5X XXX XXXX", 640f, 430f, 560f, 36f, 0xFFD9D6EE, POPPINS, align = 0),
                    t("name@mail.com", 640f, 485f, 560f, 32f, 0xFFD9D6EE, POPPINS, align = 0),
                ),
            )
        },
        TemplateDef("بطاقة أعمال – بسيطة", "Business Card – Minimal", "cards") {
            Doc(
                id = newId(), name = "بطاقة أعمال – بسيطة", width = 1050, height = 600,
                bg1 = 0xFFFFFFFF,
                layers = listOf(
                    s(ShapeKind.RECT, 130f, 300f, 260f, 600f, 0xFF7B5CFF, 0xFFFF4F9A),
                    e("blob_9", 130f, 90f, 150f, 150f, 0xFFFFFFFF, op = 0.25f),
                    t("سارة أحمد", 660f, 210f, 620f, 80f, 0xFF17143A, TAJ_BLACK, align = 0),
                    t("مديرة تسويق", 660f, 300f, 620f, 42f, 0xFF7B5CFF, TAJ_XB, align = 0),
                    t("+971 5X XXX XXXX", 660f, 400f, 620f, 36f, 0xFF4A4678, POPPINS, align = 0),
                    t("www.example.com", 660f, 455f, 620f, 34f, 0xFF4A4678, POPPINS, align = 0),
                ),
            )
        },
        TemplateDef("شهادة تقدير", "Certificate of Appreciation", "cards") {
            Doc(
                id = newId(), name = "شهادة تقدير", width = 1754, height = 1240,
                bg1 = 0xFFF6EFE3, bgImage = "asset:images/pt_sand.jpg",
                layers = listOf(
                    e("frame_double_1", 877f, 620f, 1660f, 1140f, 0xFFC9A24B),
                    e("frame_corners_3", 877f, 620f, 1600f, 1080f, 0xFFC9A24B),
                    e("mandala_16_a", 877f, 250f, 200f, 200f, 0xFFC9A24B),
                    t("شهادة تقدير", 877f, 430f, 1200f, 150f, 0xFF2B2118, AMIRI),
                    t("تُمنح هذه الشهادة إلى", 877f, 600f, 1000f, 54f, 0xFF6B5A44, TAJ_MED),
                    t("اسم المستلم", 877f, 740f, 1100f, 110f, 0xFFC9A24B, RUQAA),
                    e("line_divider", 877f, 850f, 700f, 80f, 0xFFC9A24B),
                    t("تقديرًا لجهوده المتميزة وعطائه المستمر", 877f, 960f, 1200f, 48f, 0xFF2B2118, TAJ_MED),
                    t("التاريخ: ../../....", 477f, 1090f, 500f, 36f, 0xFF6B5A44, TAJ_MED),
                    t("التوقيع", 1277f, 1090f, 500f, 36f, 0xFF6B5A44, TAJ_MED),
                ),
            )
        },
        TemplateDef("قائمة طعام", "Menu", "print") {
            Doc(
                id = newId(), name = "قائمة طعام", width = 1240, height = 1754,
                bg1 = 0xFF1A1204, bgImage = "asset:images/bg_gold.jpg",
                layers = listOf(
                    s(ShapeKind.ROUND_RECT, 620f, 877f, 1120f, 1620f, 0xFF14102E, corner = 0.03f, op = 0.92f),
                    e("frame_double_0", 620f, 877f, 1080f, 1580f, 0xFFFFC857, op = 0.8f),
                    t("القائمة", 620f, 220f, 800f, 170f, 0xFFFFC857, RUQAA),
                    e("line_divider", 620f, 340f, 520f, 60f, 0xFFFFC857),
                    t("المقبّلات", 620f, 470f, 700f, 70f, 0xFFFFFFFF, TAJ_BLACK),
                    t("حمّص · متبّل · فتّوش", 620f, 560f, 800f, 44f, 0xFFD9D6EE, TAJ_MED),
                    t("الأطباق الرئيسية", 620f, 760f, 800f, 70f, 0xFFFFFFFF, TAJ_BLACK),
                    t("مشاوي مشكّلة · كبسة · مندي", 620f, 850f, 900f, 44f, 0xFFD9D6EE, TAJ_MED),
                    t("الحلويات", 620f, 1050f, 700f, 70f, 0xFFFFFFFF, TAJ_BLACK),
                    t("كنافة · بقلاوة · أم علي", 620f, 1140f, 800f, 44f, 0xFFD9D6EE, TAJ_MED),
                    t("المشروبات", 620f, 1340f, 700f, 70f, 0xFFFFFFFF, TAJ_BLACK),
                    t("شاي · قهوة عربية · عصائر طازجة", 620f, 1430f, 900f, 44f, 0xFFD9D6EE, TAJ_MED),
                ),
            )
        },
        TemplateDef("غلاف فيسبوك", "Facebook Cover", "social") {
            Doc(
                id = newId(), name = "غلاف فيسبوك", width = 1640, height = 624,
                bg1 = 0xFF2A1F6B, bgImage = "asset:images/bg_aurora.jpg",
                layers = listOf(
                    e("blob_40", 1380f, 312f, 620f, 620f, 0xFFFFFFFF, op = 0.12f),
                    e("mandala_10_b", 1380f, 312f, 440f, 440f, 0xFFFFC857, op = 0.9f),
                    t("اسم صفحتك هنا", 740f, 250f, 1000f, 130f, 0xFFFFFFFF, TAJ_BLACK, align = 0),
                    t("وصف قصير يعبّر عن نشاطك", 740f, 400f, 1000f, 56f, 0xFFE0D9FF, TAJ_MED, align = 0),
                ),
            )
        },
        TemplateDef("عنوان عرض تقديمي", "Presentation Title", "business") {
            Doc(
                id = newId(), name = "عنوان عرض تقديمي", width = 1920, height = 1080,
                bg1 = 0xFF0E0B1F, bgImage = "asset:images/wv_violet.jpg",
                layers = listOf(
                    s(ShapeKind.ROUND_RECT, 960f, 540f, 1500f, 700f, 0xFF0E0B1F, corner = 0.05f, op = 0.55f),
                    e("rays_16", 1560f, 220f, 380f, 380f, 0xFFFFC857, op = 0.5f),
                    t("عنوان العرض", 960f, 470f, 1300f, 170f, 0xFFFFFFFF, TAJ_BLACK),
                    t("عنوان فرعي يوضّح الفكرة", 960f, 650f, 1300f, 66f, 0xFFB9B2FF, TAJ_MED),
                    e("line_divider", 960f, 770f, 560f, 70f, 0xFFFFC857),
                ),
            )
        },
        TemplateDef("دعوة زفاف ملكية", "Royal Wedding Invitation", "invite") {
            Doc(
                id = newId(), name = "دعوة زفاف ملكية", width = 1050, height = 1500,
                bg1 = 0xFF14102E, bgImage = "asset:images/pt_royal.jpg",
                layers = listOf(
                    e("frame_double_2", 525f, 750f, 960f, 1380f, 0xFFFFC857, op = 0.9f),
                    e("mandala_14_a", 525f, 330f, 340f, 340f, 0xFFFFC857),
                    t("بسم الله الرحمن الرحيم", 525f, 560f, 800f, 44f, 0xFFFFE29A, TAJ_MED),
                    t("دعوة زفاف", 525f, 700f, 800f, 140f, 0xFFFFFFFF, RUQAA),
                    t("نبيل & ريم", 525f, 880f, 800f, 110f, 0xFFFFC857, LALEZAR),
                    e("line_divider", 525f, 990f, 520f, 60f, 0xFFFFC857),
                    t("الجمعة ١٥ يونيو ٢٠٢٧", 525f, 1090f, 800f, 52f, 0xFFFFFFFF, TAJ_XB),
                    t("قاعة الأفراح · الساعة ٨ مساءً", 525f, 1170f, 800f, 44f, 0xFFD9D6EE, TAJ_MED),
                ),
            )
        },
        TemplateDef("عيد الأضحى", "Eid al-Adha", "ramadan") {
            Doc(
                id = newId(), name = "عيد الأضحى", width = 1080, height = 1920,
                bg1 = 0xFF0B4B4A, bgImage = "asset:images/pt_emerald.jpg",
                layers = listOf(
                    e("mandala_12_b", 540f, 620f, 760f, 760f, 0xFFFFC857, 0xFFFF9A3D, op = 0.95f),
                    e("crescent_3", 540f, 620f, 300f, 300f, 0xFF0B4B4A),
                    t("عيد الأضحى", 540f, 1180f, 940f, 180f, 0xFFFFE29A, RUQAA),
                    t("مبارك", 540f, 1370f, 800f, 130f, 0xFFFFFFFF, LALEZAR),
                    t("تقبّل الله منّا ومنكم صالح الأعمال", 540f, 1560f, 900f, 56f, 0xFFD9D6EE, TAJ_MED),
                    e("line_divider", 540f, 1670f, 520f, 60f, 0xFFFFC857),
                ),
            )
        },
        TemplateDef("ستوري – سؤال وجواب", "Story – Q&A", "social") {
            Doc(
                id = newId(), name = "ستوري – سؤال وجواب", width = 1080, height = 1920,
                bg1 = 0xFF3A0B2B, bgImage = "asset:images/bg_rose.jpg",
                layers = listOf(
                    e("blob_17", 540f, 700f, 920f, 920f, 0xFFFFFFFF, op = 0.15f),
                    t("اسألني", 540f, 520f, 900f, 200f, 0xFFFFFFFF, TAJ_BLACK),
                    t("أي شيء!", 540f, 730f, 900f, 130f, 0xFFFFE29A, LALEZAR),
                    s(ShapeKind.ROUND_RECT, 540f, 1100f, 860f, 300f, 0xFFFFFFFF, corner = 0.2f, op = 0.95f),
                    t("اكتب سؤالك هنا…", 540f, 1100f, 760f, 54f, 0xFF7B5CFF, TAJ_MED),
                    e("arrow_block", 540f, 1330f, 190f, 100f, 0xFFFFC857, rot = 90f),
                ),
            )
        },
        TemplateDef("عدّ تنازلي – قريباً", "Countdown", "business") {
            Doc(
                id = newId(), name = "عدّ تنازلي – قريباً", width = 1080, height = 1080,
                bg1 = 0xFF07061A, bgImage = "asset:images/bk_cool.jpg",
                layers = listOf(
                    e("frame_ring_1", 540f, 480f, 760f, 760f, 0xFF7B5CFF, 0xFFFF4F9A),
                    t("٣", 540f, 480f, 600f, 360f, 0xFFFFFFFF, POPPINS),
                    t("أيام", 540f, 710f, 600f, 70f, 0xFFB9B2FF, TAJ_XB),
                    t("على الإطلاق", 540f, 930f, 900f, 90f, 0xFFFFC857, TAJ_BLACK),
                ),
            )
        },
        TemplateDef("نصيحة تعليمية", "Tip Card", "social") {
            Doc(
                id = newId(), name = "نصيحة تعليمية", width = 1080, height = 1350,
                bg1 = 0xFFECFDF5, bgImage = "asset:images/bg_mint.jpg",
                layers = listOf(
                    s(ShapeKind.ROUND_RECT, 540f, 675f, 920f, 1150f, 0xFFFFFFFF, corner = 0.06f, op = 0.9f),
                    e("circle_check", 200f, 250f, 130f, 130f, 0xFF14B8A6),
                    t("نصيحة اليوم", 600f, 250f, 640f, 90f, 0xFF0B4B4A, TAJ_BLACK, align = 0),
                    e("line_divider", 540f, 360f, 760f, 70f, 0xFF14B8A6),
                    t("خصّص وقتًا ثابتًا للتعلّم كل يوم\nولو 15 دقيقة فقط", 540f, 650f, 800f, 70f, 0xFF17143A, TAJ_XB),
                    t("احفظ المنشور ✓", 540f, 1100f, 800f, 52f, 0xFF14B8A6, TAJ_BLACK),
                ),
            )
        },
        TemplateDef("إعلان عقار", "Real Estate Ad", "sale") {
            Doc(
                id = newId(), name = "إعلان عقار", width = 1080, height = 1350,
                bg1 = 0xFF06182F, bgImage = "asset:images/bg_ocean.jpg",
                layers = listOf(
                    s(ShapeKind.ROUND_RECT, 540f, 560f, 920f, 700f, 0xFFFFFFFF, op = 0.15f, corner = 0.05f),
                    e("mosque_0", 540f, 560f, 700f, 440f, 0xFFFFFFFF, op = 0.9f),
                    t("للبيع", 540f, 960f, 700f, 150f, 0xFFFFC857, LALEZAR),
                    t("فيلا فاخرة · 4 غرف · موقع مميّز", 540f, 1100f, 900f, 50f, 0xFFFFFFFF, TAJ_XB),
                    e("ticket_1", 540f, 1230f, 620f, 160f, 0xFFFF4F9A),
                    t("اتصل الآن", 540f, 1230f, 520f, 50f, 0xFFFFFFFF, TAJ_BLACK),
                ),
            )
        },
        TemplateDef("غلاف X / تويتر", "X Header", "social") {
            Doc(
                id = newId(), name = "غلاف X / تويتر", width = 1500, height = 500,
                bg1 = 0xFF17143A, bgImage = "asset:images/wv_violet.jpg",
                layers = listOf(
                    e("spark_2", 1300f, 120f, 120f, 120f, 0xFFFFE29A),
                    e("spark_2", 1400f, 330f, 70f, 70f, 0xFFFFE29A, op = 0.7f),
                    t("أصنع محتوى يُلهمك", 780f, 190f, 1000f, 100f, 0xFFFFFFFF, TAJ_BLACK, align = 0),
                    t("تصميم · فيديو · أفكار", 780f, 320f, 1000f, 52f, 0xFFE0D9FF, TAJ_MED, align = 0),
                ),
            )
        },
        TemplateDef("فلاير افتتاح", "Opening Flyer", "print") {
            Doc(
                id = newId(), name = "فلاير افتتاح", width = 1240, height = 1754,
                bg1 = 0xFFFFC857, bgImage = "asset:images/bg_gold.jpg",
                layers = listOf(
                    e("rays_24", 620f, 560f, 1500f, 1500f, 0xFFFFFFFF, op = 0.18f),
                    e("seal_zig_32", 620f, 620f, 860f, 860f, 0xFF17143A),
                    e("frame_ring_0", 620f, 620f, 720f, 720f, 0xFFFFC857),
                    t("الافتتاح", 620f, 560f, 620f, 160f, 0xFFFFC857, LALEZAR),
                    t("الكبير", 620f, 720f, 620f, 110f, 0xFFFFFFFF, TAJ_BLACK),
                    t("الجمعة القادمة · الساعة 5 مساءً", 620f, 1160f, 1000f, 62f, 0xFF17143A, TAJ_BLACK),
                    t("هدايا وعروض حصرية للحضور", 620f, 1270f, 1000f, 52f, 0xFF17143A, TAJ_XB),
                    s(ShapeKind.ROUND_RECT, 620f, 1500f, 700f, 110f, 0xFF17143A, corner = 0.5f),
                    t("العنوان · رقم الهاتف", 620f, 1500f, 660f, 48f, 0xFFFFC857, TAJ_XB),
                ),
            )
        },
    )
}
