package com.exemplo.lembreteagua

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator

/** Guarda a opção "tocar como despertador". */
object Alarme {
    fun ativo(c: Context) =
        c.getSharedPreferences("agua", Context.MODE_PRIVATE).getBoolean("modoAlarme", false)

    fun definir(c: Context, on: Boolean) {
        c.getSharedPreferences("agua", Context.MODE_PRIVATE).edit().putBoolean("modoAlarme", on).apply()
    }
}

class AlarmService : Service() {
    companion object {
        const val ACAO_PARAR = "com.exemplo.lembreteagua.PARAR"
        const val ACAO_BEBI = "com.exemplo.lembreteagua.BEBI"
        private const val CANAL = "alarme"
        private const val ID = 2
        private const val DURACAO_MS = 60_000L
    }

    private var player: MediaPlayer? = null
    private var vibrador: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private val autoParar = Runnable { encerrar() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACAO_BEBI -> {
                Scheduler.addCopo(this, 1)
                encerrar()
                return START_NOT_STICKY
            }
            ACAO_PARAR -> {
                encerrar()
                return START_NOT_STICKY
            }
        }
        iniciarForeground()
        tocar()
        handler.removeCallbacks(autoParar)
        handler.postDelayed(autoParar, DURACAO_MS)
        return START_NOT_STICKY
    }

    private fun iniciarForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        val canal = NotificationChannel(CANAL, "Alarme de água", NotificationManager.IMPORTANCE_HIGH)
        canal.setSound(null, null)   // o som é tocado pelo próprio serviço
        canal.enableVibration(false)
        nm.createNotificationChannel(canal)

        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val telaCheia = PendingIntent.getActivity(
            this, 10,
            Intent(this, AlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            flags
        )
        val bebi = PendingIntent.getService(
            this, 11, Intent(this, AlarmService::class.java).setAction(ACAO_BEBI), flags
        )
        val parar = PendingIntent.getService(
            this, 12, Intent(this, AlarmService::class.java).setAction(ACAO_PARAR), flags
        )

        val n = Notification.Builder(this, CANAL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("⏰ Hora de beber água!")
            .setContentText("Hoje: ${Scheduler.copos(this)} copos. Toque para abrir.")
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setContentIntent(telaCheia)
            .setFullScreenIntent(telaCheia, true)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_input_add), "Bebi 🥛", bebi
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_media_pause), "Parar", parar
                ).build()
            )
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(ID, n)
        }
    }

    private fun tocar() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            player?.release()
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(this@AlarmService, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
        }
        vibrador = getSystemService(Vibrator::class.java)
        vibrador?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 700, 500), 0))
    }

    private fun liberar() {
        handler.removeCallbacks(autoParar)
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        player?.release()
        player = null
        vibrador?.cancel()
    }

    private fun encerrar() {
        liberar()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        liberar()
        super.onDestroy()
    }
}
