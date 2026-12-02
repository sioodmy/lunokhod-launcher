package dev.lunokhod.launcher.data

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
data class SystemStatus(
    val now: ZonedDateTime = ZonedDateTime.now(),
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val nextAlarmLabel: String? = null
) {
    val formattedDate: String
        get() {
            val locale = Locale.getDefault()
            val pattern = DateTimeFormatter.ofPattern("EEE, d MMM", locale)
            return now.format(pattern).replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(locale) else it.toString()
            }
        }

    val dayOfWeekFull: String
        get() {
            val locale = Locale.getDefault()
            return now.format(DateTimeFormatter.ofPattern("EEEE", locale)).replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(locale) else it.toString()
            }
        }

    val dayAndMonthShort: String
        get() {
            val locale = Locale.getDefault()
            return now.format(DateTimeFormatter.ofPattern("d MMM", locale))
        }
}

class SystemStatusProvider(private val context: Context) {

    fun observeStatus(highFrequency: Boolean): Flow<SystemStatus> = flow {
        while (true) {
            emit(snapshot())
            val nowMs = System.currentTimeMillis()
            val sleepMs = if (highFrequency) {
                (1000L - (nowMs % 1000L)).coerceIn(80L, 1000L)
            } else {
                (60_000L - (nowMs % 60_000L)).coerceIn(250L, 60_000L)
            }
            delay(sleepMs)
        }
    }

    fun snapshot(): SystemStatus {
        val now = ZonedDateTime.now()
        val (pct, charging) = readBattery()
        val alarm = readNextAlarm()
        return SystemStatus(
            now = now,
            batteryPercent = pct,
            isCharging = charging,
            nextAlarmLabel = alarm
        )
    }

    private fun readBattery(): Pair<Int, Boolean> {
        return runCatching {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            pct to charging
        }.getOrDefault(100 to false)
    }

    private fun readNextAlarm(): String? {
        return runCatching {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
            val info = alarmManager.nextAlarmClock ?: return null
            val trigger = Instant.ofEpochMilli(info.triggerTime).atZone(ZoneId.systemDefault())
            trigger.format(DateTimeFormatter.ofPattern("EEE HH:mm", Locale.getDefault()))
        }.getOrNull()
    }
}

/**
 * Helper to expand the Android system notification shade via StatusBarManager reflection
 * (standard launcher pattern, fails gracefully without crashing if restricted).
 */
fun expandNotificationShade(context: Context): Boolean {
    return runCatching {
        val statusBarService = context.getSystemService("statusbar") ?: return false
        val statusBarManager = Class.forName("android.app.StatusBarManager")
        val expand = statusBarManager.getMethod("expandNotificationsPanel")
        expand.invoke(statusBarService)
        true
    }.getOrDefault(false)
}
