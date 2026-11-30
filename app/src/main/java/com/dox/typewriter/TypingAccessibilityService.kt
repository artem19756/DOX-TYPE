package com.dox.typewriter

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.concurrent.atomic.AtomicBoolean

class TypingAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val busy = AtomicBoolean(false)
    private var target: AccessibilityNodeInfo? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val prefs = getSharedPreferences("dox_type", MODE_PRIVATE)
        if (event == null || !prefs.getBoolean("running", false)) return
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_CLICKED &&
            event.eventType != AccessibilityEvent.TYPE_VIEW_FOCUSED) return
        val source = event.source ?: return
        if (!source.isEditable) return
        target = AccessibilityNodeInfo.obtain(source)
        if (busy.compareAndSet(false, true)) handler.post { typeNext() }
    }

    private fun typeNext() {
        val prefs = getSharedPreferences("dox_type", MODE_PRIVATE)
        if (!prefs.getBoolean("running", false)) { busy.set(false); return }
        val text = prefs.getString("text", "") ?: ""
        val index = prefs.getInt("index", 0)
        val node = target
        if (node == null || !node.isEditable || index >= text.length) {
            if (index >= text.length) prefs.edit().putBoolean("running", false).apply()
            busy.set(false); return
        }
        try {
            val args = android.os.Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text.substring(0, index + 1))
            }
            if (!node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
                prefs.edit().putBoolean("running", false).apply(); busy.set(false); return
            }
            prefs.edit().putInt("index", index + 1).apply()
        } catch (_: Exception) {
            prefs.edit().putBoolean("running", false).apply(); busy.set(false); return
        }
        handler.postDelayed({ typeNext() }, prefs.getInt("delay", 50).toLong())
    }

    override fun onInterrupt() {
        handler.removeCallbacksAndMessages(null)
        getSharedPreferences("dox_type", MODE_PRIVATE).edit().putBoolean("running", false).apply()
        target = null; busy.set(false)
    }
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null); target = null; super.onDestroy()
    }
}