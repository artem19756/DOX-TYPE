package com.dox.typewriter

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class AutoTyperKeyboardService : InputMethodService() {
    private val prefs by lazy { getSharedPreferences("dox_type", Context.MODE_PRIVATE) }
    private val handler = Handler(Looper.getMainLooper())
    private var source = ""
    private var position = 0
    private var segmentEnd = 0
    private var typing = false
    private var status: TextView? = null
    private var startButton: Button? = null
    private val segmentLimit = 280

    override fun onCreate() {
        super.onCreate()
        source = prefs.getString("draft", "") ?: ""
        position = prefs.getInt("position", 0).coerceIn(0, source.length)
    }

    override fun onCreateInputView(): View {
        source = prefs.getString("draft", "") ?: ""
        position = prefs.getInt("position", 0).coerceIn(0, source.length)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            setBackgroundColor(Color.rgb(10, 10, 13))
        }
        root.addView(TextView(this).apply {
            text = "DOX TYPE  •  @doxebe"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(5), 0, dp(5), dp(7))
        })
        status = TextView(this).apply {
            textSize = 12f
            setTextColor(0xFFB7B7C2.toInt())
            text = statusText()
            setPadding(dp(5), 0, dp(5), dp(8))
        }
        root.addView(status)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        startButton = makeButton("ПЕЧАТЬ") { startCurrentSegment() }
        row.addView(startButton, LinearLayout.LayoutParams(0, dp(46), 1f))
        val pause = makeButton("ПАУЗА") { pauseTyping() }
        row.addView(pause, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = dp(6) })
        val next = makeButton("ДАЛЬШЕ") { continueNextSegment() }
        row.addView(next, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = dp(6) })
        root.addView(row)
        root.addView(TextView(this).apply {
            text = "После фрагмента отправь сообщение вручную, очисти поле и нажми «ДАЛЬШЕ»."
            textSize = 10f
            setTextColor(0xFF777780.toInt())
            setPadding(dp(5), dp(7), dp(5), 0)
        })
        return root
    }

    private fun startCurrentSegment() {
        if (typing) return
        source = prefs.getString("draft", "") ?: ""
        if (source.isBlank()) { setStatus("Сначала сохрани текст в приложении"); return }
        if (position >= source.length) {
            position = 0
            prefs.edit().putInt("position", 0).apply()
        }
        typeSegment()
    }

    private fun continueNextSegment() {
        if (typing) return
        source = prefs.getString("draft", "") ?: ""
        if (source.isBlank()) { setStatus("Сначала сохрани текст в приложении"); return }
        if (position >= source.length) { setStatus("Текст закончился"); return }
        typeSegment()
    }

    private fun typeSegment() {
        if (currentInputConnection == null) { setStatus("Открой поле ввода Telegram"); return }
        val start = position
        var end = (start + segmentLimit).coerceAtMost(source.length)
        if (end < source.length) {
            val boundary = source.lastIndexOf(' ', end)
            if (boundary > start + segmentLimit / 2) end = boundary + 1
        }
        segmentEnd = end
        typing = true
        setStatus("Печатаю фрагмент…")
        updateButtons()
        typeNextCharacter()
    }

    private fun typeNextCharacter() {
        if (!typing) return
        if (position >= segmentEnd || position >= source.length) {
            typing = false
            prefs.edit().putInt("position", position).apply()
            setStatus(if (position >= source.length) "Готово • весь текст напечатан" else "Фрагмент готов • отправь вручную")
            updateButtons()
            return
        }
        val character = source.substring(position, position + 1)
        val inserted = currentInputConnection?.commitText(character, 1) ?: false
        if (!inserted) {
            typing = false
            setStatus("Поле ввода недоступно • нажми ПЕЧАТЬ")
            updateButtons()
            return
        }
        position++
        prefs.edit().putInt("position", position).apply()
        val delay = prefs.getInt("delay", 55).coerceIn(10, 500)
        handler.postDelayed({ typeNextCharacter() }, delay.toLong())
    }

    private fun pauseTyping() {
        typing = false
        handler.removeCallbacksAndMessages(null)
        prefs.edit().putInt("position", position).apply()
        setStatus("Пауза • позиция сохранена")
        updateButtons()
    }

    private fun updateButtons() {
        startButton?.text = if (typing) "ПЕЧАТАЮ…" else "ПЕЧАТЬ"
        startButton?.isEnabled = !typing
    }

    private fun statusText(): String = if (source.isBlank()) "Сохрани текст в приложении" else "Готово к печати • " + position + "/" + source.length
    private fun setStatus(value: String) { status?.text = value }
    private fun makeButton(label: String, click: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(0xFF25252D.toInt())
            cornerRadius = dp(13).toFloat()
        }
        setOnClickListener { click() }
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        source = prefs.getString("draft", "") ?: ""
        position = prefs.getInt("position", 0).coerceIn(0, source.length)
    }

    override fun onDestroy() {
        typing = false
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}