package com.hibr.design.ui.home

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.hibr.design.data.AdManager
import kotlinx.coroutines.delay

private class AdHolder(
    val media: MediaView,
    val headline: TextView,
    val body: TextView,
    val cta: Button,
)

private fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

private fun buildAdView(c: Context): NativeAdView {
    val root = NativeAdView(c)
    val col = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(c, 10), dp(c, 10), dp(c, 10), dp(c, 10))
        background = GradientDrawable().apply { setColor(0x1AFFFFFF); cornerRadius = dp(c, 14).toFloat() }
    }
    val badge = TextView(c).apply {
        text = c.getString(com.hibr.design.R.string.ad_label)
        setTextColor(Color.parseColor("#17143A"))
        textSize = 10f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(c, 6), dp(c, 1), dp(c, 6), dp(c, 1))
        background = GradientDrawable().apply { setColor(Color.parseColor("#FFC857")); cornerRadius = dp(c, 6).toFloat() }
    }
    val media = MediaView(c).apply {
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, 96)).apply { topMargin = dp(c, 6) }
    }
    val headline = TextView(c).apply {
        setTextColor(Color.WHITE); textSize = 14f; typeface = Typeface.DEFAULT_BOLD; maxLines = 2
        ellipsize = android.text.TextUtils.TruncateAt.END
    }
    val body = TextView(c).apply {
        setTextColor(Color.parseColor("#9B96C9")); textSize = 12f; maxLines = 2
        ellipsize = android.text.TextUtils.TruncateAt.END
    }
    val cta = Button(c).apply {
        isAllCaps = false; textSize = 13f; setTextColor(Color.WHITE)
        background = GradientDrawable().apply { setColor(Color.parseColor("#7B5CFF")); cornerRadius = dp(c, 12).toFloat() }
        minHeight = 0; minimumHeight = 0
        setPadding(dp(c, 8), dp(c, 6), dp(c, 8), dp(c, 6))
    }
    col.addView(badge, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    col.addView(media)
    col.addView(headline, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(c, 6) })
    col.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    col.addView(cta, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(c, 6); gravity = Gravity.CENTER })
    root.addView(col)
    root.mediaView = media
    root.headlineView = headline
    root.bodyView = body
    root.callToActionView = cta
    root.tag = AdHolder(media, headline, body, cta)
    return root
}

private fun bindAd(v: View, ad: NativeAd) {
    val view = v as NativeAdView
    val h = view.tag as AdHolder
    h.headline.text = ad.headline
    h.body.text = ad.body ?: ""
    h.body.visibility = if (ad.body == null) View.GONE else View.VISIBLE
    h.cta.text = ad.callToAction ?: ""
    h.cta.visibility = if (ad.callToAction == null) View.GONE else View.VISIBLE
    h.media.mediaContent = ad.mediaContent
    view.setNativeAd(ad)
}

/** بطاقة إعلان أصلي بشكل بطاقة قالب، مع وسم "إعلان" واضح. لا تظهر للمشتركين. */
@Composable
fun NativeAdCard(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var ad by remember { mutableStateOf<NativeAd?>(null) }
    LaunchedEffect(Unit) {
        // قد لا تكون الإعلانات مهيّأة بعد (بانتظار موافقة المستخدم)
        repeat(12) {
            if (AdManager.canRequestAds) {
                AdManager.loadNative(ctx) { ad = it }
                return@LaunchedEffect
            }
            delay(1500)
        }
    }
    DisposableEffect(Unit) { onDispose { ad?.destroy() } }
    val a = ad ?: return
    AndroidView(
        factory = { c -> buildAdView(c) },
        update = { v -> bindAd(v, a) },
        modifier = modifier.width(200.dp).height(210.dp).clip(RoundedCornerShape(14.dp)),
    )
}
