package com.zishan.essentialedge.data

import android.content.Context
import com.zishan.essentialedge.model.EdgeColor
import com.zishan.essentialedge.model.GestureConfig
import com.zishan.essentialedge.model.GestureType
import com.zishan.essentialedge.model.KeyTask
import com.zishan.essentialedge.model.TriggerScenario

class PrefsRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var targetKeyCode: Int
        get() = prefs.getInt(KEY_TARGET_KEY_CODE, DEFAULT_TARGET_KEY_CODE)
        set(value) = prefs.edit().putInt(KEY_TARGET_KEY_CODE, value).apply()

    var targetScanCode: Int
        get() = prefs.getInt(KEY_TARGET_SCAN_CODE, DEFAULT_TARGET_SCAN_CODE)
        set(value) = prefs.edit().putInt(KEY_TARGET_SCAN_CODE, value).apply()

    var doubleTapWindowMs: Long
        get() = prefs.getLong(KEY_DOUBLE_TAP_MS, DEFAULT_DOUBLE_TAP_MS)
        set(value) = prefs.edit().putLong(KEY_DOUBLE_TAP_MS, value.coerceIn(150L, 600L)).apply()

    var longPressHoldMs: Long
        get() = prefs.getLong(KEY_LONG_PRESS_MS, DEFAULT_LONG_PRESS_MS)
        set(value) = prefs.edit().putLong(KEY_LONG_PRESS_MS, value.coerceIn(250L, 1000L)).apply()

    var buttonYFraction: Float
        get() = prefs.getFloat(KEY_BUTTON_Y_FRACTION, DEFAULT_BUTTON_Y_FRACTION)
        set(value) = prefs.edit().putFloat(KEY_BUTTON_Y_FRACTION, value.coerceIn(0f, 1f)).apply()

    fun getGestureConfig(type: GestureType): GestureConfig {
        val defaultTask = when (type) {
            GestureType.SINGLE -> KeyTask.RINGER_CYCLE
            GestureType.DOUBLE -> KeyTask.TORCH
            GestureType.LONG -> KeyTask.SILENT
        }
        val defaultColor = when (type) {
            GestureType.SINGLE -> EdgeColor.WHITE
            GestureType.DOUBLE -> EdgeColor.AMBER
            GestureType.LONG -> EdgeColor.RED
        }
        val task = KeyTask.fromName(prefs.getString("${type.key}_task", defaultTask.name))
        val scenario = TriggerScenario.fromName(
            prefs.getString("${type.key}_scenario", TriggerScenario.ALWAYS.name)
        )
        val color = EdgeColor.fromName(prefs.getString("${type.key}_color", defaultColor.name))
        return GestureConfig(type, task, scenario, color)
    }

    fun saveGestureConfig(config: GestureConfig) {
        prefs.edit()
            .putString("${config.gesture.key}_task", config.task.name)
            .putString("${config.gesture.key}_scenario", config.scenario.name)
            .putString("${config.gesture.key}_color", config.color.name)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "essential_edge_prefs"

        const val DEFAULT_TARGET_KEY_CODE = 0
        const val DEFAULT_TARGET_SCAN_CODE = 250

        const val DEFAULT_DOUBLE_TAP_MS = 260L
        const val DEFAULT_LONG_PRESS_MS = 420L
        const val DEFAULT_BUTTON_Y_FRACTION = 0.54f

        private const val KEY_TARGET_KEY_CODE = "target_key_code"
        private const val KEY_TARGET_SCAN_CODE = "target_scan_code"
        private const val KEY_DOUBLE_TAP_MS = "double_tap_ms"
        private const val KEY_LONG_PRESS_MS = "long_press_ms"
        private const val KEY_BUTTON_Y_FRACTION = "button_y_fraction"
    }
}