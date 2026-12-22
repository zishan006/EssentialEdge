package com.zishan.essentialedge.ui

import android.app.NotificationManager
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.zishan.essentialedge.R
import com.zishan.essentialedge.data.PrefsRepository
import com.zishan.essentialedge.databinding.ActivityMainBinding
import com.zishan.essentialedge.databinding.ItemGestureRowBinding
import com.zishan.essentialedge.model.GestureType
import com.zishan.essentialedge.overlay.EdgeOverlayController
import com.zishan.essentialedge.service.EssentialKeyService

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: PrefsRepository
    private lateinit var overlayController: EdgeOverlayController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootScroll) { view, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(top = sysBars.top, bottom = sysBars.bottom)
            insets
        }

        prefs = PrefsRepository(this)
        overlayController = EdgeOverlayController(this)

        setupStatusStrip()
        setupGestureRows()
        setupBezelCalibration()
        setupTimingSliders()
        setupPermissionsSection()
    }

    override fun onResume() {
        super.onResume()
        refreshStatusAndPermissions()
        refreshGestureRows()
    }

    override fun onDestroy() {
        overlayController.detach()
        super.onDestroy()
    }

    private fun setupStatusStrip() {
        binding.statusStrip.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun setupGestureRows() {
        binding.rowSingle.root.setOnClickListener { openConfigSheet(GestureType.SINGLE) }
        binding.rowDouble.root.setOnClickListener { openConfigSheet(GestureType.DOUBLE) }
        binding.rowLong.root.setOnClickListener { openConfigSheet(GestureType.LONG) }
    }

    private fun openConfigSheet(type: GestureType) {
        val current = prefs.getGestureConfig(type)
        GestureConfigBottomSheet(
            initial = current,
            onColorPreview = { color ->
                overlayController.pulse(color.colorInt, prefs.buttonYFraction)
            },
            onSave = { updated ->
                prefs.saveGestureConfig(updated)
                refreshGestureRows()
            }
        ).show(supportFragmentManager, "gesture_config_${type.key}")
    }

    private fun refreshGestureRows() {
        bindGestureRow(binding.rowSingle, GestureType.SINGLE)
        bindGestureRow(binding.rowDouble, GestureType.DOUBLE)
        bindGestureRow(binding.rowLong, GestureType.LONG)
    }

    private fun bindGestureRow(row: ItemGestureRowBinding, type: GestureType) {
        val cfg = prefs.getGestureConfig(type)
        row.tvGestureTitle.text = type.label
        row.tvGestureTask.text = cfg.task.label
        row.tvGestureScenario.text = cfg.scenario.shortLabel
        row.viewColorDot.backgroundTintList = ColorStateList.valueOf(cfg.color.colorInt)
    }

    private fun setupBezelCalibration() {
        val pct = (prefs.buttonYFraction * 100).toInt()
        binding.seekYOffset.progress = pct
        binding.tvYOffsetValue.text = "${pct}%"

        binding.seekYOffset.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                binding.tvYOffsetValue.text = "${progress}%"
                if (fromUser) {
                    prefs.buttonYFraction = progress / 100f
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                val color = prefs.getGestureConfig(GestureType.SINGLE).color.colorInt
                overlayController.pulse(color, prefs.buttonYFraction)
            }
        })

        binding.btnPreviewEdge.setOnClickListener {
            val color = prefs.getGestureConfig(GestureType.SINGLE).color.colorInt
            overlayController.pulse(color, prefs.buttonYFraction)
        }
    }

    private fun setupTimingSliders() {
        // Double-Tap: 150ms .. 600ms (progress 0..450)
        val dtInitial = prefs.doubleTapWindowMs.toInt()
        binding.seekDoubleTap.progress = (dtInitial - 150).coerceIn(0, 450)
        binding.tvDoubleTapMs.text = "${dtInitial}ms"
        binding.seekDoubleTap.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val ms = 150 + progress
                binding.tvDoubleTapMs.text = "${ms}ms"
                if (fromUser) prefs.doubleTapWindowMs = ms.toLong()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        // Long-Press: 250ms .. 1000ms (progress 0..750)
        val lpInitial = prefs.longPressHoldMs.toInt()
        binding.seekLongPress.progress = (lpInitial - 250).coerceIn(0, 750)
        binding.tvLongPressMs.text = "${lpInitial}ms"
        binding.seekLongPress.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val ms = 250 + progress
                binding.tvLongPressMs.text = "${ms}ms"
                if (fromUser) prefs.longPressHoldMs = ms.toLong()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
    }

    private fun setupPermissionsSection() {
        binding.permOverlay.tvPermName.text = "Display Over Other Apps"
        binding.permOverlay.root.setOnClickListener {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        }

        binding.permDnd.tvPermName.text = "Do Not Disturb Policy"
        binding.permDnd.root.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }

        binding.permAccessibility.tvPermName.text = "Accessibility Key Engine"
        binding.permAccessibility.root.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun refreshStatusAndPermissions() {
        val armed = EssentialKeyService.isRunning
        binding.statusLabel.text = if (armed) "ARMED" else "DISARMED"
        val dotColor = ContextCompat.getColor(
            this,
            if (armed) R.color.indicator_armed else R.color.indicator_disarmed
        )
        binding.statusDot.backgroundTintList = ColorStateList.valueOf(dotColor)

        val overlayOk = Settings.canDrawOverlays(this)
        val dndOk = getSystemService(NotificationManager::class.java)
            .isNotificationPolicyAccessGranted

        bindPermState(binding.permOverlay.tvPermStatus, overlayOk)
        bindPermState(binding.permDnd.tvPermStatus, dndOk)
        bindPermState(binding.permAccessibility.tvPermStatus, armed)
    }

    private fun bindPermState(view: android.widget.TextView, granted: Boolean) {
        view.text = if (granted) "GRANTED" else "REQUIRED"
        view.setTextColor(
            ContextCompat.getColor(
                this,
                if (granted) R.color.text_primary else R.color.text_secondary
            )
        )
    }
}