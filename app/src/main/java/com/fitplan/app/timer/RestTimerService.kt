package com.fitplan.app.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.fitplan.app.MainActivity
import com.fitplan.app.R

/**
 * Foreground service that counts down the rest period, shows a live countdown notification
 * and alerts with sound + vibration when the rest is over (also with the screen off).
 */
class RestTimerService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private val finish = Runnable { onFinished() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopEverything(); return START_NOT_STICKY }
            else -> {
                val s = RestTimer.state.value
                if (s == null) { stopEverything(); return START_NOT_STICKY }
                ensureChannels()
                val n = countdownNotification(s)
                if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                else startForeground(NOTIF_ID, n)
                acquireWakeLock(s.endAt - System.currentTimeMillis() + 10_000)
                handler.removeCallbacks(finish)
                handler.postDelayed(finish, (s.endAt - System.currentTimeMillis()).coerceAtLeast(0))
            }
        }
        return START_NOT_STICKY
    }

    private fun onFinished() {
        val s = RestTimer.state.value
        if (s != null && System.currentTimeMillis() < s.endAt - 300) {
            handler.postDelayed(finish, s.endAt - System.currentTimeMillis())
            return
        }
        alert()
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(DONE_ID, doneNotification())
        RestTimer.clear()
        stopForeground(STOP_FOREGROUND_REMOVE)
        releaseWakeLock()
        stopSelf()
    }

    private fun alert() {
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java).defaultVibrator
            else @Suppress("DEPRECATION") getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 350, 150, 350, 150, 600), -1))
        }
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 900)
            handler.postDelayed({ tg.release() }, 1500)
        }
    }

    private fun stopEverything() {
        handler.removeCallbacks(finish)
        RestTimer.clear()
        stopForeground(STOP_FOREGROUND_REMOVE)
        releaseWakeLock()
        stopSelf()
    }

    private fun contentIntent(): PendingIntent = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun countdownNotification(s: RestState): Notification =
        NotificationCompat.Builder(this, CH_TIMER)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle("מנוחה – ${s.label}")
            .setContentText("הסט הבא מתחיל בסיום הספירה")
            .setWhen(s.endAt)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setShowWhen(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setContentIntent(contentIntent())
            .build()

    private fun doneNotification(): Notification =
        NotificationCompat.Builder(this, CH_DONE)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle("המנוחה הסתיימה 💪")
            .setContentText("זמן לסט הבא!")
            .setAutoCancel(true)
            .setTimeoutAfter(60_000)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(contentIntent())
            .build()

    private fun ensureChannels() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CH_TIMER) == null) {
            nm.createNotificationChannel(NotificationChannel(CH_TIMER, "טיימר מנוחה", NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
            })
        }
        if (nm.getNotificationChannel(CH_DONE) == null) {
            nm.createNotificationChannel(NotificationChannel(CH_DONE, "סיום מנוחה", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).build(),
                )
            })
        }
    }

    private fun acquireWakeLock(ms: Long) {
        releaseWakeLock()
        wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FitPlan:rest").apply { acquire(ms.coerceIn(1000, 15 * 60_000L)) }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    override fun onDestroy() {
        handler.removeCallbacks(finish)
        releaseWakeLock()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "start"
        const val ACTION_STOP = "stop"
        private const val CH_TIMER = "rest_timer"
        private const val CH_DONE = "rest_done"
        private const val NOTIF_ID = 41
        private const val DONE_ID = 42
    }
}
