package com.hualo.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.View
import android.view.WindowInsetsController
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class HualoColors(
    val background: Color,
    val surface: Color,
    val card: Color,
    val tile: Color,
    val surfaceVariant: Color,
    val divider: Color,
    val outline: Color,
    val primary: Color,
    val onPrimary: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val error: Color,
    val successContainer: Color,
    val successDot: Color,
    val successLabel: Color,
    val warningContainer: Color,
    val warningDot: Color,
    val warningLabel: Color,
    val infoContainer: Color,
    val infoDot: Color,
    val infoLabel: Color,
    val neutralContainer: Color,
    val neutralDot: Color,
    val neutralLabel: Color,
    val tonal: Color,
    val onTonal: Color,
    val switchTrackOff: Color,
    val switchTrackOn: Color,
    val switchThumbOff: Color,
    val switchThumbOn: Color,
    val switchBorder: Color,
    val dialog: Color,
    val dialogScrim: Color,
    val navBar: Color
)

private val HualoLight = HualoColors(
    background = Color(0xFFF5FAF7),
    surface = Color(0xFFFFFFFF),
    card = Color(0xFFEDF6F1),
    tile = Color(0xFFE5F1EA),
    surfaceVariant = Color(0xFFD9EBE1),
    divider = Color(0xFFC0D5CB),
    outline = Color(0xFF6B8077),
    primary = Color(0xFF006B52),
    onPrimary = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0C1D17),
    onSurfaceVariant = Color(0xFF43564E),
    error = Color(0xFFB3261E),
    successContainer = Color(0xFF9CF7D9),
    successDot = Color(0xFF006B52),
    successLabel = Color(0xFF002018),
    warningContainer = Color(0xFFF6E3A1),
    warningDot = Color(0xFF7A5900),
    warningLabel = Color(0xFF2A1E00),
    infoContainer = Color(0xFFD6E3FF),
    infoDot = Color(0xFF24507A),
    infoLabel = Color(0xFF0A1C33),
    neutralContainer = Color(0xFFD3E7DC),
    neutralDot = Color(0xFF6B8077),
    neutralLabel = Color(0xFF43564E),
    tonal = Color(0xFFCDE8DF),
    onTonal = Color(0xFF07201A),
    switchTrackOff = Color(0xFFD3E7DC),
    switchTrackOn = Color(0xFF006B52),
    switchThumbOff = Color(0xFF43564E),
    switchThumbOn = Color(0xFFFFFFFF),
    switchBorder = Color(0xFF6B8077),
    dialog = Color(0xFFDCECE4),
    dialogScrim = Color(0x52000000),
    navBar = Color(0xFF06100D)
)

private val HualoDark = HualoColors(
    background = Color(0xFF06100D),
    surface = Color(0xFF0B1612),
    card = Color(0xFF101D18),
    tile = Color(0xFF14241E),
    surfaceVariant = Color(0xFF17332B),
    divider = Color(0xFF2C4038),
    outline = Color(0xFF6A8177),
    primary = Color(0xFF56E0B0),
    onPrimary = Color(0xFF042018),
    onSurface = Color(0xFFE6F2EC),
    onSurfaceVariant = Color(0xFFA6BBB1),
    error = Color(0xFFFFB4AB),
    successContainer = Color(0xFF0E3A2D),
    successDot = Color(0xFF56E0B0),
    successLabel = Color(0xFFB9F5DF),
    warningContainer = Color(0xFF3A2E0A),
    warningDot = Color(0xFFF2C14E),
    warningLabel = Color(0xFFF6D98A),
    infoContainer = Color(0xFF10263F),
    infoDot = Color(0xFFA8C8FF),
    infoLabel = Color(0xFFD6E3FF),
    neutralContainer = Color(0xFF20362D),
    neutralDot = Color(0xFF6A8177),
    neutralLabel = Color(0xFFA6BBB1),
    tonal = Color(0xFF1A3A30),
    onTonal = Color(0xFFCBEFE2),
    switchTrackOff = Color(0xFF20362D),
    switchTrackOn = Color(0xFF56E0B0),
    switchThumbOff = Color(0xFFA6BBB1),
    switchThumbOn = Color(0xFF042018),
    switchBorder = Color(0xFF6A8177),
    dialog = Color(0xFF192C25),
    dialogScrim = Color(0x66000000),
    navBar = Color(0xFF06100D)
)

val LocalHualoColors = staticCompositionLocalOf { HualoLight }

fun hualoColors(darkTheme: Boolean): HualoColors = if (darkTheme) HualoDark else HualoLight

val HualoFont = FontFamily(
    Font(R.font.roboto_regular, weight = FontWeight.Normal),
    Font(R.font.roboto_medium, weight = FontWeight.Medium),
    Font(R.font.roboto_semibold, weight = FontWeight.SemiBold)
)

val HualoMonoFont = FontFamily(
    Font(R.font.noto_sans_mono_regular, weight = FontWeight.Normal)
)

private fun hualoStyle(
    size: Float,
    line: Float,
    weight: FontWeight,
    family: FontFamily = HualoFont
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = 0.sp
)

object HualoText {
    val display = hualoStyle(40f, 48f, FontWeight.SemiBold)
    val hero = hualoStyle(24f, 30f, FontWeight.SemiBold)
    val dialogTitle = hualoStyle(20f, 26f, FontWeight.SemiBold)
    val section = hualoStyle(18f, 24f, FontWeight.SemiBold)
    val appBar = hualoStyle(18f, 24f, FontWeight.SemiBold)
    val rowTitle = hualoStyle(14f, 20f, FontWeight.Medium)
    val body = hualoStyle(14f, 20f, FontWeight.Normal)
    val notificationBody = hualoStyle(13f, 18f, FontWeight.Normal)
    val meta = hualoStyle(12f, 16f, FontWeight.Normal)
    val label = hualoStyle(12f, 16f, FontWeight.Medium)
    val button = hualoStyle(14f, 20f, FontWeight.Medium)
    val mono = hualoStyle(12f, 16f, FontWeight.Normal, HualoMonoFont)
}

private val HualoShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp)
)

private val HualoType = Typography(
    displayLarge = HualoText.display,
    displayMedium = HualoText.display,
    displaySmall = HualoText.display,
    headlineLarge = HualoText.hero,
    headlineMedium = HualoText.hero,
    headlineSmall = HualoText.dialogTitle,
    titleLarge = HualoText.dialogTitle,
    titleMedium = HualoText.section,
    titleSmall = HualoText.button,
    bodyLarge = HualoText.body,
    bodyMedium = HualoText.body,
    bodySmall = HualoText.meta,
    labelLarge = HualoText.button,
    labelMedium = HualoText.label,
    labelSmall = HualoText.meta
)

private fun MaterialColorScheme(colors: HualoColors, dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        primaryContainer = colors.successContainer,
        onPrimaryContainer = colors.successLabel,
        secondary = colors.onSurfaceVariant,
        onSecondary = colors.background,
        secondaryContainer = colors.tonal,
        onSecondaryContainer = colors.onTonal,
        tertiary = colors.infoDot,
        onTertiary = colors.background,
        background = colors.background,
        onBackground = colors.onSurface,
        surface = colors.surface,
        onSurface = colors.onSurface,
        surfaceVariant = colors.surfaceVariant,
        onSurfaceVariant = colors.onSurfaceVariant,
        surfaceContainerLow = colors.card,
        surfaceContainer = colors.card,
        outline = colors.outline,
        outlineVariant = colors.divider,
        error = colors.error,
        onError = colors.background
    )
} else {
    lightColorScheme(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        primaryContainer = colors.successContainer,
        onPrimaryContainer = colors.successLabel,
        secondary = colors.onSurfaceVariant,
        onSecondary = colors.onPrimary,
        secondaryContainer = colors.tonal,
        onSecondaryContainer = colors.onTonal,
        tertiary = colors.infoDot,
        onTertiary = colors.onPrimary,
        background = colors.background,
        onBackground = colors.onSurface,
        surface = colors.surface,
        onSurface = colors.onSurface,
        surfaceVariant = colors.surfaceVariant,
        onSurfaceVariant = colors.onSurfaceVariant,
        surfaceContainerLow = colors.card,
        surfaceContainer = colors.card,
        outline = colors.outline,
        outlineVariant = colors.divider,
        error = colors.error,
        onError = colors.onPrimary
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HualoExpressiveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = hualoColors(darkTheme)
    HualoSystemBars(darkTheme)
    androidx.compose.runtime.CompositionLocalProvider(LocalHualoColors provides colors) {
        MaterialTheme(
            colorScheme = MaterialColorScheme(colors, darkTheme),
            typography = HualoType,
            shapes = HualoShapes,
            motionScheme = MotionScheme.expressive(),
            content = content
        )
    }
}

@Composable
private fun HualoSystemBars(darkTheme: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = view.context.findActivity()?.window ?: return@SideEffect
        val colors = hualoColors(darkTheme)
        window.statusBarColor = colors.background.toArgb()
        window.navigationBarColor = colors.navBar.toArgb()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val controller = window.insetsController ?: return@SideEffect
            val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
            controller.setSystemBarsAppearance(
                if (darkTheme) 0 else WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,
                mask
            )
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (darkTheme) {
                window.decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
            } else {
                window.decorView.systemUiVisibility or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
