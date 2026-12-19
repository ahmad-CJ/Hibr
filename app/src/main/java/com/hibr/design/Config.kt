package com.hibr.design

object Config {
    /** غيّره إلى عنوان مشروعك على Cloudflare Pages (بدون / في النهاية). */
    const val FONTS_BASE_URL = "https://hibr-fonts.pages.dev"

    /** موقع السياسة والشروط (مجلد hibr-site مرفوع على Cloudflare Pages). */
    const val SITE_URL = "https://hibr-app.pages.dev"
    const val PRIVACY_URL = "$SITE_URL/privacy.html"
    const val TERMS_URL = "$SITE_URL/terms.html"
    const val SUPPORT_EMAIL = "support@example.com"

    // ---- AdMob (النسخ الحقيقية؛ نسخ debug تستخدم معرّفات الاختبار الرسمية من Google) ----
    const val ADMOB_REWARDED = "ca-app-pub-3302338004628402/9259389715"
    const val ADMOB_NATIVE = "ca-app-pub-3302338004628402/9419171816"
    const val ADMOB_INTERSTITIAL = "ca-app-pub-3302338004628402/8227022413"

    const val TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917"
    const val TEST_NATIVE = "ca-app-pub-3940256099942544/2247696110"
    const val TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"

    // ---- Google Play Billing ----
    const val SKU_MONTHLY = "hibr_premium_monthly"
    const val SKU_YEARLY = "hibr_premium_yearly"
    const val SKU_LIFETIME = "hibr_premium_lifetime"
}
