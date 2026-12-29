package ltd.tgwgroup.ansit

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File
import kotlin.math.roundToInt

/**
 * A floating, touchable preview of the answer box, shown only while the user adjusts the layout
 * from 调整模式. The regular answer layer stays a non-interactive SurfaceControl layer; this
 * window exists only for the duration of one adjustment.
 */
class AdjustOverlayService : Service() {
    private lateinit var manager: WindowManager
    private var host: FrameLayout? = null
    private var box: BoxView? = null
    private var lockButton: TextView? = null
    private var config = OverlayConfig.defaults()
    private var screenWidth = 1
    private var screenHeight = 1
    private var previewText: String = AnswerPainter.SAMPLE

    override fun onCreate() {
        super.onCreate()
        manager = getSystemService(WindowManager::class.java)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopAdjusting(false); return START_NOT_STICKY }
        startForegroundCompat()
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        show()
        return START_NOT_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (host == null) return
        readScreenSize()
        applyLayout()
    }

    override fun onDestroy() {
        removeHost()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun show() {
        if (host != null) return
        config = try { OverlayConfig.read(File(filesDir, OverlayConfig.FILE_NAME)) } catch (_: Exception) { OverlayConfig.defaults() }
        previewText = LastAnswer.read(File(filesDir, LastAnswer.FILE_NAME)).ifEmpty { AnswerPainter.SAMPLE }
        readScreenSize()
        val content = FrameLayout(this)
        val view = BoxView(this)
        content.addView(view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val lock = actionButton(if (config.locked) "解锁" else "锁定")
        lock.setOnClickListener { setLocked(!config.locked) }
        lockButton = lock
        actions.addView(lock)
        actions.addView(actionButton("保存") { stopAdjusting(true) })
        actions.addView(actionButton("取消") { stopAdjusting(false) })
        content.addView(actions, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, dp(6), dp(6)) })
        val pixels = config.pixels(screenWidth, screenHeight)
        val params = WindowManager.LayoutParams(pixels.width(), pixels.height(), pixels.x(), pixels.y(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START }
        try {
            manager.addView(content, params)
            host = content
            box = view
            applyLayout()
        } catch (_: Exception) { stopSelf() }
    }

    private fun setLocked(locked: Boolean) {
        config = config.withLocked(locked)
        lockButton?.text = if (locked) "解锁" else "锁定"
        box?.invalidate()
    }

    private fun actionButton(label: String, onTap: () -> Unit = {}): TextView =
        TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setBackgroundColor(Color.argb(210, 24, 28, 38))
            setOnClickListener { onTap() }
        }

    private fun readScreenSize() {
        val bounds = manager.maximumWindowMetrics.bounds
        screenWidth = bounds.width().coerceAtLeast(1)
        screenHeight = bounds.height().coerceAtLeast(1)
    }

    private fun applyLayout() {
        val content = host ?: return
        val pixels = config.pixels(screenWidth, screenHeight)
        val params = content.layoutParams as WindowManager.LayoutParams
        params.x = pixels.x(); params.y = pixels.y(); params.width = pixels.width(); params.height = pixels.height()
        manager.updateViewLayout(content, params)
        box?.invalidate()
    }

    private fun stopAdjusting(save: Boolean) {
        if (save) {
            try { PrivateSettings.write(File(filesDir, OverlayConfig.FILE_NAME), config.json()) } catch (_: Exception) { }
            // The root service reads the file on every show(); ask it to refresh an on-screen answer now.
            Thread {
                try { RootServiceStarter.refreshOverlay(applicationInfo.sourceDir) } catch (_: Exception) { }
            }.start()
        }
        removeHost()
        stopSelf()
    }

    private fun removeHost() {
        host?.let { runCatching { manager.removeView(it) } }
        host = null; box = null; lockButton = null
    }

    private fun startForegroundCompat() {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, "悬浮调整", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1,
            Intent(this, AdjustOverlayService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_flat)
            .setContentTitle("AnsIt 正在调整答案框")
            .setContentText("拖动框体移动，拖动四角缩放，完成后点保存")
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(
                Icon.createWithResource(this, R.drawable.ic_launcher_flat), "结束调整", stop).build())
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NOTIFICATION_ID, notification)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private inner class BoxView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var mode = -1
        private var lastX = 0f
        private var lastY = 0f

        override fun onDraw(canvas: Canvas) {
            val w = width
            val h = height
            if (w < 1 || h < 1) return
            AnswerPainter.draw(canvas, previewText, w, h, screenWidth, screenHeight, config)
            if (!config.locked) {
                val radius = 14f * resources.displayMetrics.density
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f * resources.displayMetrics.density
                paint.color = Color.argb(230, 255, 255, 255)
                canvas.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), radius, radius, paint)
                val corner = 6f * resources.displayMetrics.density
                for (point in corners(w, h)) canvas.drawCircle(point[0], point[1], corner, paint)
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (config.locked) return false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    mode = hitMode(event.x, event.y)
                    lastX = event.rawX
                    lastY = event.rawY
                    return mode != -1
                }
                MotionEvent.ACTION_MOVE -> {
                    if (mode == -1) return false
                    val dx = (event.rawX - lastX) / screenWidth
                    val dy = (event.rawY - lastY) / screenHeight
                    lastX = event.rawX
                    lastY = event.rawY
                    val updated = if (mode == MOVE) config.move(dx, dy) else config.resize(mode, dx, dy)
                    if (updated != config) { config = updated; applyLayout() }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { mode = -1; return true }
            }
            return super.onTouchEvent(event)
        }

        private fun corners(w: Int, h: Int): Array<FloatArray> = arrayOf(
            floatArrayOf(0f, 0f), floatArrayOf(w.toFloat(), 0f),
            floatArrayOf(0f, h.toFloat()), floatArrayOf(w.toFloat(), h.toFloat()),
        )

        private fun hitMode(x: Float, y: Float): Int {
            val w = width
            val h = height
            if (w < 1 || h < 1) return -1
            val edges = intArrayOf(
                OverlayConfig.LEFT or OverlayConfig.TOP, OverlayConfig.RIGHT or OverlayConfig.TOP,
                OverlayConfig.LEFT or OverlayConfig.BOTTOM, OverlayConfig.RIGHT or OverlayConfig.BOTTOM,
            )
            val points = corners(w, h)
            val limit = 30f * resources.displayMetrics.density
            var best = -1
            var bestDistance = limit * limit
            for (i in points.indices) {
                val ddx = x - points[i][0]
                val ddy = y - points[i][1]
                val distance = ddx * ddx + ddy * ddy
                if (distance <= bestDistance) { bestDistance = distance; best = edges[i] }
            }
            if (best != -1) return best
            return if (x >= 0f && y >= 0f && x <= w && y <= h) MOVE else -1
        }
    }

    companion object {
        private const val CHANNEL = "ansit_adjust"
        private const val NOTIFICATION_ID = 0x414E
        private const val ACTION_STOP = "ltd.tgwgroup.ansit.action.STOP_ADJUST"
        private const val MOVE = 16
    }
}
