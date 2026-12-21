package com.hibr.design.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.hibr.design.R

val Ink0 = Color(0xFF0E0B1F)
val Ink1 = Color(0xFF17143A)
val Ink2 = Color(0xFF221E52)
val Violet = Color(0xFF7B5CFF)
val Rose = Color(0xFFFF4F9A)
val Gold = Color(0xFFFFC857)
val TextHi = Color(0xFFF3F1FF)
val TextLo = Color(0xFF9B96C9)

val HibrGradient = Brush.linearGradient(listOf(Violet, Rose, Gold))
val HibrGradientSoft = Brush.linearGradient(listOf(Violet, Rose))

val Tajawal = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold),
    Font(R.font.tajawal_extrabold, FontWeight.ExtraBold),
)

private val base = Typography()
private val HibrTypography = Typography(
    headlineLarge = base.headlineLarge.copy(fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold),
    headlineMedium = base.headlineMedium.copy(fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold),
    headlineSmall = base.headlineSmall.copy(fontFamily = Tajawal, fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontFamily = Tajawal, fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontFamily = Tajawal, fontWeight = FontWeight.Bold),
    titleSmall = base.titleSmall.copy(fontFamily = Tajawal, fontWeight = FontWeight.Medium),
    bodyLarge = base.bodyLarge.copy(fontFamily = Tajawal),
    bodyMedium = base.bodyMedium.copy(fontFamily = Tajawal),
    bodySmall = base.bodySmall.copy(fontFamily = Tajawal),
    labelLarge = base.labelLarge.copy(fontFamily = Tajawal, fontWeight = FontWeight.Bold),
    labelMedium = base.labelMedium.copy(fontFamily = Tajawal, fontWeight = FontWeight.Medium),
    labelSmall = base.labelSmall.copy(fontFamily = Tajawal, fontWeight = FontWeight.Medium),
)

private val Scheme = darkColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    secondary = Rose,
    tertiary = Gold,
    background = Ink0,
    onBackground = TextHi,
    surface = Ink1,
    onSurface = TextHi,
    surfaceVariant = Ink2,
    onSurfaceVariant = TextLo,
    outline = Color(0x33FFFFFF),
)

@Composable
fun HibrTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = HibrTypography) {
        // لون محتوى افتراضي فاتح: يمنع ظهور نصوص سوداء على الخلفية الداكنة
        Surface(color = Ink0, contentColor = TextHi, content = content)
    }
}
