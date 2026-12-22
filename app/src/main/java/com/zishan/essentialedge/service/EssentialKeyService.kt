package com.zishan.essentialedge.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.zishan.essentialedge.data.PrefsRepository
import com.zishan.essentialedge.model.GestureType
import com.zishan.essentialedge.overlay.EdgeOverlayController

class EssentialKeyService : AccessibilityService() {

    private lateinit var prefs: PrefsRepository
    private lateinit var executor: ActionExecutor
    private lateinit var overlay: EdgeOverlayController

    private val handler = Handler(Looper.getMainLooper())

    private var isKeyDown = false
    private var longPressTriggered = false
    private var tapCount = 0

    private val longPressRunnable = Runnable {
        if (isKeyDown) {
            longPressTriggered = true
            tapCount = 0
            dispatchGesture(GestureType.LONG)
        }
    }

    private val singleTapRunnable = Runnable {
        if (tapCount == 1) {
            tapCount = 0
            dispatchGesture(GestureType.SINGLE)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = PrefsRepository(this)
        executor = ActionExecutor(this)
        overlay = EdgeOverlayController(this)

        serviceInfo = serviceInfo.apply {
            flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        }
        isRunning = true
        Log.d(TAG, "Service connected. targetKeyCode=${prefs.targetKeyCode}, targetScanCode=${prefs.targetScanCode}")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean {
        Log.d(TAG, "action=${event.action} keyCode=${event.keyCode} scanCode=${event.scanCode} repeat=${event.repeatCount}")

        if (!matchesTargetKey(event)) return false

        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount > 0) return true
                isKeyDown = true
                longPressTriggered = false
                handler.removeCallbacks(singleTapRunnable)
                handler.removeCallbacks(longPressRunnable)
                handler.postDelayed(longPressRunnable, prefs.longPressHoldMs)
                return true
            }

            KeyEvent.ACTION_UP -> {
                isKeyDown = false
                handler.removeCallbacks(longPressRunnable)

                if (longPressTriggered) {
                    longPressTriggered = false
                    return true
                }

                tapCount += 1
                if (tapCount == 2) {
                    handler.removeCallbacks(singleTapRunnable)
                    tapCount = 0
                    dispatchGesture(GestureType.DOUBLE)
                } else {
                    handler.postDelayed(singleTapRunnable, prefs.doubleTapWindowMs)
                }
                return true
            }
        }
        return false
    }

    private fun matchesTargetKey(event: KeyEvent): Boolean {
        val targetKey = prefs.targetKeyCode
        val targetScan = prefs.targetScanCode
        val keyMatch = targetKey < 0 || event.keyCode == targetKey
        val scanMatch = targetScan < 0 || event.scanCode == targetScan
        return keyMatch && scanMatch && (targetKey >= 0 || targetScan >= 0)
    }

    private fun dispatchGesture(type: GestureType) {
        val config = prefs.getGestureConfig(type)
        Log.d(TAG, "Gesture=$type task=${config.task} scenario=${config.scenario}")
        val feedback = executor.execute(config)
        if (feedback != null) {
            overlay.pulse(
                color = feedback.colorInt,
                yFraction = prefs.buttonYFraction,
                icon = feedback.icon,
                label = feedback.label
            )
        }
    }

    override fun onDestroy() {
        isRunning = false
        handler.removeCallbacksAndMessages(null)
        if (::overlay.isInitialized) overlay.detach()
        if (::executor.isInitialized) executor.release()
        super.onDestroy()
    }

    companion object {
        const val TAG = "ESSENTIAL_KEY"

        @Volatile
        var isRunning: Boolean = false
            private set
    }
}