package com.hibr.design.data

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hibr.design.engine.VideoTier

/**
 * HD: مجاني. Full HD: إعلان مكافأة (يحتاج إنترنت) أو بريميوم. 2K و4K: بريميوم فقط.
 */
object Entitlements {
    enum class Gate { FREE, AD, PREMIUM }

    /** مفتاح مطوّر يظهر في نسخ debug فقط لتجربة كل الجودات بدون دفع. */
    var debugUnlock by mutableStateOf(false)
        private set

    fun init(ctx: Context) {
        debugUnlock = isDebug(ctx) &&
            ctx.getSharedPreferences("hibr_prefs", Context.MODE_PRIVATE).getBoolean("debug_unlock", false)
    }

    fun setDebugUnlock(ctx: Context, v: Boolean) {
        if (!isDebug(ctx)) return
        debugUnlock = v
        ctx.getSharedPreferences("hibr_prefs", Context.MODE_PRIVATE).edit().putBoolean("debug_unlock", v).apply()
    }

    fun gateFor(tier: VideoTier): Gate = when (tier) {
        VideoTier.HD -> Gate.FREE
        VideoTier.FHD -> Gate.AD
        VideoTier.QHD, VideoTier.UHD -> Gate.PREMIUM
    }

    fun isDebug(ctx: Context): Boolean = (ctx.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    val hasFullAccess: Boolean get() = BillingManager.isPremium || debugUnlock

    /** هل يمكن التصدير بهذه الجودة بدون أي خطوة إضافية؟ */
    fun allowed(@Suppress("UNUSED_PARAMETER") ctx: Context, tier: VideoTier): Boolean =
        gateFor(tier) == Gate.FREE || hasFullAccess
}
