package com.hibr.design

import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.Box
import com.hibr.design.data.AdManager
import com.hibr.design.data.BillingManager
import com.hibr.design.data.Lang
import com.hibr.design.data.Services
import com.hibr.design.model.Doc
import com.hibr.design.ui.editor.EditorScreen
import com.hibr.design.ui.home.HomeScreen
import com.hibr.design.ui.onboarding.OnboardingScreen
import com.hibr.design.ui.paywall.PaywallScreen
import com.hibr.design.ui.settings.SettingsScreen
import com.hibr.design.ui.theme.HibrTheme

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(Lang.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Services.init(applicationContext)
        AdManager.start(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
        )
        setContent {
            // العربية هي الأساس: أي لغة غير الإنجليزية تُعرض بالعربية واتجاه RTL
            val rtl = resources.configuration.locales[0].language != "en"
            HibrTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    HibrApp()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // مزامنة حالة الاشتراك (قد يكون ألغى أو جدّد من Google Play)
        BillingManager.refreshPurchases()
    }
}

@Composable
fun HibrApp() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("hibr_prefs", android.content.Context.MODE_PRIVATE) }
    var onboarded by remember { mutableStateOf(prefs.getBoolean("onboarded", false)) }
    if (!onboarded) {
        OnboardingScreen(onDone = {
            prefs.edit().putBoolean("onboarded", true).apply()
            onboarded = true
        })
        return
    }
    var editing by remember { mutableStateOf<Doc?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var showPaywall by remember { mutableStateOf(false) }
    val current = editing

    Box {
        if (current == null) {
            if (showSettings) {
                BackHandler { showSettings = false }
                SettingsScreen(onBack = { showSettings = false }, onPremium = { showPaywall = true })
            } else {
                HomeScreen(
                    onOpen = { editing = it },
                    refreshKey = refresh,
                    onSettings = { showSettings = true },
                    onPremium = { showPaywall = true },
                )
            }
        } else {
            BackHandler {
                editing = null
                refresh++
            }
            EditorScreen(
                initial = current,
                onClose = {
                    editing = null
                    refresh++
                },
                onPaywall = { showPaywall = true },
            )
        }
        if (showPaywall) {
            BackHandler { showPaywall = false }
            PaywallScreen(onClose = { showPaywall = false })
        }
    }
}
