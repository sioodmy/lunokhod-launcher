package dev.lunokhod.launcher.data

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class AppNotificationSummary(
    val packageName: String,
    val count: Int,
    val title: String,
    val text: String,
    val timestamp: Long
)

@Immutable
data class NotificationItem(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val isClearable: Boolean
)

@Immutable
data class NowPlayingState(
    val packageName: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val artBitmap: Bitmap?
)

/**
 * Shared state bridge between [LunokhodNotificationListenerService] and the Compose UI.
 * Powers inline Niagara previews, full interactive notifications inside Pop-ups, and Now Playing pill.
 */
object NotificationBridge {
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _notificationsByPackage = MutableStateFlow<Map<String, AppNotificationSummary>>(emptyMap())
    val notificationsByPackage: StateFlow<Map<String, AppNotificationSummary>> = _notificationsByPackage.asStateFlow()

    private val _notificationsDetailByPackage = MutableStateFlow<Map<String, List<NotificationItem>>>(emptyMap())
    val notificationsDetailByPackage: StateFlow<Map<String, List<NotificationItem>>> = _notificationsDetailByPackage.asStateFlow()

    private val _nowPlaying = MutableStateFlow<NowPlayingState?>(null)
    val nowPlaying: StateFlow<NowPlayingState?> = _nowPlaying.asStateFlow()

    private val pendingIntents = ConcurrentHashMap<String, PendingIntent>()

    @Volatile
    private var serviceRef: WeakReference<LunokhodNotificationListenerService>? = null

    @Volatile
    private var activeMediaController: MediaController? = null

    internal fun attachService(service: LunokhodNotificationListenerService?) {
        serviceRef = service?.let { WeakReference(it) }
    }

    fun setConnected(connected: Boolean) {
        _isConnected.value = connected
        if (!connected) {
            _notificationsByPackage.value = emptyMap()
            _notificationsDetailByPackage.value = emptyMap()
            pendingIntents.clear()
            _nowPlaying.value = null
            activeMediaController = null
        }
    }

    fun updateNotifications(
        summaries: Map<String, AppNotificationSummary>,
        details: Map<String, List<NotificationItem>>,
        intents: Map<String, PendingIntent>
    ) {
        pendingIntents.clear()
        pendingIntents.putAll(intents)
        _notificationsByPackage.value = summaries
        _notificationsDetailByPackage.value = details
    }

    fun openNotification(key: String): Boolean {
        val pi = pendingIntents[key] ?: return false
        return runCatching {
            pi.send()
            true
        }.getOrDefault(false)
    }

    fun dismissNotification(key: String) {
        runCatching {
            serviceRef?.get()?.cancelNotification(key)
        }
    }

    fun updateMedia(controller: MediaController?, state: NowPlayingState?) {
        activeMediaController = controller
        _nowPlaying.value = state
    }

    fun togglePlayPause() {
        val controller = activeMediaController ?: return
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        runCatching {
            if (playing) controller.transportControls.pause()
            else controller.transportControls.play()
        }
    }

    fun skipNext() {
        runCatching { activeMediaController?.transportControls?.skipToNext() }
    }

    fun skipPrevious() {
        runCatching { activeMediaController?.transportControls?.skipToPrevious() }
    }

    fun openMediaApp(context: Context) {
        val pkg = _nowPlaying.value?.packageName ?: return
        runCatching {
            context.packageManager.getLaunchIntentForPackage(pkg)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(it)
            }
        }
    }

    fun isNotificationAccessEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        return flat.contains(context.packageName)
    }

    fun openNotificationAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}

class LunokhodNotificationListenerService : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publishMediaState()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publishMediaState()
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindBestMediaController(controllers.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationBridge.attachService(this)
        NotificationBridge.setConnected(true)
        refreshNotifications()
        setupMediaObserver()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        teardownMediaObserver()
        NotificationBridge.attachService(null)
        NotificationBridge.setConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    private fun refreshNotifications() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val grouped = linkedMapOf<String, MutableList<StatusBarNotification>>()

        for (sbn in active) {
            val n = sbn.notification ?: continue
            if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) continue
            if (sbn.packageName == packageName) continue
            if (sbn.isOngoing && n.category != Notification.CATEGORY_CALL && n.category != Notification.CATEGORY_TRANSPORT) {
                continue
            }
            grouped.getOrPut(sbn.packageName) { mutableListOf() }.add(sbn)
        }

        val intents = HashMap<String, PendingIntent>()
        val details = HashMap<String, List<NotificationItem>>(grouped.size)
        val summaries = HashMap<String, AppNotificationSummary>(grouped.size)

        for ((pkg, list) in grouped) {
            val sorted = list.sortedByDescending { it.postTime }
            val items = sorted.map { sbn ->
                val extras = sbn.notification.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
                val regularText = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                val body = bigText.ifBlank { regularText }
                sbn.notification.contentIntent?.let { pi -> intents[sbn.key] = pi }
                NotificationItem(
                    key = sbn.key,
                    packageName = pkg,
                    title = title,
                    text = body,
                    timestamp = sbn.postTime,
                    isClearable = sbn.isClearable
                )
            }
            details[pkg] = items
            val latest = items.first()
            summaries[pkg] = AppNotificationSummary(
                packageName = pkg,
                count = items.size,
                title = latest.title,
                text = latest.text,
                timestamp = latest.timestamp
            )
        }
        NotificationBridge.updateNotifications(summaries, details, intents)
    }

    private fun setupMediaObserver() {
        runCatching {
            val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            mediaSessionManager = mgr
            val cn = ComponentName(this, LunokhodNotificationListenerService::class.java)
            mgr.addOnActiveSessionsChangedListener(sessionsListener, cn)
            bindBestMediaController(mgr.getActiveSessions(cn))
        }
    }

    private fun teardownMediaObserver() {
        runCatching {
            activeController?.unregisterCallback(controllerCallback)
            activeController = null
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        }
    }

    private fun bindBestMediaController(controllers: List<MediaController>) {
        activeController?.unregisterCallback(controllerCallback)
        val chosen = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers.firstOrNull { it.metadata != null }
        activeController = chosen
        chosen?.registerCallback(controllerCallback)
        publishMediaState()
    }

    private fun publishMediaState() {
        val controller = activeController
        val meta = controller?.metadata
        if (controller == null || meta == null) {
            NotificationBridge.updateMedia(null, null)
            return
        }
        val title = meta.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        if (title.isBlank()) {
            NotificationBridge.updateMedia(null, null)
            return
        }
        val artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val art = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING

        NotificationBridge.updateMedia(
            controller = controller,
            state = NowPlayingState(
                packageName = controller.packageName,
                title = title,
                artist = artist,
                isPlaying = playing,
                artBitmap = art
            )
        )
    }
}
