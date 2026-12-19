package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RadioPlaybackState(
    val title: String = "",
    val uri: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val volume: Float = 0.9f,
    val error: String? = null,
)

class RadioPlaybackService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): RadioPlaybackService = this@RadioPlaybackService
    }

    private val binder = LocalBinder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(RadioPlaybackState())
    val state: StateFlow<RadioPlaybackState> = _state.asStateFlow()

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> togglePauseResume()
            ACTION_STOP -> stopPlayback()
        }
        return START_NOT_STICKY
    }

    fun playSource(title: String, uriString: String) {
        releasePlayer()
        _state.value = _state.value.copy(title = title, uri = uriString, isBuffering = true, error = null)
        startForeground(NOTIF_ID, buildNotification(title, isPlaying = true))
        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setVolume(_state.value.volume, _state.value.volume)
            setOnPreparedListener { player ->
                player.start()
                _state.value = _state.value.copy(
                    isPlaying = true,
                    isBuffering = false,
                    durationMs = player.duration.coerceAtLeast(0),
                )
                startProgressUpdates()
                notifyState()
            }
            setOnCompletionListener {
                _state.value = _state.value.copy(isPlaying = false, positionMs = 0)
                notifyState()
            }
            setOnErrorListener { _, what, extra ->
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    error = "تعذر تشغيل الصوت ($what/$extra)",
                )
                notifyState()
                true
            }
        }
        mediaPlayer = mp
        runCatching {
            val uri = Uri.parse(uriString)
            if (uriString.startsWith("content://")) {
                mp.setDataSource(this, uri)
            } else {
                mp.setDataSource(uriString)
            }
            mp.prepareAsync()
        }.onFailure { err ->
            _state.value = _state.value.copy(isBuffering = false, error = err.localizedMessage)
        }
    }

    fun togglePauseResume() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                _state.value = _state.value.copy(isPlaying = false)
            } else {
                mp.start()
                _state.value = _state.value.copy(isPlaying = true)
            }
            notifyState()
        }
    }

    fun seekTo(ms: Int) {
        runCatching {
            mediaPlayer?.seekTo(ms.coerceAtLeast(0))
            _state.value = _state.value.copy(positionMs = ms.coerceAtLeast(0))
        }
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        _state.value = _state.value.copy(volume = clamped)
        mediaPlayer?.setVolume(clamped, clamped)
    }

    fun stopPlayback() {
        releasePlayer()
        _state.value = RadioPlaybackState(volume = _state.value.volume)
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val mp = mediaPlayer
                if (mp != null && _state.value.isPlaying) {
                    runCatching {
                        _state.value = _state.value.copy(
                            positionMs = mp.currentPosition,
                            durationMs = mp.duration.coerceAtLeast(0),
                        )
                    }
                }
                delay(500L)
            }
        }
    }

    private fun releasePlayer() {
        progressJob?.cancel()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "راديو مشمش • Mishmish Radio",
                NotificationManager.IMPORTANCE_LOW,
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    private fun notifyState() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID, buildNotification(_state.value.title, _state.value.isPlaying))
    }

    private fun buildNotification(title: String, isPlaying: Boolean): Notification {
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val pause = PendingIntent.getService(
            this, 1,
            Intent(this, RadioPlaybackService::class.java).setAction(ACTION_PAUSE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stop = PendingIntent.getService(
            this, 2,
            Intent(this, RadioPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title.ifBlank { "راديو مشمش" })
            .setContentText(if (isPlaying) "شغال في الخلفية" else "متوقف مؤقتاً")
            .setContentIntent(open)
            .addAction(0, if (isPlaying) "إيقاف مؤقت" else "تشغيل", pause)
            .addAction(0, "إيقاف", stop)
            .build()
    }

    override fun onDestroy() {
        releasePlayer()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "mishmish_radio_playback"
        private const val NOTIF_ID = 4202
        const val ACTION_PAUSE = "com.example.RADIO_PAUSE"
        const val ACTION_STOP = "com.example.RADIO_STOP"
    }
}
