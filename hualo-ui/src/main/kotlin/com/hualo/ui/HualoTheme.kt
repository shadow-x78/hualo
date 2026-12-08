package com.hualo.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

private val HualoDark = darkColorScheme(
    primary = Color(0xFF56E0B0),
    onPrimary = Color(0xFF052019),
    primaryContainer = Color(0xFF0E3A2D),
    onPrimaryContainer = Color(0xFFB9F5DF),
    secondary = Color(0xFF9BD8C3),
    onSecondary = Color(0xFF082019),
    onSecondaryContainer = Color(0xFFCBEFE2),
    tertiary = Color(0xFFA8C8FF),
    onTertiary = Color(0xFF062039),
    background = Color(0xFF06100D),
    onBackground = Color(0xFFE6F2EC),
    surface = Color(0xFF0B1612),
    surfaceContainerLow = Color(0xFF101D18),
    onSurface = Color(0xFFE6F2EC),
    surfaceVariant = Color(0xFF101D18),
    onSurfaceVariant = Color(0xFFA6BBB1),
    secondaryContainer = Color(0xFF1A3A30),
    outline = Color(0xFF41564F),
    outlineVariant = Color(0xFF263833),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val HualoLight = lightColorScheme(
    primary = Color(0xFF006B52),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF8CF8D3),
    onPrimaryContainer = Color(0xFF002018),
    secondary = Color(0xFF4B635B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE8DF),
    onSecondaryContainer = Color(0xFF07201A),
    background = Color(0xFFF5FBF7),
    onBackground = Color(0xFF171D1B),
    surface = Color(0xFFF5FBF7),
    onSurface = Color(0xFF171D1B),
    surfaceVariant = Color(0xFFDCE5E0),
    onSurfaceVariant = Color(0xFF404944),
    outline = Color(0xFF707974),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF)
)

private val HualoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    largeIncreased = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
    extraLargeIncreased = RoundedCornerShape(36.dp),
    extraExtraLarge = RoundedCornerShape(40.dp)
)

private val HualoType = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HualoExpressiveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) HualoDark else HualoLight,
        typography = HualoType,
        shapes = HualoShapes,
        motionScheme = MotionScheme.expressive(),
        content = content
    )
}
