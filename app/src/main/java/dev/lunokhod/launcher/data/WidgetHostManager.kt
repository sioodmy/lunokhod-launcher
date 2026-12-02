package dev.lunokhod.launcher.data

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

@Immutable
data class AvailableWidgetInfo(
    val provider: ComponentName,
    val appLabel: String,
    val widgetLabel: String,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val preview: ImageBitmap?,
    val providerInfo: AppWidgetProviderInfo
)

sealed interface WidgetBindOutcome {
    data class Bound(val appWidgetId: Int, val info: AppWidgetProviderInfo) : WidgetBindOutcome
    data class NeedsBindPermission(
        val appWidgetId: Int,
        val info: AppWidgetProviderInfo,
        val bindIntent: Intent
    ) : WidgetBindOutcome
}

/**
 * Full Android AppWidgetHost controller for Niagara Pro widgets inside Pop-ups & Pop-up Folders.
 * Handles allocation, binding permission intents, configuration activities, live host views, and cleanup.
 */
class WidgetHostManager(private val context: Context) {

    companion object {
        private const val HOST_ID = 0x4C554E4F // "LUNO"
    }

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context, HOST_ID)

    @Volatile
    private var listening = false

    fun startListening() {
        if (!listening) {
            runCatching {
                appWidgetHost.startListening()
                listening = true
            }
        }
    }

    fun stopListening() {
        if (listening) {
            runCatching {
                appWidgetHost.stopListening()
                listening = false
            }
        }
    }

    suspend fun listAvailableWidgets(): List<AvailableWidgetInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val collator = Collator.getInstance(Locale.getDefault())
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)

        val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())
        providers.mapNotNull { info ->
            val provider = info.provider ?: return@mapNotNull null
            val appLabel = runCatching {
                val appInfo = pm.getApplicationInfo(provider.packageName, 0)
                pm.getApplicationLabel(appInfo).toString()
            }.getOrDefault(provider.packageName)

            val widgetLabel = runCatching { info.loadLabel(pm) }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: provider.shortClassName.substringAfterLast('.')

            val previewDrawable = runCatching {
                info.loadPreviewImage(context, 0) ?: info.loadIcon(context, 0)
            }.getOrNull()

            val previewBmp = previewDrawable?.let { d ->
                runCatching {
                    val w = 180
                    val h = 112
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val c = Canvas(bmp)
                    val iw = d.intrinsicWidth.takeIf { it > 0 } ?: w
                    val ih = d.intrinsicHeight.takeIf { it > 0 } ?: h
                    val scale = minOf(w.toFloat() / iw, h.toFloat() / ih)
                    val dw = (iw * scale).toInt().coerceAtLeast(1)
                    val dh = (ih * scale).toInt().coerceAtLeast(1)
                    val left = (w - dw) / 2
                    val top = (h - dh) / 2
                    d.setBounds(left, top, left + dw, top + dh)
                    d.draw(c)
                    bmp.asImageBitmap()
                }.getOrNull()
            }

            AvailableWidgetInfo(
                provider = provider,
                appLabel = appLabel,
                widgetLabel = widgetLabel,
                minWidthDp = (info.minWidth / density).toInt().coerceAtLeast(40),
                minHeightDp = (info.minHeight / density).toInt().coerceAtLeast(40),
                preview = previewBmp,
                providerInfo = info
            )
        }.sortedWith { a, b ->
            val cmp = collator.compare(a.appLabel, b.appLabel)
            if (cmp != 0) cmp else collator.compare(a.widgetLabel, b.widgetLabel)
        }
    }

    fun allocateAndBind(info: AppWidgetProviderInfo): WidgetBindOutcome {
        val widgetId = appWidgetHost.allocateAppWidgetId()
        val allowed = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(widgetId, info.profile, info.provider, null)
        }.getOrDefault(false)

        return if (allowed) {
            WidgetBindOutcome.Bound(widgetId, info)
        } else {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
            }
            WidgetBindOutcome.NeedsBindPermission(widgetId, info, intent)
        }
    }

    fun needsConfiguration(info: AppWidgetProviderInfo): Boolean {
        if (info.configure == null) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val optional = (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) != 0
            if (optional) return false
        }
        return true
    }

    fun deleteWidgetId(appWidgetId: Int) {
        if (appWidgetId >= 0) {
            runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
        }
    }

    fun createHostView(hostContext: Context, spec: PopupWidgetSpec, widthDp: Int, heightDp: Int = spec.heightPreset.heightDp): AppWidgetHostView? {
        val info = runCatching { appWidgetManager.getAppWidgetInfo(spec.appWidgetId) }.getOrNull()
            ?: return null
        return runCatching {
            appWidgetHost.createView(hostContext, spec.appWidgetId, info).apply {
                setAppWidget(spec.appWidgetId, info)
                val opts = Bundle().apply {
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    updateAppWidgetSize(opts, listOf(android.util.SizeF(widthDp.toFloat(), heightDp.toFloat())))
                } else {
                    @Suppress("DEPRECATION")
                    updateAppWidgetSize(opts, widthDp, heightDp, widthDp, heightDp)
                }
            }
        }.getOrNull()
    }
}
