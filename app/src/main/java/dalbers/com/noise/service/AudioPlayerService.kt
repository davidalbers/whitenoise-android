package dalbers.com.noise.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Binder
import android.os.IBinder
import android.os.PowerManager
import android.os.PowerManager.WakeLock
import androidx.lifecycle.LifecycleService
import dagger.hilt.android.AndroidEntryPoint
import dalbers.com.noise.AudioPlayerButton
import dalbers.com.noise.AudioPlayerViewModel
import dalbers.com.noise.R
import dalbers.com.noise.audiocontrol.AudioController
import dalbers.com.noise.service.model.AudioPlayerScreenState
import dalbers.com.noise.shared.MainActivity
import dalbers.com.noise.shared.NoiseType
import javax.inject.Inject

/**
 * A service to play audio on a loop.
 * Features oscillating and decreasing volume.
 * Uses LoopMediaPlayer for looping audio.
 */
@AndroidEntryPoint
class AudioPlayerService : LifecycleService() {
    private val binder: IBinder = AudioPlayerBinder()

    @Inject
    lateinit var audioController: AudioController

    @Inject
    lateinit var viewModel: AudioPlayerViewModel
    private var wakeLock: WakeLock? = null
    private lateinit var mediaSession: MediaSession

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }

    override fun onCreate() {
        super.onCreate()
        mediaSession =
            MediaSession(applicationContext, MEDIA_SESSION_TAG).apply {
                setCallback(
                    object : MediaSession.Callback() {
                        override fun onPlay() = viewModel.handleNotificationAction(NotificationAction.PLAY_ACTION)

                        override fun onPause() = viewModel.handleNotificationAction(NotificationAction.PAUSE_ACTION)
                    },
                )
                isActive = true
            }
        wakeLock =
            (getSystemService(POWER_SERVICE) as? PowerManager)
                ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "$WAKE_LOCK_TAG:AudioPlayerService")
                ?.apply { setReferenceCounted(false) }

        viewModel.stateLiveData.observe(this) {
            if (it is AudioPlayerScreenState.Shown) {
                showNotification(it)
            } else {
                dismissNotification()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        audioController.pause()
        mediaSession.release()
        releaseWakeLock()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        super.onStartCommand(intent, flags, startId)
        createNotificationChannel()

        val action = safeValueOf<NotificationAction>(intent?.extras?.getString(DO_ACTION).orEmpty())
        if (action == NotificationAction.PLAY_FROM_WIDGET_ACTION) {
            intent
                ?.getStringExtra(EXTRA_NOISE_TYPE)
                ?.let { name -> NoiseType.entries.firstOrNull { it.name == name } }
                ?.let { audioController.setNoiseType(it) }
            showNotification(viewModel.widgetPlaybackNotification())
        }
        action?.let { viewModel.handleNotificationAction(it) }

        return START_STICKY
    }

    /**
     * Dismiss all notifications created by our app.
     */
    fun dismissNotification() {
        // takes the service out of the foreground and removes the notification
        stopForeground(STOP_FOREGROUND_REMOVE)
        releaseWakeLock()
    }

    private fun releaseWakeLock() {
        if (wakeLock?.isHeld == true) wakeLock?.release()
    }

    fun handoffControl() {
        viewModel.enableNotification()
    }

    /**
     * Show a notification with information about the sound being played/paused
     * and a pause button which will callback to this service.
     */
    private fun showNotification(screenState: AudioPlayerScreenState.Shown) {
        val icon =
            BitmapFactory.decodeResource(
                this.resources,
                R.mipmap.ic_launcher,
            )
        updateMediaSession(screenState)

        val notification: Notification
        val openAppIntent = Intent(applicationContext, MainActivity::class.java)
        openAppIntent.flags = (
            Intent.FLAG_ACTIVITY_CLEAR_TOP
                or Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        openAppIntent.putExtra("startedFromNotification", true)
        val openAppPendingIntent =
            PendingIntent.getActivity(
                applicationContext,
                screenState.titleResource,
                openAppIntent,
                PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE,
            )
        val builder =
            Notification
                .Builder(this, NOTIFICATION_CHANNEL)
                .setSmallIcon(R.drawable.ic_statusbar2)
                .setContentTitle(getString(screenState.titleResource))
                .setContentText(getString(screenState.subtitleResource))
                .setLargeIcon(icon)
                .setStyle(
                    Notification
                        .MediaStyle()
                        .setMediaSession(mediaSession.sessionToken),
                ).setOngoing(true)
                .addAudioPlayerButton(screenState.firstButton)
                .addAudioPlayerButton(screenState.secondButton)
                .setContentIntent(openAppPendingIntent)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
        notification = builder.build()

        startForeground(NOTIFICATION_ID, notification)
        if (screenState.playing) wakeLock?.acquire() else releaseWakeLock()
    }

    private val AudioPlayerScreenState.Shown.playing: Boolean
        get() = firstButton == AudioPlayerButton.pause

    private fun updateMediaSession(screenState: AudioPlayerScreenState.Shown) {
        mediaSession.setMetadata(
            MediaMetadata
                .Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, getString(screenState.titleResource))
                .build(),
        )
        mediaSession.setPlaybackState(
            PlaybackState
                .Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE,
                ).setState(
                    if (screenState.playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                    PlaybackState.PLAYBACK_POSITION_UNKNOWN,
                    1f,
                ).build(),
        )
    }

    private fun Notification.Builder.addAudioPlayerButton(button: AudioPlayerButton): Notification.Builder {
        val pausePlayIntent = Intent(this@AudioPlayerService, AudioPlayerService::class.java)
        pausePlayIntent.putExtra(DO_ACTION, button.action.name)
        val pausePlayPendingIntent =
            PendingIntent.getService(
                this@AudioPlayerService,
                button.textResource,
                pausePlayIntent,
                PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE,
            )
        return addAction(
            Notification.Action
                .Builder(
                    Icon.createWithResource(this@AudioPlayerService, button.iconResource),
                    getString(button.textResource),
                    pausePlayPendingIntent,
                ).build(),
        )
    }

    /**
     * Add a notification channel to for this app.
     */
    private fun createNotificationChannel() {
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager?)?.apply {
            createNotificationChannel(
                NotificationChannel(
                    NOTIFICATION_CHANNEL,
                    "Noise Playing",
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
    }

    /**
     * Allows binding this service through a service connection.
     */
    inner class AudioPlayerBinder : Binder() {
        val service: AudioPlayerService
            get() = this@AudioPlayerService
    }

    companion object {
        fun widgetPlayIntent(
            context: Context,
            noiseType: NoiseType? = null,
        ): Intent =
            Intent(context, AudioPlayerService::class.java)
                .putExtra(DO_ACTION, NotificationAction.PLAY_FROM_WIDGET_ACTION.name)
                .apply { noiseType?.let { putExtra(EXTRA_NOISE_TYPE, it.name) } }

        /**
         * Used when showing the notification.
         * Unique within the app.
         * If multiple notify()s are called with the same id,
         * new one will replace the old ones.
         */
        private const val NOTIFICATION_ID = 1
        private const val DO_ACTION = "do"
        private const val EXTRA_NOISE_TYPE = "noise_type"
        private const val WAKE_LOCK_TAG = "dalbers.noise.wakelock"
        private const val NOTIFICATION_CHANNEL = "com.dalbers.whitenoise.Notifications"
        private const val MEDIA_SESSION_TAG = "dalbers.media.session"
    }
}

enum class NotificationAction {
    PAUSE_ACTION,
    CLOSE_ACTION,
    PLAY_ACTION,
    PLAY_FROM_WIDGET_ACTION,
}

inline fun <reified T : Enum<T>> safeValueOf(type: String): T? =
    try {
        java.lang.Enum.valueOf(T::class.java, type)
    } catch (e: IllegalArgumentException) {
        null
    }
