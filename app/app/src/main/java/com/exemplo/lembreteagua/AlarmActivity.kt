package com.exemplo.lembreteagua

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** Tela cheia que aparece por cima da tela de bloqueio quando o alarme toca. */
class AlarmActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )

        val raiz = LinearLayout(this)
        raiz.orientation = LinearLayout.VERTICAL
        raiz.gravity = Gravity.CENTER
        raiz.setPadding(48, 48, 48, 48)

        val titulo = TextView(this)
        titulo.text = "💧 Hora de beber água!"
        titulo.textSize = 30f
        titulo.gravity = Gravity.CENTER

        val info = TextView(this)
        info.text = Scheduler.textoHoje(this)
        info.textSize = 18f
        info.gravity = Gravity.CENTER
        info.setPadding(0, 24, 0, 48)

        val bebi = Button(this)
        bebi.text = "🥛 Bebi!"
        bebi.textSize = 22f
        bebi.setOnClickListener { enviar(AlarmService.ACAO_BEBI) }

        val parar = Button(this)
        parar.text = "Parar alarme"
        parar.setOnClickListener { enviar(AlarmService.ACAO_PARAR) }

        raiz.addView(titulo)
        raiz.addView(info)
        raiz.addView(bebi)
        raiz.addView(parar)
        setContentView(raiz)
    }

    private fun enviar(acao: String) {
        startService(Intent(this, AlarmService::class.java).setAction(acao))
        finish()
    }
}
