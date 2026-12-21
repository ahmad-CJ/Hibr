package com.hibr.design.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hibr.design.Config
import com.hibr.design.R
import com.hibr.design.data.AdManager
import com.hibr.design.data.BillingManager
import com.hibr.design.data.Entitlements
import com.hibr.design.data.Lang
import com.hibr.design.ui.findActivity
import com.hibr.design.ui.openUrl
import com.hibr.design.ui.sendEmail
import com.hibr.design.ui.theme.Ink0
import com.hibr.design.ui.theme.Ink1
import com.hibr.design.ui.theme.Rose
import com.hibr.design.ui.theme.TextHi
import com.hibr.design.ui.theme.TextLo

@Composable
fun SettingsScreen(onBack: () -> Unit, onPremium: () -> Unit) {
    val ctx = LocalContext.current
    var showLicenses by remember { mutableStateOf(false) }
    var showLang by remember { mutableStateOf(false) }
    val version = remember {
        try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" } catch (_: Exception) { "" }
    }
    Column(
        Modifier.fillMaxSize().background(Ink0).windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = TextHi) }
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge, color = TextHi)
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (BillingManager.isPremium) {
                SettingRow(label = stringResource(R.string.premium_active), sub = stringResource(R.string.premium_active_sub)) {}
            } else {
                SettingRow(label = stringResource(R.string.go_premium), sub = stringResource(R.string.go_premium_sub), onClick = onPremium)
            }
            SettingRow(label = stringResource(R.string.restore), sub = stringResource(R.string.restore_sub)) {
                BillingManager.refreshPurchases()
                android.widget.Toast.makeText(ctx, R.string.restore_checking, android.widget.Toast.LENGTH_SHORT).show()
            }
            val act = ctx.findActivity()
            if (act != null && AdManager.privacyOptionsRequired(act)) {
                SettingRow(label = stringResource(R.string.privacy_options), sub = stringResource(R.string.privacy_options_sub)) {
                    AdManager.showPrivacyOptions(act)
                }
            }
            SettingRow(label = stringResource(R.string.language), sub = langName(Lang.get(ctx))) { showLang = true }
            SettingRow(label = stringResource(R.string.privacy)) { ctx.openUrl(Config.PRIVACY_URL) }
            SettingRow(label = stringResource(R.string.terms)) { ctx.openUrl(Config.TERMS_URL) }
            SettingRow(label = stringResource(R.string.contact_support), sub = Config.SUPPORT_EMAIL) { ctx.sendEmail(Config.SUPPORT_EMAIL) }
            SettingRow(label = stringResource(R.string.licenses), sub = stringResource(R.string.licenses_sub)) { showLicenses = true }
            if (Entitlements.isDebug(ctx)) {
                SettingRow(label = "Ad Inspector", sub = AdManager.status()) {
                    ctx.findActivity()?.let { a -> com.google.android.gms.ads.MobileAds.openAdInspector(a) { } }
                }
                SettingRow(
                    label = stringResource(R.string.debug_unlock), sub = stringResource(R.string.debug_unlock_sub),
                    trailing = {
                        Switch(checked = Entitlements.debugUnlock, onCheckedChange = { Entitlements.setDebugUnlock(ctx, it) })
                    },
                ) { Entitlements.setDebugUnlock(ctx, !Entitlements.debugUnlock) }
            }
            Text(
                "${stringResource(R.string.app_name)} $version", color = TextLo,
                modifier = Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.labelMedium,
            )
        }
    }
    if (showLang) {
        AlertDialog(
            onDismissRequest = { showLang = false },
            containerColor = Ink1,
            title = { Text(stringResource(R.string.language), color = TextHi) },
            text = {
                Column {
                    for ((code, name) in listOf("system" to stringResource(R.string.lang_system), "ar" to "العربية", "en" to "English")) {
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                showLang = false
                                if (Lang.get(ctx) != code) {
                                    Lang.save(ctx, code)
                                    ctx.findActivity()?.recreate()
                                }
                            }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(name, color = if (Lang.get(ctx) == code) Rose else TextHi, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLang = false }) { Text(stringResource(R.string.cancel), color = TextLo) } },
        )
    }
    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            containerColor = Ink1,
            title = { Text(stringResource(R.string.licenses), color = TextHi) },
            text = { Text(stringResource(R.string.licenses_body), color = TextLo) },
            confirmButton = { TextButton(onClick = { showLicenses = false }) { Text(stringResource(R.string.done), color = Rose) } },
        )
    }
}

@Composable
private fun SettingRow(
    label: String,
    sub: String = "",
    trailing: @Composable (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    androidx.compose.foundation.layout.Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = TextHi, style = MaterialTheme.typography.titleSmall)
            if (sub.isNotEmpty()) Text(sub, color = TextLo, style = MaterialTheme.typography.bodySmall)
        }
        trailing?.invoke()
    }
}

@Composable
private fun langName(code: String): String = when (code) {
    "ar" -> "العربية"
    "en" -> "English"
    else -> stringResource(R.string.lang_system)
}
