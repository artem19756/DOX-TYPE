package com.dox.typewriter

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("dox_type", Context.MODE_PRIVATE) }
    private lateinit var editor: EditText
    private lateinit var speedLabel: TextView
    private lateinit var templatesBox: LinearLayout
    private lateinit var speed: SeekBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 8, 10)
        window.navigationBarColor = Color.rgb(8, 8, 10)
        window.decorView.systemUiVisibility = 0
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(18))
            setBackgroundColor(Color.rgb(8, 8, 10))
        }
        root.addView(TextView(this).apply {
            text = "DOX TYPE"; textSize = 29f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif", Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "Auto by: @doxebe"; textSize = 13f; setTextColor(0xFFB5B5C0.toInt())
            setPadding(0, dp(3), 0, dp(22))
        })
        root.addView(section("ТЕКСТ И ШАБЛОНЫ"))
        editor = EditText(this).apply {
            setTextColor(Color.WHITE); setHintTextColor(0xFF777780.toInt())
            hint = "Напиши сообщение или выбери шаблон…"
            textSize = 16f; setPadding(dp(15), dp(13), dp(15), dp(13))
            setBackground(roundBg(0xFF19191F.toInt(), dp(18)))
            minLines = 4; maxLines = 7; gravity = Gravity.TOP
            setText(prefs.getString("draft", "") ?: "")
        }
        root.addView(editor, LinearLayout.LayoutParams(-1, dp(132)))
        val saveRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        saveRow.addView(action("＋ СОХРАНИТЬ ШАБЛОН", 0xFF292932.toInt()) { saveTemplate() }, LinearLayout.LayoutParams(0, dp(48), 1f))
        val picker = action("⌨ КЛАВИАТУРА", Color.WHITE, true) { showKeyboardPicker() }
        val p = LinearLayout.LayoutParams(0, dp(48), 1f); p.leftMargin = dp(8); saveRow.addView(picker, p)
        root.addView(saveRow)
        root.addView(section("МОИ ШАБЛОНЫ"))
        templatesBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(templatesBox)
        root.addView(section("СКОРОСТЬ ПЕЧАТИ"))
        speedLabel = TextView(this).apply { setTextColor(Color.WHITE); textSize = 14f }
        root.addView(speedLabel)
        speed = SeekBar(this).apply {
            max = 490; progress = (prefs.getInt("delay", 45) - 10).coerceIn(0, 490)
            progressTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { updateSpeed() }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) { prefs.edit().putInt("delay", delayValue()).apply() }
            })
        }
        root.addView(speed)
        root.addView(action("СОХРАНИТЬ ТЕКСТ", 0xFF25252D.toInt()) {
            prefs.edit().putString("draft", editor.text.toString()).putInt("delay", delayValue()).apply()
            Toast.makeText(this, "Текст сохранён для клавиатуры", Toast.LENGTH_SHORT).show()
        })
        root.addView(TextView(this).apply {
            text = "Включи DOX TYPE в настройках клавиатуры Android, затем выбери её в Telegram. Отправка выполняется только после нажатия кнопки на клавиатуре."
            textSize = 12f; setTextColor(0xFF85858F.toInt()); setPadding(2, dp(18), 2, 0)
        })
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
        updateSpeed()
        renderTemplates()
    }

    private fun saveTemplate() {
        val value = editor.text.toString()
        if (value.isBlank()) { Toast.makeText(this, "Сначала введи текст", Toast.LENGTH_SHORT).show(); return }
        val name = EditText(this).apply { hint = "Название шаблона"; setSingleLine(); setTextColor(Color.WHITE); setPadding(dp(12), dp(10), dp(12), dp(10)); setBackground(roundBg(0xFF202027.toInt(), dp(12))) }
        AlertDialog.Builder(this).setTitle("Новый шаблон").setView(name)
            .setPositiveButton("СОХРАНИТЬ") { _, _ ->
                val title = name.text.toString().trim().ifBlank { "Шаблон ${templateArray().length() + 1}" }
                val arr = templateArray()
                arr.put(JSONObject().put("name", title).put("text", value))
                prefs.edit().putString("templates", arr.toString()).putString("draft", value).apply()
                renderTemplates()
            }.setNegativeButton("ОТМЕНА", null).show()
    }

    private fun templateArray(): JSONArray = try { JSONArray(prefs.getString("templates", "[]")) } catch (_: Exception) { JSONArray() }

    private fun renderTemplates() {
        if (!::templatesBox.isInitialized) return
        templatesBox.removeAllViews()
        val arr = templateArray()
        if (arr.length() == 0) {
            templatesBox.addView(TextView(this).apply { text = "Пока нет сохранённых шаблонов"; setTextColor(0xFF777780.toInt()); textSize = 13f; setPadding(0, dp(4), 0, dp(8)) })
        }
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), dp(5), dp(8), dp(5)); background = roundBg(0xFF17171D.toInt(), dp(14)) }
            val load = TextView(this).apply {
                text = item.optString("name", "Шаблон") + "\n" + item.optString("text").take(55)
                setTextColor(Color.WHITE); textSize = 13f; setPadding(dp(4), dp(5), dp(4), dp(5))
                setOnClickListener { editor.setText(item.optString("text")); prefs.edit().putString("draft", item.optString("text")).apply() }
            }
            row.addView(load, LinearLayout.LayoutParams(0, -2, 1f))
            val del = TextView(this).apply { text = "✕"; textSize = 18f; setTextColor(0xFFFF7777.toInt()); setPadding(dp(12), dp(8), dp(8), dp(8))
                setOnClickListener { val next = JSONArray(); for (j in 0 until arr.length()) if (j != i) next.put(arr.get(j)); prefs.edit().putString("templates", next.toString()).apply(); renderTemplates() }
            }
            row.addView(del)
            val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(7); templatesBox.addView(row, lp)
        }
    }

    private fun showKeyboardPicker() {
        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        Toast.makeText(this, "Включи DOX TYPE, затем выбери его как клавиатуру", Toast.LENGTH_LONG).show()
    }
    private fun updateSpeed() { if (::speedLabel.isInitialized) speedLabel.text = "${delayValue()} мс между символами" }
    private fun delayValue() = speed.progress + 10
    private fun section(value: String) = TextView(this).apply { text = value; textSize = 11f; setTextColor(0xFF92929D.toInt()); typeface = Typeface.DEFAULT_BOLD; setPadding(2, dp(19), 2, dp(8)) }
    private fun action(value: String, bg: Int, dark: Boolean = false, click: () -> Unit) = Button(this).apply {
        text = value; textSize = 11f; isAllCaps = false; setTextColor(if (dark) Color.BLACK else Color.WHITE)
        background = roundBg(bg, dp(16)); setOnClickListener { click() }
    }
    private fun roundBg(color: Int, radius: Int) = android.graphics.drawable.GradientDrawable().apply { setColor(color); cornerRadius = radius.toFloat() }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}