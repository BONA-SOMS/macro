package com.bonasoms.macro

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout

class FloatingOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var panel: LinearLayout? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        if (panel != null) return START_STICKY
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8,8,8,8)
            setBackgroundColor(0xEE171820.toInt())
        }
        fun add(label: String, action: String) {
            panel?.addView(Button(this).apply {
                text = label
                setOnClickListener { sendBroadcast(Intent(action).setPackage(packageName)) }
            })
        }
        add("PAUSE", MacroAccessibilityService.ACTION_PAUSE)
        add("RESUME", MacroAccessibilityService.ACTION_RESUME)
        add("STOP", MacroAccessibilityService.ACTION_STOP)
        val type = if (android.os.Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(190, WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.END; x = 12; y = 180
        }
        windowManager?.addView(panel, params)
        return START_STICKY
    }
    override fun onDestroy() {
        panel?.let { runCatching { windowManager?.removeView(it) } }
        panel = null; super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}