package com.hibr.design.ui.paywall

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hibr.design.Config
import com.hibr.design.R
import com.hibr.design.data.BillingManager
import com.hibr.design.ui.findActivity
import com.hibr.design.ui.openUrl
import com.hibr.design.ui.theme.HibrGradient
import com.hibr.design.ui.theme.Ink0
import com.hibr.design.ui.theme.Ink1
import com.hibr.design.ui.theme.Ink2
import com.hibr.design.ui.theme.Rose
import com.hibr.design.ui.theme.TextHi
import com.hibr.design.ui.theme.TextLo
import com.hibr.design.ui.theme.Violet

@Composable
fun PaywallScreen(onClose: () -> Unit) {
    val ctx = LocalContext.current
    var selected by remember { mutableStateOf(Config.SKU_YEARLY) }
    val premium = BillingManager.isPremium
    val products = BillingManager.products

    LaunchedEffect(premium) { if (premium) onClose() }
    LaunchedEffect(Unit) { BillingManager.retry() }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF2A1F6B), Ink0, Ink0)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth()) {
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = TextHi) }
            }
            Box(
                Modifier.size(84.dp).clip(CircleShape).background(HibrGradient),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Star, null, tint = Color(0xFF17143A), modifier = Modifier.size(46.dp)) }
            Text(stringResource(R.string.premium_title), style = MaterialTheme.typography.headlineMedium, color = TextHi)
            Text(
                stringResource(R.string.premium_sub), color = TextLo, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
            )
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (b in listOf(R.string.benefit_1, R.string.benefit_2, R.string.benefit_3, R.string.benefit_4)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(24.dp).clip(CircleShape).background(Violet),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                        Text(stringResource(b), Modifier.padding(start = 12.dp), color = TextHi, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            PlanCard(
                title = stringResource(R.string.plan_yearly),
                sub = stringResource(R.string.plan_yearly_sub),
                price = BillingManager.priceOf(Config.SKU_YEARLY),
                badge = stringResource(R.string.plan_best),
                selected = selected == Config.SKU_YEARLY,
            ) { selected = Config.SKU_YEARLY }
            PlanCard(
                title = stringResource(R.string.plan_monthly),
                sub = stringResource(R.string.plan_monthly_sub),
                price = BillingManager.priceOf(Config.SKU_MONTHLY),
                badge = null,
                selected = selected == Config.SKU_MONTHLY,
            ) { selected = Config.SKU_MONTHLY }
            PlanCard(
                title = stringResource(R.string.plan_lifetime),
                sub = stringResource(R.string.plan_lifetime_sub),
                price = BillingManager.priceOf(Config.SKU_LIFETIME),
                badge = null,
                selected = selected == Config.SKU_LIFETIME,
            ) { selected = Config.SKU_LIFETIME }

            if (products.isEmpty()) {
                Text(stringResource(R.string.prices_unavailable), color = Rose, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(HibrGradient)
                    .clickable {
                        val act = ctx.findActivity()
                        if (act == null || !BillingManager.purchase(act, selected)) {
                            Toast.makeText(ctx, R.string.purchase_unavailable, Toast.LENGTH_LONG).show()
                            BillingManager.retry()
                        }
                    }
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.subscribe), color = Color(0xFF17143A), style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = {
                BillingManager.refreshPurchases()
                Toast.makeText(ctx, R.string.restore_checking, Toast.LENGTH_SHORT).show()
            }) { Text(stringResource(R.string.restore), color = TextLo) }

            Text(
                stringResource(R.string.auto_renew_note), color = TextLo, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TextButton(onClick = { ctx.openUrl(Config.TERMS_URL) }) { Text(stringResource(R.string.terms), color = TextLo) }
                TextButton(onClick = { ctx.openUrl(Config.PRIVACY_URL) }) { Text(stringResource(R.string.privacy), color = TextLo) }
            }
        }
    }
}

@Composable
private fun PlanCard(title: String, sub: String, price: String?, badge: String?, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) Ink2 else Ink1)
            .border(if (selected) 2.dp else 1.dp, if (selected) Rose else Color.White.copy(alpha = 0.12f), shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = TextHi, style = MaterialTheme.typography.titleMedium)
                if (badge != null) {
                    Text(
                        badge,
                        Modifier.padding(start = 8.dp).clip(RoundedCornerShape(50)).background(HibrGradient).padding(horizontal = 10.dp, vertical = 2.dp),
                        color = Color(0xFF17143A),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            Text(sub, color = TextLo, style = MaterialTheme.typography.bodySmall)
        }
        Text(price ?: "—", color = TextHi, style = MaterialTheme.typography.titleMedium)
    }
}
