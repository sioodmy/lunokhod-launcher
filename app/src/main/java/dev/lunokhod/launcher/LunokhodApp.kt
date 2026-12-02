package dev.lunokhod.launcher

import android.app.Application
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.FontManager
import dev.lunokhod.launcher.data.IconPackManager
import dev.lunokhod.launcher.data.LauncherPreferences
import dev.lunokhod.launcher.data.SystemStatusProvider
import dev.lunokhod.launcher.data.WidgetHostManager

class LunokhodApp : Application() {
    lateinit var preferences: LauncherPreferences
        private set
    lateinit var appRepository: AppRepository
        private set
    lateinit var iconPackManager: IconPackManager
        private set
    lateinit var fontManager: FontManager
        private set
    lateinit var systemStatusProvider: SystemStatusProvider
        private set
    lateinit var widgetHostManager: WidgetHostManager
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = LauncherPreferences(this)
        appRepository = AppRepository(this)
        iconPackManager = IconPackManager(this)
        fontManager = FontManager(this)
        systemStatusProvider = SystemStatusProvider(this)
        widgetHostManager = WidgetHostManager(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            iconPackManager.clearCache()
        }
    }
}
