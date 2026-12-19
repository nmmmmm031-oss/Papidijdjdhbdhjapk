package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.MishmishApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

class FloatingRobotService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isExpanded = false
    private var isPaused = false
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIF_ID, buildNotification())
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        showOverlayBubble()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_PAUSE -> {
                isPaused = !isPaused
                rootView?.alpha = if (isPaused) 0.45f else 1.0f
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIF_ID, buildNotification())
            }
        }
        return START_STICKY
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "مشمش العائم • Floating Robot",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Controls for the movable Mishmish floating companion bubble."
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val pauseIntent = PendingIntent.getService(
            this, 1,
            Intent(this, FloatingRobotService::class.java).setAction(ACTION_TOGGLE_PAUSE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this, 2,
            Intent(this, FloatingRobotService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(if (isPaused) "مشمش في وضع الإيقاف المؤقت" else "مشمش العائم شغال")
            .setContentText("اسحب الروبوت لأي مكان أو اضغط لفتحه")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, if (isPaused) "استئناف" else "إيقاف مؤقت", pauseIntent)
            .addAction(0, "إغلاق", stopIntent)
            .build()
    }

    private fun showOverlayBubble() {
        removeOverlay()
        isExpanded = false
        val dp = resources.displayMetrics.density
        val sizePx = (62 * dp).toInt()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = layoutParams ?: WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (24 * dp).toInt()
            y = (220 * dp).toInt()
        }
        layoutParams = params

        val bubble = TextView(this).apply {
            text = "🤖"
            textSize = 26f
            gravity = Gravity.CENTER
            width = sizePx
            height = sizePx
            contentDescription = "Floating Mishmish Robot"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E60B152C"))
                setStroke((2.5f * dp).toInt(), Color.parseColor("#00E5FF"))
            }
            alpha = if (isPaused) 0.45f else 1f
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        bubble.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    runCatching { windowManager?.updateViewLayout(v, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        v.performClick()
                        showExpandedCard()
                    }
                    true
                }
                else -> false
            }
        }

        rootView = bubble
        runCatching { windowManager?.addView(bubble, params) }
    }

    private fun showExpandedCard() {
        removeOverlay()
        isExpanded = true
        val dp = resources.displayMetrics.density
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            (280 * dp).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (14 * dp).toInt()
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                cornerRadius = 20 * dp
                setColor(Color.parseColor("#F20A1228"))
                setStroke((1.5f * dp).toInt(), Color.parseColor("#00E5FF"))
            }
        }

        val header = TextView(this).apply {
            text = "🤖 مشمش السريع"
            textSize = 16f
            setTextColor(Color.parseColor("#00E5FF"))
        }
        val replyView = TextView(this).apply {
            text = "أهلاً بيك! اسألني أي حاجة بسرعة أو افتح التطبيق."
            textSize = 13f
            setTextColor(Color.parseColor("#E2E8F0"))
            setPadding(0, (8 * dp).toInt(), 0, (8 * dp).toInt())
        }
        val input = EditText(this).apply {
            hint = "اكتب سؤالك هنا..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            textSize = 13f
        }
        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (6 * dp).toInt(), 0, 0)
        }
        val sendBtn = Button(this).apply {
            text = "إرسال"
            setTextColor(Color.parseColor("#050914"))
            setBackgroundColor(Color.parseColor("#00E5FF"))
            setOnClickListener {
                val q = input.text.toString().trim()
                if (q.isNotEmpty()) {
                    replyView.text = "بفكرلك يا صاحبي..."
                    input.setText("")
                    serviceScope.launch {
                        runCatching {
                            val app = application as MishmishApp
                            val prefs = app.preferencesRepository.preferencesFlow.first()
                            var latest = ""
                            app.aiBrainRepository.streamChat(prefs, emptyList(), q, emptyList()).collect { latest = it }
                            replyView.text = latest.take(360)
                        }.onFailure { err ->
                            replyView.text = "خطأ: ${err.localizedMessage ?: "تعذر الاتصال"}"
                        }
                    }
                }
            }
        }
        val openAppBtn = Button(this).apply {
            text = "فتح"
            setOnClickListener {
                val open = Intent(this@FloatingRobotService, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                startActivity(open)
                showOverlayBubble()
            }
        }
        val minBtn = Button(this).apply {
            text = "تصغير"
            setOnClickListener { showOverlayBubble() }
        }
        val closeBtn = Button(this).apply {
            text = "إغلاق"
            setOnClickListener { stopSelf() }
        }

        actionsRow.addView(sendBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        actionsRow.addView(openAppBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val secondRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (4 * dp).toInt(), 0, 0)
        }
        secondRow.addView(minBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        secondRow.addView(closeBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        card.addView(header)
        card.addView(replyView)
        card.addView(input)
        card.addView(actionsRow)
        card.addView(secondRow)

        rootView = card
        runCatching { windowManager?.addView(card, params) }
    }

    private fun removeOverlay() {
        rootView?.let { v ->
            runCatching { windowManager?.removeView(v) }
        }
        rootView = null
    }

    override fun onDestroy() {
        serviceScope.cancel()
        removeOverlay()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "mishmish_floating_overlay"
        private const val NOTIF_ID = 4101
        const val ACTION_STOP = "com.example.ACTION_STOP_OVERLAY"
        const val ACTION_TOGGLE_PAUSE = "com.example.ACTION_PAUSE_OVERLAY"
    }
}
