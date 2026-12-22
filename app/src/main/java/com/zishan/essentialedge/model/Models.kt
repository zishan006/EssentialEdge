package com.zishan.essentialedge.model

import androidx.annotation.ColorInt

enum class GestureType(val key: String, val label: String) {
    SINGLE("single", "SINGLE TAP"),
    DOUBLE("double", "DOUBLE TAP"),
    LONG("long", "LONG PRESS")
}

enum class KeyTask(val label: String) {
    NONE("None"),
    RINGER_CYCLE("Ringer Cycle"),
    SILENT("Silent"),
    VIBRATE("Vibrate"),
    RING("Ring"),
    TORCH("Torch"),
    MEDIA_PLAY_PAUSE("Media Play / Pause"),
    CAMERA("Camera");

    fun isRingerTask(): Boolean =
        this == RINGER_CYCLE || this == SILENT || this == VIBRATE || this == RING

    companion object {
        fun fromName(name: String?): KeyTask =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}

enum class TriggerScenario(val label: String, val shortLabel: String) {
    ALWAYS("Always", "ALWAYS"),
    SCREEN_ON_ONLY("Screen On Only", "SCREEN ON"),
    SCREEN_OFF_ONLY("Screen Off Only", "SCREEN OFF"),
    IN_CALL_MEDIA_GUARD("In-Call / Media Guard", "CALL+MEDIA GUARD");

    companion object {
        fun fromName(name: String?): TriggerScenario =
            entries.firstOrNull { it.name == name } ?: ALWAYS
    }
}

enum class EdgeColor(val label: String, @ColorInt val colorInt: Int) {
    WHITE("White", 0xFFEAEAEA.toInt()),
    RED("Red", 0xFFD71921.toInt()),
    AMBER("Amber", 0xFFD98A2B.toInt()),
    CYAN("Cyan", 0xFF38B6C8.toInt()),
    MINT("Mint", 0xFF3DB882.toInt());

    companion object {
        fun fromName(name: String?): EdgeColor =
            entries.firstOrNull { it.name == name } ?: WHITE
    }
}

enum class EdgeIconType {
    NONE,
    VIBRATE,
    SILENT,
    RING
}

data class EdgeFeedback(
    @ColorInt val colorInt: Int,
    val icon: EdgeIconType = EdgeIconType.NONE,
    val label: String? = null
)

data class GestureConfig(
    val gesture: GestureType,
    val task: KeyTask,
    val scenario: TriggerScenario,
    val color: EdgeColor
)