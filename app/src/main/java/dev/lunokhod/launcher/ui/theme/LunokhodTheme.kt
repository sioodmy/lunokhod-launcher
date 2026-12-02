package dev.lunokhod.launcher.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.lunokhod.launcher.data.LauncherPalette
import dev.lunokhod.launcher.data.ThemeConfig
import dev.lunokhod.launcher.data.ThemeMode

private val LunarTerracottaDark = darkColorScheme(
    primary = Color(0xFFFFB598),
    onPrimary = Color(0xFF551F09),
    primaryContainer = Color(0xFF74341B),
    onPrimaryContainer = Color(0xFFFFDBCC),
    secondary = Color(0xFFE7BDB0),
    onSecondary = Color(0xFF442A21),
    secondaryContainer = Color(0xFF5D4036),
    onSecondaryContainer = Color(0xFFFFDBCC),
    tertiary = Color(0xFFD6C78E),
    onTertiary = Color(0xFF393006),
    tertiaryContainer = Color(0xFF51461B),
    onTertiaryContainer = Color(0xFFF3E3A7),
    background = Color(0xFF181210),
    onBackground = Color(0xFFEDE0DC),
    surface = Color(0xFF181210),
    onSurface = Color(0xFFEDE0DC),
    surfaceVariant = Color(0xFF52433E),
    onSurfaceVariant = Color(0xFFD8C2BA),
    surfaceContainerLowest = Color(0xFF130D0B),
    surfaceContainerLow = Color(0xFF211A18),
    surfaceContainer = Color(0xFF251E1C),
    surfaceContainerHigh = Color(0xFF302826),
    surfaceContainerHighest = Color(0xFF3B3330),
    outline = Color(0xFFA08D86),
    outlineVariant = Color(0xFF52433E)
)

private val LunarTerracottaLight = lightColorScheme(
    primary = Color(0xFF914A2F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBCC),
    onPrimaryContainer = Color(0xFF370E00),
    secondary = Color(0xFF77574C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBCC),
    onSecondaryContainer = Color(0xFF2C160D),
    tertiary = Color(0xFF6A5E2F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF3E3A7),
    onTertiaryContainer = Color(0xFF221B00),
    background = Color(0xFFFFF8F6),
    onBackground = Color(0xFF231916),
    surface = Color(0xFFFFF8F6),
    onSurface = Color(0xFF231916),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF0EC),
    surfaceContainer = Color(0xFFFCEAE4),
    surfaceContainerHigh = Color(0xFFF6E4DF),
    surfaceContainerHighest = Color(0xFFF0DFD9),
    outline = Color(0xFF85736C),
    outlineVariant = Color(0xFFD8C2BA)
)

private val CosmicIndigoDark = darkColorScheme(
    primary = Color(0xFFBAC3FF),
    onPrimary = Color(0xFF1B2769),
    primaryContainer = Color(0xFF344082),
    onPrimaryContainer = Color(0xFFDEE1FF),
    secondary = Color(0xFFC3C5DD),
    onSecondary = Color(0xFF2D2F42),
    secondaryContainer = Color(0xFF434659),
    onSecondaryContainer = Color(0xFFE0E1F9),
    tertiary = Color(0xFFE9B9D4),
    onTertiary = Color(0xFF46263B),
    tertiaryContainer = Color(0xFF5F3C52),
    onTertiaryContainer = Color(0xFFFFD8EC),
    background = Color(0xFF12131B),
    onBackground = Color(0xFFE3E1EC),
    surface = Color(0xFF12131B),
    onSurface = Color(0xFFE3E1EC),
    surfaceContainerLowest = Color(0xFF0D0E16),
    surfaceContainerLow = Color(0xFF1B1C24),
    surfaceContainer = Color(0xFF1F2029),
    surfaceContainerHigh = Color(0xFF292A33),
    surfaceContainerHighest = Color(0xFF34353F),
    outline = Color(0xFF90909F),
    outlineVariant = Color(0xFF454654)
)

private val CosmicIndigoLight = lightColorScheme(
    primary = Color(0xFF4C579C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDEE1FF),
    onPrimaryContainer = Color(0xFF031256),
    secondary = Color(0xFF5B5D72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E1F9),
    onSecondaryContainer = Color(0xFF181A2C),
    tertiary = Color(0xFF79536A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD8EC),
    onTertiaryContainer = Color(0xFF2E1125),
    background = Color(0xFFFBF8FF),
    onBackground = Color(0xFF1B1B23),
    surface = Color(0xFFFBF8FF),
    onSurface = Color(0xFF1B1B23),
    surfaceContainerLow = Color(0xFFF4F2FA),
    surfaceContainer = Color(0xFFEEECF5),
    surfaceContainerHigh = Color(0xFFE8E7F0),
    surfaceContainerHighest = Color(0xFFE2E1EA)
)

private val SageMeadowDark = darkColorScheme(
    primary = Color(0xFFA0D4A8),
    onPrimary = Color(0xFF08391B),
    primaryContainer = Color(0xFF215030),
    onPrimaryContainer = Color(0xFFBBF1C3),
    secondary = Color(0xFFB9CCB9),
    onSecondary = Color(0xFF253427),
    secondaryContainer = Color(0xFF3B4B3D),
    onSecondaryContainer = Color(0xFFD5E8D5),
    tertiary = Color(0xFFA2CED9),
    onTertiary = Color(0xFF01363F),
    tertiaryContainer = Color(0xFF204D57),
    onTertiaryContainer = Color(0xFFBEEAF6),
    background = Color(0xFF101511),
    onBackground = Color(0xFFE0E4DE),
    surface = Color(0xFF101511),
    onSurface = Color(0xFFE0E4DE),
    surfaceContainerLowest = Color(0xFF0B0F0C),
    surfaceContainerLow = Color(0xFF181D19),
    surfaceContainer = Color(0xFF1C211D),
    surfaceContainerHigh = Color(0xFF272C27),
    surfaceContainerHighest = Color(0xFF323732),
    outline = Color(0xFF8B938A),
    outlineVariant = Color(0xFF414941)
)

private val SageMeadowLight = lightColorScheme(
    primary = Color(0xFF396946),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBBF1C3),
    onPrimaryContainer = Color(0xFF00210C),
    secondary = Color(0xFF526353),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD5E8D5),
    onSecondaryContainer = Color(0xFF101F13),
    tertiary = Color(0xFF39656F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBEEAF6),
    onTertiaryContainer = Color(0xFF001F25),
    background = Color(0xFFF7FBF3),
    onBackground = Color(0xFF181D18),
    surface = Color(0xFFF7FBF3),
    onSurface = Color(0xFF181D18),
    surfaceContainerLow = Color(0xFFF1F5ED),
    surfaceContainer = Color(0xFFEBEFE7),
    surfaceContainerHigh = Color(0xFFE5E9E2),
    surfaceContainerHighest = Color(0xFFE0E4DC)
)

private val RoseQuartzDark = darkColorScheme(
    primary = Color(0xFFFFB0C8),
    onPrimary = Color(0xFF571B32),
    primaryContainer = Color(0xFF723249),
    onPrimaryContainer = Color(0xFFFFD9E3),
    secondary = Color(0xFFE3BDC6),
    onSecondary = Color(0xFF422931),
    secondaryContainer = Color(0xFF5A3F47),
    onSecondaryContainer = Color(0xFFFFD9E3),
    tertiary = Color(0xFFEFBD94),
    onTertiary = Color(0xFF48290C),
    tertiaryContainer = Color(0xFF623F20),
    onTertiaryContainer = Color(0xFFFFDCC1),
    background = Color(0xFF191114),
    onBackground = Color(0xFFEFDFE3),
    surface = Color(0xFF191114),
    onSurface = Color(0xFFEFDFE3),
    surfaceContainerLowest = Color(0xFF140C0F),
    surfaceContainerLow = Color(0xFF22191C),
    surfaceContainer = Color(0xFF261D20),
    surfaceContainerHigh = Color(0xFF31282B),
    surfaceContainerHighest = Color(0xFF3C3235),
    outline = Color(0xFF9F8C91),
    outlineVariant = Color(0xFF514347)
)

private val RoseQuartzLight = lightColorScheme(
    primary = Color(0xFF8F4960),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9E3),
    onPrimaryContainer = Color(0xFF3B071D),
    secondary = Color(0xFF74565F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD9E3),
    onSecondaryContainer = Color(0xFF2B151C),
    tertiary = Color(0xFF7C5635),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCC1),
    onTertiaryContainer = Color(0xFF2E1500),
    background = Color(0xFFFFF8F8),
    onBackground = Color(0xFF22191C),
    surface = Color(0xFFFFF8F8),
    onSurface = Color(0xFF22191C),
    surfaceContainerLow = Color(0xFFFFF0F2),
    surfaceContainer = Color(0xFFFAEAEF),
    surfaceContainerHigh = Color(0xFFF4E4E9),
    surfaceContainerHighest = Color(0xFFEFDFE3)
)

private val ObsidianMonoDark = darkColorScheme(
    primary = Color(0xFFE6E6E6),
    onPrimary = Color(0xFF1B1B1B),
    primaryContainer = Color(0xFF3B3B3B),
    onPrimaryContainer = Color(0xFFF5F5F5),
    secondary = Color(0xFFC8C8C8),
    onSecondary = Color(0xFF262626),
    secondaryContainer = Color(0xFF343434),
    onSecondaryContainer = Color(0xFFEAEAEA),
    tertiary = Color(0xFFB3B3B3),
    onTertiary = Color(0xFF1F1F1F),
    tertiaryContainer = Color(0xFF444444),
    onTertiaryContainer = Color(0xFFF0F0F0),
    background = Color(0xFF111111),
    onBackground = Color(0xFFEDEDED),
    surface = Color(0xFF111111),
    onSurface = Color(0xFFEDEDED),
    surfaceContainerLowest = Color(0xFF0A0A0A),
    surfaceContainerLow = Color(0xFF191919),
    surfaceContainer = Color(0xFF1F1F1F),
    surfaceContainerHigh = Color(0xFF292929),
    surfaceContainerHighest = Color(0xFF353535),
    outline = Color(0xFF8C8C8C),
    outlineVariant = Color(0xFF424242)
)

private val ObsidianMonoLight = lightColorScheme(
    primary = Color(0xFF202020),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE2E2E2),
    onPrimaryContainer = Color(0xFF111111),
    secondary = Color(0xFF4A4A4A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEAEAEA),
    onSecondaryContainer = Color(0xFF1B1B1B),
    tertiary = Color(0xFF636363),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDCDCDC),
    onTertiaryContainer = Color(0xFF1A1A1A),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF191919),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF191919),
    surfaceContainerLow = Color(0xFFF3F3F3),
    surfaceContainer = Color(0xFFEDEDED),
    surfaceContainerHigh = Color(0xFFE7E7E7),
    surfaceContainerHighest = Color(0xFFE0E0E0)
)

fun buildExpressiveTypography(fontFamily: FontFamily): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-1.2).sp
    ),
    displayMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.8).sp
    ),
    displaySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.35.sp
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.45.sp
    )
)

@Composable
fun resolveColorScheme(themeConfig: ThemeConfig): ColorScheme {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeConfig.mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val context = LocalContext.current

    return when (themeConfig.palette) {
        LauncherPalette.DYNAMIC_WALLPAPER -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (useDark) LunarTerracottaDark else LunarTerracottaLight
            }
        }
        LauncherPalette.LUNAR_TERRACOTTA -> if (useDark) LunarTerracottaDark else LunarTerracottaLight
        LauncherPalette.COSMIC_INDIGO -> if (useDark) CosmicIndigoDark else CosmicIndigoLight
        LauncherPalette.SAGE_MEADOW -> if (useDark) SageMeadowDark else SageMeadowLight
        LauncherPalette.ROSE_QUARTZ -> if (useDark) RoseQuartzDark else RoseQuartzLight
        LauncherPalette.OBSIDIAN_MONO -> if (useDark) ObsidianMonoDark else ObsidianMonoLight
    }
}

@Composable
fun LunokhodTheme(
    themeConfig: ThemeConfig,
    uiFontFamily: FontFamily,
    content: @Composable () -> Unit
) {
    val colorScheme = resolveColorScheme(themeConfig)
    val typography = remember(uiFontFamily) { buildExpressiveTypography(uiFontFamily) }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = typography,
        content = content
    )
}
