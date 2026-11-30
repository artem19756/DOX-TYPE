package com.dox.typewriter

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("dox_type", Context.MODE_PRIVATE) }
    private lateinit var textInput: EditText
    private lateinit var speed: SeekBar
    private lateinit var speedLabel: TextView
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(9, 9, 9)
        window.navigationBarColor = Color.rgb(9, 9, 9)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(20))
            setBackgroundColor(Color.rgb(9, 9, 9))
        }
        root.addView(TextView(this).apply {
            text = "DOX TYPE"; textSize = 27f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "ANDROID AUTO TYPER  •  v1.0"; textSize = 11f; setTextColor(Color.LTGRAY); setPadding(0, dp(5), 0, dp(22))
        })
        root.addView(label("ТЕКСТ ДЛЯ ПЕЧАТИ"))
        textInput = EditText(this).apply {
            setTextColor(Color.WHITE); setHintTextColor(0xFF888888.toInt()); hint = "Введи текст здесь…"
            textSize = 16f; setPadding(dp(14), dp(12), dp(14), dp(12)); setBackgroundColor(0xFF202020.toInt())
            minLines = 5; gravity = Gravity.TOP; setText(prefs.getString("text", "") ?: "")
        }
        root.addView(textInput, LinearLayout.LayoutParams(-1, dp(150)))
        root.addView(label("СКОРОСТЬ ПЕЧАТИ"))
        speedLabel = TextView(this).apply { setTextColor(Color.WHITE); textSize = 15f }
        root.addView(speedLabel)
        speed = SeekBar(this).apply {
            max = 490; progress = (prefs.getInt("delay", 50) - 10).coerceIn(0, 490)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { updateSpeed() }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) { prefs.edit().putInt("delay", delayValue()).apply() }
            })
        }
        root.addView(speed); updateSpeed()
        status = TextView(this).apply {
            text = "Сначала включи службу специальных возможностей."; setTextColor(0xFFBDBDBD.toInt())
            textSize = 13f; setPadding(0, dp(16), 0, dp(12))
        }
        root.addView(status)
        root.addView(actionButton("ВКЛЮЧИТЬ ДОСТУП", 0xFF292929.toInt()) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        root.addView(actionButton("СОХРАНИТЬ И ПЕРЕЙТИ В TELEGRAM", Color.WHITE, true) {
            val value = textInput.text.toString()
            if (value.isBlank()) { status.text = "Сначала введи текст."; return@actionButton }
            prefs.edit().putString("text", value).putInt("delay", delayValue()).putBoolean("running", true).putInt("index", 0).apply()
            status.text = "Готово. Перейди в Telegram и коснись поля ввода."
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(textInput.windowToken, 0)
            val launch = packageManager.getLaunchIntentForPackage("org.telegram.messenger")
                ?: packageManager.getLaunchIntentForPackage("org.telegram.messenger.web")
            if (launch != null) startActivity(launch) else status.text = "Telegram не найден. Открой его вручную."
        })
        root.addView(actionButton("ПАУЗА / ОСТАНОВИТЬ", 0xFF292929.toInt()) {
            prefs.edit().putBoolean("running", false).apply(); status.text = "Автопечать остановлена."
        })
        root.addView(TextView(this).apply {
            text = "Как пользоваться: включи доступ → введи текст → перейди в Telegram → коснись поля сообщения. Автопечать вводит текст, но не отправляет его. Используй только в полях, где у тебя есть разрешение."
            textSize = 12f; setTextColor(0xFF888888.toInt()); setPadding(0, dp(18), 0, 0)
        })
        setContentView(ScrollView(this).apply { addView(root) })
    }
    private fun updateSpeed() { if (::speedLabel.isInitialized) speedLabel.text = "${delayValue()} мс между символами" }
    private fun delayValue() = speed.progress + 10
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun label(s: String) = TextView(this).apply {
        text = s; textSize = 11f; setTextColor(0xFF999999.toInt()); setPadding(0, dp(14), 0, dp(7)); typeface = Typeface.DEFAULT_BOLD
    }
    private fun actionButton(value: String, bg: Int, darkText: Boolean = false, action: () -> Unit) = Button(this).apply {
        text = value; textSize = 12f; isAllCaps = false
        setTextColor(if (darkText) Color.BLACK else Color.WHITE); setBackgroundColor(bg); setOnClickListener { action() }
        val lp = LinearLayout.LayoutParams(-1, dp(52)); lp.topMargin = dp(8); layoutParams = lp
    }
}