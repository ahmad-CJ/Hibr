package com.hibr.design.data

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * لغة التطبيق: افتراضيًا حسب لغة الجهاز (system). يمكن للمستخدم تثبيت العربية أو الإنجليزية.
 */
object Lang {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("hibr_prefs", Context.MODE_PRIVATE)

    fun get(ctx: Context): String = prefs(ctx).getString("lang", "system") ?: "system"

    fun save(ctx: Context, code: String) {
        prefs(ctx).edit().putString("lang", code).apply()
    }

    /** يُستدعى من attachBaseContext في النشاط ليطبّق اللغة المختارة على كل الموارد. */
    fun wrap(base: Context): Context {
        val code = get(base)
        if (code == "system") return base
        val locale = Locale(code)
        Locale.setDefault(locale)
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocale(locale)
        cfg.setLayoutDirection(locale)
        return base.createConfigurationContext(cfg)
    }
}
