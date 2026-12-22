package com.zishan.essentialedge.service

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.util.Log
import android.view.KeyEvent
import com.zishan.essentialedge.model.EdgeColor
import com.zishan.essentialedge.model.EdgeFeedback
import com.zishan.essentialedge.model.EdgeIconType
import com.zishan.essentialedge.model.GestureConfig
import com.zishan.essentialedge.model.GestureType
import com.zishan.essentialedge.model.KeyTask
import com.zishan.essentialedge.model.TriggerScenario

class ActionExecutor(private val context: Context) {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val keyguardManager = context.getSystemService(KeyguardManager::class.java)
    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var backCameraId: String? = null
    @Volatile
    private var torchEnabled: Boolean = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == backCameraId) {
                torchEnabled = enabled
            }
        }
    }

    init {
        backCameraId = findBackFlashCameraId()
        try {
            cameraManager.registerTorchCallback(torchCallback, null)
        } catch (e: Exception) {
            Log.w(TAG, "TorchCallback registration failed", e)
        }
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        try {
            cameraManager.unregisterTorchCallback(torchCallback)
        } catch (_: Exception) {
        }
    }

    fun shouldExecute(config: GestureConfig): Boolean {
        if (config.task == KeyTask.NONE) return false
        val isScreenOn = powerManager.isInteractive

        return when (config.scenario) {
            TriggerScenario.ALWAYS -> true
            TriggerScenario.SCREEN_ON_ONLY -> isScreenOn
            TriggerScenario.SCREEN_OFF_ONLY -> !isScreenOn
            TriggerScenario.IN_CALL_MEDIA_GUARD -> {
                val mode = audioManager.mode
                val inCall = mode == AudioManager.MODE_IN_CALL ||
                    mode == AudioManager.MODE_IN_COMMUNICATION ||
                    mode == AudioManager.MODE_RINGTONE

                if (inCall && config.task.isRingerTask()) return false
                if (!isScreenOn && !audioManager.isMusicActive && config.task != KeyTask.TORCH) return false
                true
            }
        }
    }

    fun execute(config: GestureConfig): EdgeFeedback? {
        if (!shouldExecute(config)) return null

        if (config.task == KeyTask.RINGER_CYCLE) {
            return cycleRingerMode()
        }

        triggerHaptic(
            when (config.gesture) {
                GestureType.SINGLE -> VibrationEffect.EFFECT_CLICK
                GestureType.DOUBLE -> VibrationEffect.EFFECT_DOUBLE_CLICK
                GestureType.LONG -> VibrationEffect.EFFECT_HEAVY_CLICK
            }
        )

        return when (config.task) {
            KeyTask.NONE, KeyTask.RINGER_CYCLE -> null
            KeyTask.SILENT -> if (setRingerMode(AudioManager.RINGER_MODE_SILENT)) {
                EdgeFeedback(EdgeColor.RED.colorInt, EdgeIconType.SILENT, "SILENT")
            } else null
            KeyTask.VIBRATE -> if (setRingerMode(AudioManager.RINGER_MODE_VIBRATE)) {
                EdgeFeedback(EdgeColor.AMBER.colorInt, EdgeIconType.VIBRATE, "VIBRATE")
            } else null
            KeyTask.RING -> if (setRingerMode(AudioManager.RINGER_MODE_NORMAL)) {
                EdgeFeedback(EdgeColor.WHITE.colorInt, EdgeIconType.RING, "RING")
            } else null
            KeyTask.TORCH -> {
                toggleTorch()
                EdgeFeedback(config.color.colorInt)
            }
            KeyTask.MEDIA_PLAY_PAUSE -> {
                dispatchMediaPlayPause()
                EdgeFeedback(config.color.colorInt)
            }
            KeyTask.CAMERA -> {
                launchCamera()
                EdgeFeedback(config.color.colorInt)
            }
        }
    }

    private fun cycleRingerMode(): EdgeFeedback? {
        val nextMode = when (audioManager.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
            else -> AudioManager.RINGER_MODE_NORMAL
        }

        val haptic = when (nextMode) {
            AudioManager.RINGER_MODE_VIBRATE -> VibrationEffect.EFFECT_DOUBLE_CLICK
            AudioManager.RINGER_MODE_SILENT -> VibrationEffect.EFFECT_TICK
            else -> VibrationEffect.EFFECT_CLICK
        }
        triggerHaptic(haptic)

        if (!setRingerMode(nextMode)) return null

        return when (nextMode) {
            AudioManager.RINGER_MODE_VIBRATE ->
                EdgeFeedback(EdgeColor.AMBER.colorInt, EdgeIconType.VIBRATE, "VIBRATE")
            AudioManager.RINGER_MODE_SILENT ->
                EdgeFeedback(EdgeColor.RED.colorInt, EdgeIconType.SILENT, "SILENT")
            else ->
                EdgeFeedback(EdgeColor.WHITE.colorInt, EdgeIconType.RING, "RING")
        }
    }

    private fun setRingerMode(mode: Int): Boolean {
        if (mode == AudioManager.RINGER_MODE_SILENT) {
            return setSilentWithoutDnd()
        }
        return try {
            audioManager.ringerMode = mode
            if (mode == AudioManager.RINGER_MODE_NORMAL) {
                audioManager.adjustStreamVolume(
                    AudioManager.STREAM_RING,
                    AudioManager.ADJUST_UNMUTE,
                    0
                )
            }
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to update ringer mode", e)
            false
        }
    }

    private fun setSilentWithoutDnd(): Boolean {
        if (!notificationManager.isNotificationPolicyAccessGranted) {
            Log.w(TAG, "Policy access required for Silent mode")
            return false
        }

        val wasDndOff =
            notificationManager.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL

        return try {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_RING,
                AudioManager.ADJUST_MUTE,
                AudioManager.FLAG_REMOVE_SOUND_AND_VIBRATE
            )

            val landedSilent = audioManager.ringerMode == AudioManager.RINGER_MODE_SILENT
            val dndStillOff =
                notificationManager.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL

            if (landedSilent && (!wasDndOff || dndStillOff)) {
                return true
            }

            if (wasDndOff) {
                notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
                notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                mainHandler.postDelayed({
                    try {
                        notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
                    } catch (e: Exception) {
                        Log.e(TAG, "Zen bypass restore failed", e)
                    }
                }, 80L)
            } else {
                audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
            }
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to enter Silent mode", e)
            false
        }
    }

    private fun toggleTorch() {
        val camId = backCameraId ?: findBackFlashCameraId().also { backCameraId = it } ?: return
        try {
            cameraManager.setTorchMode(camId, !torchEnabled)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to toggle torch", e)
        }
    }

    private fun dispatchMediaPlayPause() {
        val now = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 0))
    }

    private fun launchCamera() {
        val action = if (keyguardManager.isKeyguardLocked) {
            MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE
        } else {
            MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA
        }
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to launch camera", e)
        }
    }

    private fun triggerHaptic(effectId: Int) {
        val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
        if (vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createPredefined(effectId))
        }
    }

    private fun findBackFlashCameraId(): String? {
        return try {
            cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val TAG = "ESSENTIAL_KEY"
    }
}