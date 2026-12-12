package com.exemplo.lembreteagua

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object Scheduler {
    const val MIN_MINUTOS = 15
    const val ML_POR_COPO = 200
    const val ACAO_COPO = "com.exemplo.lembreteagua.COPO"
    private const val CHANNEL = "agua"

    private fun prefs(c: Context) = c.getSharedPreferences("agua", Context.MODE_PRIVATE)

    fun intervalo(c: Context) = prefs(c).getInt("intervalo", 30)
    fun ativo(c: Context) = prefs(c).getBoolean("ativo", false)

    fun pausaOn(c: Context) = prefs(c).getBoolean("pausaOn", false)
    fun pausaIni(c: Context) = prefs(c).getInt("pausaIni", 22 * 60)
    fun pausaFim(c: Context) = prefs(c).getInt("pausaFim", 7 * 60)

    fun salvarPausa(c: Context, on: Boolean, ini: Int, fim: Int) {
        prefs(c).edit().putBoolean("pausaOn", on).putInt("pausaIni", ini).putInt("pausaFim", fim).apply()
    }

    fun hhmm(min: Int) = "%02d:%02d".format(min / 60, min % 60)

    fun emPausa(c: Context, ts: Long): Boolean {
        if (!pausaOn(c)) return false
        val ini = pausaIni(c)
        val fim = pausaFim(c)
        if (ini == fim) return false
        val cal = Calendar.getInstance().apply { timeInMillis = ts }
        val m = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return if (ini < fim) m in ini until fim else (m >= ini || m < fim)
    }

    private fun fimDaPausa(c: Context, ts: Long): Long {
        val fim = pausaFim(c)
        val cal = Calendar.getInstance().apply {
            timeInMillis = ts
            set(Calendar.HOUR_OF_DAY, fim / 60)
            set(Calendar.MINUTE, fim % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= ts) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    private fun pendingIntent(c: Context) = PendingIntent.getBroadcast(
        c, 0, Intent(c, AlarmReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    fun iniciar(c: Context, minutos: Int) {
        prefs(c).edit().putInt("intervalo", minutos).putBoolean("ativo", true).apply()
        agendar(c)
    }

    fun parar(c: Context) {
        prefs(c).edit().putBoolean("ativo", false).apply()
        c.getSystemService(AlarmManager::class.java).cancel(pendingIntent(c))
    }

    fun agendar(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java)
        var quando = System.currentTimeMillis() + intervalo(c) * 60_000L
        if (emPausa(c, quando)) quando = fimDaPausa(c, quando)
        val pi = pendingIntent(c)
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, pi)
        }
    }

    fun notificar(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Lembretes de água", NotificationManager.IMPORTANCE_HIGH)
        )
        val abrir = PendingIntent.getActivity(
            c, 1, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val bebi = PendingIntent.getBroadcast(
            c, 2, Intent(c, CopoReceiver::class.java).setAction(ACAO_COPO),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val acao = Notification.Action.Builder(
            Icon.createWithResource(c, android.R.drawable.ic_input_add), "Bebi 🥛", bebi
        ).build()

        val n = Notification.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("💧 Hora de beber água!")
            .setContentText("Hoje: ${copos(c)} copos. Tome um copo agora.")
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(abrir)
            .addAction(acao)
            .setAutoCancel(true)
            .build()
        nm.notify(1, n)
    }

    private val fmtChave = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val fmtTela = SimpleDateFormat("EEE dd/MM", Locale("pt", "BR"))

    private fun chave(cal: Calendar) = "copos_" + fmtChave.format(cal.time)

    fun copos(c: Context, cal: Calendar = Calendar.getInstance()) = prefs(c).getInt(chave(cal), 0)

    fun addCopo(c: Context, delta: Int) {
        val novo = (copos(c) + delta).coerceAtLeast(0)
        prefs(c).edit().putInt(chave(Calendar.getInstance()), novo).apply()
    }

    fun textoHoje(c: Context): String {
        val n = copos(c)
        return "Hoje: $n ${if (n == 1) "copo" else "copos"} (${n * ML_POR_COPO} ml)"
    }

    fun textoHistorico(c: Context): String {
        val sb = StringBuilder()
        for (i in 0..6) {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -i) }
            val n = copos(c, cal)
            sb.append("${fmtTela.format(cal.time)}: $n copos (${n * ML_POR_COPO} ml)\n")
        }
        return sb.toString().trimEnd()
    }
}