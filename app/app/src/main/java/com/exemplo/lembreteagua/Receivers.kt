package com.exemplo.lembreteagua

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!Scheduler.ativo(context)) return
        if (!Scheduler.emPausa(context, System.currentTimeMillis())) {
            Scheduler.notificar(context)
        }
        Scheduler.agendar(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Scheduler.ativo(context)) Scheduler.agendar(context)
    }
}

/** Chamado pelo botão "Bebi" da notificação. */
class CopoReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Scheduler.addCopo(context, 1)
        context.getSystemService(NotificationManager::class.java).cancel(1)
    }
}