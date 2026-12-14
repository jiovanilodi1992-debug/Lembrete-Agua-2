package com.exemplo.lembreteagua

import android.Manifest
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var pausaOn: CheckBox
    private lateinit var modoAlarme: CheckBox
    private lateinit var pausaIni: Button
    private lateinit var pausaFim: Button
    private lateinit var hoje: TextView
    private lateinit var historico: TextView

    private var ini = 0
    private var fim = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        input = findViewById(R.id.input)
        status = findViewById(R.id.status)
        pausaOn = findViewById(R.id.pausaOn)
        pausaIni = findViewById(R.id.pausaIni)
        pausaFim = findViewById(R.id.pausaFim)
        hoje = findViewById(R.id.hoje)
        historico = findViewById(R.id.historico)

        val btnStart = findViewById<Button>(R.id.start)
        val btnStop = findViewById<Button>(R.id.stop)

        // Opção "despertador" e botão de teste, inseridos na tela por código
        val pai = btnStart.parent as LinearLayout
        modoAlarme = CheckBox(this)
        modoAlarme.text = "⏰ Tocar como despertador (toca até eu parar)"
        modoAlarme.isChecked = Alarme.ativo(this)
        pai.addView(modoAlarme, pai.indexOfChild(btnStart))

        val testar = Button(this)
        testar.text = "🔔 Testar alarme agora"
        testar.setOnClickListener {
            startForegroundService(Intent(this, AlarmService::class.java))
        }
        pai.addView(testar, pai.indexOfChild(btnStop) + 1)

        input.setText(Scheduler.intervalo(this).toString())
        pausaOn.isChecked = Scheduler.pausaOn(this)
        ini = Scheduler.pausaIni(this)
        fim = Scheduler.pausaFim(this)
        pausaIni.text = Scheduler.hhmm(ini)
        pausaFim.text = Scheduler.hhmm(fim)

        pausaIni.setOnClickListener {
            TimePickerDialog(this, { _, h, m ->
                ini = h * 60 + m
                pausaIni.text = Scheduler.hhmm(ini)
            }, ini / 60, ini % 60, true).show()
        }
        pausaFim.setOnClickListener {
            TimePickerDialog(this, { _, h, m ->
                fim = h * 60 + m
                pausaFim.text = Scheduler.hhmm(fim)
            }, fim / 60, fim % 60, true).show()
        }

        btnStart.setOnClickListener {
            val min = input.text.toString().toIntOrNull()
            if (min == null || min < Scheduler.MIN_MINUTOS) {
                input.error = "Mínimo de ${Scheduler.MIN_MINUTOS} minutos"
                return@setOnClickListener
            }
            Scheduler.salvarPausa(this, pausaOn.isChecked, ini, fim)
            Alarme.definir(this, modoAlarme.isChecked)
            Scheduler.iniciar(this, min)
            atualizar()
        }
        btnStop.setOnClickListener {
            Scheduler.parar(this)
            atualizar()
        }
        findViewById<Button>(R.id.mais).setOnClickListener {
            Scheduler.addCopo(this, 1); atualizar()
        }
        findViewById<Button>(R.id.menos).setOnClickListener {
            Scheduler.addCopo(this, -1); atualizar()
        }
    }

    override fun onResume() {
        super.onResume()
        atualizar()
    }

    private fun atualizar() {
        status.text = if (Scheduler.ativo(this)) {
            val pausa = if (Scheduler.pausaOn(this))
                "\n🌙 Pausa das ${Scheduler.hhmm(Scheduler.pausaIni(this))} às ${Scheduler.hhmm(Scheduler.pausaFim(this))}"
            else ""
            val modo = if (Alarme.ativo(this)) "\n⏰ Modo despertador" else ""
            "✅ Ativo: lembrete a cada ${Scheduler.intervalo(this)} min$pausa$modo"
        } else "⏸️ Desativado"
        hoje.text = Scheduler.textoHoje(this)
        historico.text = Scheduler.textoHistorico(this)
    }
}
