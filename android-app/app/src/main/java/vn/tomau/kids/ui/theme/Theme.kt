package vn.tomau.kids.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import vn.tomau.kids.R

object KidColors {
    val PaperCream = Color(0xFFFFF8EC)
    val CardWhite = Color(0xFFFFFFFF)
    val InkSlate = Color(0xFF2C3E50)
    val MutedInk = Color(0xFF5D6D7E)
    val Coral = Color(0xFFFF5A5F)
    val Sunny = Color(0xFFFFB703)
    val Teal = Color(0xFF1CC5B7)
    val Sky = Color(0xFF3F8CFF)
    val Grape = Color(0xFF8E5FF5)
    val Leaf = Color(0xFF28B463)
    val SoftPeach = Color(0xFFFFE9D2)
    val SoftMint = Color(0xFFDDF7F3)
    val SoftLavender = Color(0xFFEDE6FF)
    val SoftYellow = Color(0xFFFFF2C2)
}

val NunitoFamily = FontFamily(
    Font(R.font.nunito_medium, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold)
)

val BalooFamily = FontFamily(
    Font(R.font.baloo_bold, FontWeight.Bold),
    Font(R.font.baloo_extrabold, FontWeight.ExtraBold)
)

private val LightColorScheme = lightColorScheme(
    primary = KidColors.Coral,
    onPrimary = Color.White,
    secondary = KidColors.Teal,
    onSecondary = Color.White,
    tertiary = KidColors.Sunny,
    onTertiary = KidColors.InkSlate,
    background = KidColors.PaperCream,
    onBackground = KidColors.InkSlate,
    surface = KidColors.CardWhite,
    onSurface = KidColors.InkSlate,
    surfaceVariant = KidColors.SoftPeach,
    onSurfaceVariant = KidColors.InkSlate
)

private val KidTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = BalooFamily,
        fontSize = 30.sp,
        fontWeight = FontWeight.ExtraBold,
        lineHeight = 36.sp,
        color = KidColors.InkSlate
    ),
    headlineMedium = TextStyle(
        fontFamily = BalooFamily,
        fontSize = 24.sp,
        fontWeight = FontWeight.ExtraBold,
        lineHeight = 30.sp,
        color = KidColors.InkSlate
    ),
    titleLarge = TextStyle(
        fontFamily = BalooFamily,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 26.sp,
        color = KidColors.InkSlate
    ),
    titleMedium = TextStyle(
        fontFamily = NunitoFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.ExtraBold,
        lineHeight = 22.sp,
        color = KidColors.InkSlate
    ),
    bodyLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 22.sp,
        color = KidColors.InkSlate
    ),
    bodyMedium = TextStyle(
        fontFamily = NunitoFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 21.sp,
        color = KidColors.MutedInk
    ),
    labelLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontSize = 15.sp,
        fontWeight = FontWeight.ExtraBold,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = NunitoFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 16.sp
    )
)

@Composable
fun BeTapToTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = KidTypography
    ) {
        ProvideTextStyle(
            value = TextStyle(fontFamily = NunitoFamily),
            content = content
        )
    }
}
