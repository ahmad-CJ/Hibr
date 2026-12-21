package com.hibr.design.ui.onboarding

import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hibr.design.R
import com.hibr.design.data.Lang
import com.hibr.design.ui.findActivity
import com.hibr.design.ui.theme.HibrGradient
import com.hibr.design.ui.theme.Ink0
import com.hibr.design.ui.theme.Ink2
import com.hibr.design.ui.theme.TextHi
import com.hibr.design.ui.theme.TextLo
import com.hibr.design.ui.theme.Violet
import kotlinx.coroutines.launch

private class Page(val icon: ImageVector, val title: Int, val body: Int)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val pages = listOf(
        Page(Icons.Rounded.AutoAwesome, R.string.ob1_title, R.string.ob1_body),
        Page(Icons.Rounded.Category, R.string.ob2_title, R.string.ob2_body),
        Page(Icons.Rounded.Movie, R.string.ob3_title, R.string.ob3_body),
    )
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val current = Lang.get(ctx)

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF2A1F6B), Ink0, Ink0)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDone) { Text(stringResource(R.string.skip), color = TextLo) }
            }
            HorizontalPager(pager, Modifier.weight(1f)) { i ->
                val p = pages[i]
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.size(132.dp).clip(CircleShape).background(HibrGradient),
                        contentAlignment = Alignment.Center,
                    ) { Icon(p.icon, null, tint = Color(0xFF17143A), modifier = Modifier.size(70.dp)) }
                    Text(
                        stringResource(p.title), Modifier.padding(top = 32.dp), color = TextHi,
                        style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center,
                    )
                    Text(
                        stringResource(p.body), Modifier.padding(top = 14.dp), color = TextLo,
                        style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                    )
                    if (i == 0) {
                        Text(
                            stringResource(R.string.language), Modifier.padding(top = 28.dp),
                            color = TextLo, style = MaterialTheme.typography.labelMedium,
                        )
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LangChip(stringResource(R.string.lang_system), current == "system") { switchLang(ctx, "system") }
                            LangChip("العربية", current == "ar") { switchLang(ctx, "ar") }
                            LangChip("English", current == "en") { switchLang(ctx, "en") }
                        }
                    }
                }
            }
            Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in pages.indices) {
                    Box(
                        Modifier.size(if (pager.currentPage == i) 22.dp else 8.dp, 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (pager.currentPage == i) Violet else Ink2)
                    )
                }
            }
            Box(
                Modifier
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(HibrGradient)
                    .clickable {
                        if (pager.currentPage == pages.size - 1) onDone()
                        else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    }
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(if (pager.currentPage == pages.size - 1) R.string.get_started else R.string.next),
                    color = Color(0xFF17143A), style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

private fun switchLang(ctx: android.content.Context, code: String) {
    if (Lang.get(ctx) == code) return
    Lang.save(ctx, code)
    ctx.findActivity()?.recreate()
}

@Composable
private fun LangChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Violet else Ink2)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) { Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge) }
}
