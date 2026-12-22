package com.zishan.essentialedge.overlay

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.annotation.ColorInt
import com.zishan.essentialedge.model.EdgeIconType

class EdgeOverlayController(private val context: Context) {

    private val isA11yService = context is AccessibilityService
    // Must use the AccessibilityService context itself (not applicationContext) for TYPE_ACCESSIBILITY_OVERLAY
    private val hostContext: Context = if (isA11yService) context else context.applicationContext
    private val windowManager =
        hostContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeView: EdgeGlowView? = null

    fun pulse(
        @ColorInt color: Int,
        yFraction: Float,
        icon: EdgeIconType = EdgeIconType.NONE,
        label: String? = null
    ) {
        if (!isA11yService && !Settings.canDrawOverlays(context)) return

        mainHandler.post {
            val view = activeView ?: EdgeGlowView(hostContext).also { newView ->
                val stripWidthPx = (176 * hostContext.resources.displayMetrics.density).toInt()
                val windowType = if (isA11yService) {
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                } else {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                }

                @Suppress("DEPRECATION")
                val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED

                val params = WindowManager.LayoutParams(
                    stripWidthPx,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    windowType,
                    flags,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.END
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
                try {
                    windowManager.addView(newView, params)
                    activeView = newView
                } catch (e: Exception) {
                    Log.e("ESSENTIAL_KEY", "Overlay addView failed (type=$windowType)", e)
                    return@post
                }
            }

            view.trigger(color, yFraction, icon, label) {
                detach()
            }
        }
    }

    fun detach() {
        mainHandler.post {
            activeView?.let { view ->
                view.cancelAnimation()
                try {
                    windowManager.removeViewImmediate(view)
                } catch (_: Exception) {
                }
                activeView = null
            }
        }
    }
}