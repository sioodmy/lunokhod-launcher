package dev.lunokhod.launcher.ui.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf
import dev.lunokhod.launcher.data.HapticIntensity

/**
 * Choreographed tactile haptics engine tailored for Niagara-style scrubbing
 * and Material 3 Expressive spring micro-interactions.
 */
class HapticEngine(
    context: Context,
    @Volatile var intensity: HapticIntensity = HapticIntensity.EXPRESSIVE
) {
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private val hasVibrator: Boolean = vibrator?.hasVibrator() == true
    private val hasAmplitudeControl: Boolean = vibrator?.hasAmplitudeControl() == true

    private val supportsLowTick: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK) == true

    private val supportsTick: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK) == true

    private val supportsClick: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK) == true

    private val supportsQuickRise: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE) == true

    private val supportsThud: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD) == true

    private val scale: Float
        get() = intensity.amplitudeScale

    private fun isEnabled(): Boolean = intensity != HapticIntensity.OFF && hasVibrator

    /** Crisp Swiss-bezel detent as thumb glides across alphabet rail letters. */
    fun alphabetTick(view: View? = null) {
        if (!isEnabled()) return
        val s = scale
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsLowTick) {
            vibrateComposition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.48f * s).coerceIn(0.15f, 1f))
            }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsTick) {
            vibrateComposition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.42f * s).coerceIn(0.15f, 1f))
            }
            return
        }
        if (view != null) {
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
            view.performHapticFeedback(constant)
        } else {
            oneShot(7L, (75 * s).toInt())
        }
    }

    /** Soft magnetic engage when finger first lands on the alphabet wave rail. */
    fun railEnter(view: View? = null) {
        if (!isEnabled()) return
        val s = scale
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsTick) {
            vibrateComposition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.72f * s).coerceIn(0.2f, 1f))
            }
            return
        }
        view?.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.GESTURE_START
            else HapticFeedbackConstants.VIRTUAL_KEY
        ) ?: oneShot(10L, (110 * s).toInt())
    }

    /** Gentle release detent when leaving the alphabet rail. */
    fun railExit(view: View? = null) {
        if (!isEnabled()) return
        val s = scale
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsLowTick) {
            vibrateComposition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.35f * s).coerceIn(0.15f, 1f))
            }
            return
        }
        view?.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.GESTURE_END
            else HapticFeedbackConstants.CLOCK_TICK
        )
    }

    /** Confident mechanical click when launching an app or tapping primary controls. */
    fun appLaunch(view: View? = null) {
        if (!isEnabled()) return
        val s = scale
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsClick) {
            vibrateComposition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.85f * s).coerceIn(0.25f, 1f))
            }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            return
        }
        view?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            ?: oneShot(14L, (150 * s).toInt())
    }

    /** Elastic snap when crossing the swipe-right peek threshold on an app row. */
    fun swipeThreshold(view: View? = null) {
        if (!isEnabled()) return
        val s = scale
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsQuickRise && supportsTick) {
            vibrateComposition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, (0.65f * s).coerceIn(0.2f, 1f))
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.80f * s).coerceIn(0.25f, 1f), 18)
            }
            return
        }
        view?.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
            else HapticFeedbackConstants.LONG_PRESS
        ) ?: oneShot(18L, (170 * s).toInt())
    }

    /** Playful M3 Expressive double-tick when morphing clock shapes or switching clock styles. */
    fun clockMorph() {
        if (!isEnabled()) return
        val s = scale
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsTick) {
            vibrateComposition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.55f * s).coerceIn(0.2f, 1f))
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.90f * s).coerceIn(0.3f, 1f), 32)
            }
            return
        }
        oneShot(12L, (130 * s).toInt())
    }

    /** Micro tick for expressive weight/width/scale sliders. */
    fun sliderTick() {
        if (!isEnabled()) return
        val s = scale
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsLowTick) {
            vibrateComposition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.38f * s).coerceIn(0.12f, 1f))
            }
            return
        }
        oneShot(5L, (65 * s).toInt())
    }

    /** Warm celebratory confirmation (pin favorite, apply icon pack, import font). */
    fun confirm(view: View? = null) {
        if (!isEnabled()) return
        val s = scale
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsQuickRise && supportsClick) {
            vibrateComposition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, (0.55f * s).coerceIn(0.2f, 1f))
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.85f * s).coerceIn(0.25f, 1f), 26)
            }
            return
        }
        view?.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
            else HapticFeedbackConstants.VIRTUAL_KEY
        ) ?: oneShot(16L, (150 * s).toInt())
    }

    /** Soft thud for unpinning, hiding, or cancelling. */
    fun softDismiss() {
        if (!isEnabled()) return
        val s = scale
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsThud) {
            vibrateComposition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, (0.65f * s).coerceIn(0.2f, 1f))
            }
            return
        }
        oneShot(14L, (100 * s).toInt())
    }

    private inline fun vibrateComposition(block: VibrationEffect.Composition.() -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val composition = VibrationEffect.startComposition()
                composition.block()
                vibrator?.vibrate(composition.compose())
            }
        }
    }

    private fun oneShot(durationMs: Long, amplitude: Int) {
        runCatching {
            val amp = if (hasAmplitudeControl) amplitude.coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
            vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amp))
        }
    }
}

val LocalHapticEngine = staticCompositionLocalOf<HapticEngine> {
    error("LocalHapticEngine not provided")
}
