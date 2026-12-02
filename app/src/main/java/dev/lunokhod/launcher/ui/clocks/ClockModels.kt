package dev.lunokhod.launcher.ui.clocks

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import dev.lunokhod.launcher.data.ClockColorTint
import java.time.ZonedDateTime

@Immutable
data class ClockPalette(
    val hourColor: Color,
    val minuteColor: Color,
    val accentColor: Color,
    val primaryTileBg: Color,
    val primaryTileFg: Color,
    val secondaryTileBg: Color,
    val secondaryTileFg: Color,
    val tertiaryTileBg: Color,
    val tertiaryTileFg: Color,
    val dialSurface: Color,
    val dialRim: Color,
    val subtleText: Color
)

@Immutable
data class TimeParts(
    val hourText: String,
    val minuteText: String,
    val secondText: String,
    val amPm: String?,
    val h1: Char,
    val h2: Char,
    val m1: Char,
    val m2: Char,
    val hour24: Int,
    val hour12: Int,
    val minute: Int,
    val second: Int,
    val minuteFraction: Float,
    val hourFraction: Float
)

fun ZonedDateTime.toTimeParts(use24Hour: Boolean): TimeParts {
    val h24 = hour
    val h12Raw = h24 % 12
    val h12 = if (h12Raw == 0) 12 else h12Raw
    val displayHour = if (use24Hour) h24 else h12
    val hStr = displayHour.toString().padStart(2, '0')
    val mStr = minute.toString().padStart(2, '0')
    val sStr = second.toString().padStart(2, '0')
    val amPm = if (use24Hour) null else if (h24 < 12) "AM" else "PM"

    return TimeParts(
        hourText = hStr,
        minuteText = mStr,
        secondText = sStr,
        amPm = amPm,
        h1 = hStr[0],
        h2 = hStr[1],
        m1 = mStr[0],
        m2 = mStr[1],
        hour24 = h24,
        hour12 = h12,
        minute = minute,
        second = second,
        minuteFraction = (second / 60f).coerceIn(0f, 1f),
        hourFraction = ((minute + second / 60f) / 60f).coerceIn(0f, 1f)
    )
}

fun resolveClockPalette(tint: ClockColorTint, cs: ColorScheme): ClockPalette {
    return when (tint) {
        ClockColorTint.WALLPAPER_AUTO -> ClockPalette(
            hourColor = cs.onSurface,
            minuteColor = cs.primary,
            accentColor = cs.tertiary,
            primaryTileBg = cs.primaryContainer.copy(alpha = 0.92f),
            primaryTileFg = cs.onPrimaryContainer,
            secondaryTileBg = cs.secondaryContainer.copy(alpha = 0.92f),
            secondaryTileFg = cs.onSecondaryContainer,
            tertiaryTileBg = cs.tertiaryContainer.copy(alpha = 0.92f),
            tertiaryTileFg = cs.onTertiaryContainer,
            dialSurface = cs.surfaceContainerHigh.copy(alpha = 0.88f),
            dialRim = cs.primary.copy(alpha = 0.35f),
            subtleText = cs.onSurfaceVariant
        )
        ClockColorTint.PRIMARY -> ClockPalette(
            hourColor = cs.primary,
            minuteColor = cs.primaryContainer,
            accentColor = cs.onPrimaryContainer,
            primaryTileBg = cs.primary,
            primaryTileFg = cs.onPrimary,
            secondaryTileBg = cs.primaryContainer,
            secondaryTileFg = cs.onPrimaryContainer,
            tertiaryTileBg = cs.surfaceContainerHighest,
            tertiaryTileFg = cs.primary,
            dialSurface = cs.primaryContainer.copy(alpha = 0.92f),
            dialRim = cs.primary.copy(alpha = 0.5f),
            subtleText = cs.primary.copy(alpha = 0.85f)
        )
        ClockColorTint.TERTIARY -> ClockPalette(
            hourColor = cs.tertiary,
            minuteColor = cs.onSurface,
            accentColor = cs.primary,
            primaryTileBg = cs.tertiaryContainer,
            primaryTileFg = cs.onTertiaryContainer,
            secondaryTileBg = cs.tertiary,
            secondaryTileFg = cs.onTertiary,
            tertiaryTileBg = cs.primaryContainer,
            tertiaryTileFg = cs.onPrimaryContainer,
            dialSurface = cs.tertiaryContainer.copy(alpha = 0.92f),
            dialRim = cs.tertiary.copy(alpha = 0.55f),
            subtleText = cs.tertiary.copy(alpha = 0.88f)
        )
        ClockColorTint.SECONDARY -> ClockPalette(
            hourColor = cs.secondary,
            minuteColor = cs.onSurface.copy(alpha = 0.92f),
            accentColor = cs.primary,
            primaryTileBg = cs.secondaryContainer,
            primaryTileFg = cs.onSecondaryContainer,
            secondaryTileBg = cs.surfaceContainerHighest,
            secondaryTileFg = cs.onSurface,
            tertiaryTileBg = cs.primaryContainer,
            tertiaryTileFg = cs.onPrimaryContainer,
            dialSurface = cs.secondaryContainer.copy(alpha = 0.90f),
            dialRim = cs.secondary.copy(alpha = 0.45f),
            subtleText = cs.onSurfaceVariant
        )
        ClockColorTint.DUO_TONE -> ClockPalette(
            hourColor = cs.primary,
            minuteColor = cs.tertiary,
            accentColor = cs.secondary,
            primaryTileBg = cs.primaryContainer.copy(alpha = 0.94f),
            primaryTileFg = cs.onPrimaryContainer,
            secondaryTileBg = cs.primary,
            secondaryTileFg = cs.onPrimary,
            tertiaryTileBg = cs.tertiaryContainer.copy(alpha = 0.94f),
            tertiaryTileFg = cs.onTertiaryContainer,
            dialSurface = cs.surfaceContainerHigh.copy(alpha = 0.90f),
            dialRim = cs.tertiary.copy(alpha = 0.42f),
            subtleText = cs.onSurface.copy(alpha = 0.82f)
        )
        ClockColorTint.HIGH_CONTRAST -> ClockPalette(
            hourColor = Color.White,
            minuteColor = Color.White.copy(alpha = 0.88f),
            accentColor = cs.primary,
            primaryTileBg = Color(0xE6151518),
            primaryTileFg = Color.White,
            secondaryTileBg = Color(0xF2FFFFFF),
            secondaryTileFg = Color(0xFF111114),
            tertiaryTileBg = Color(0xCC242429),
            tertiaryTileFg = Color.White,
            dialSurface = Color(0xD9141417),
            dialRim = Color.White.copy(alpha = 0.35f),
            subtleText = Color.White.copy(alpha = 0.80f)
        )
    }
}
