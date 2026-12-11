package com.bonasoms.macro

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*

class MainActivity : Activity() {
    private lateinit var repeatInput: EditText
    private lateinit var speedInput: EditText

    private fun command(action: String) {
        sendBroadcast(Intent(action).setPackage(packageName))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 12, 16)
        window.navigationBarColor = Color.rgb(12, 12, 16)
        requestOptionalPermissions()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 22)
            setBackgroundColor(Color.rgb(13, 14, 19))
        }
        fun text(value: String, size: Float, color: Int = Color.WHITE) =
            TextView(this).apply {
                this.text = value
                textSize = size
                setTextColor(color)
                setPadding(0, 10, 0, 10)
            }

        root.addView(text("BONA MACRO", 27f))
        root.addView(text("Screen action recorder • Android", 13f, Color.LTGRAY))
        root.addView(text("Repeat count  (0 = forever)", 14f))
        repeatInput = EditText(this).apply {
            setText("0")
            inputType = 2
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            hint = "0 = forever"
        }
        root.addView(repeatInput)
        root.addView(text("Playback speed  (1x–5x)", 14f))
        speedInput = EditText(this).apply {
            setText("1")
            inputType = 8194
            setTextColor(Color.WHITE)
        }
        root.addView(speedInput)

        fun button(label: String, color: Int, action: () -> Unit) {
            val b = Button(this).apply {
                text = label
                setTextColor(Color.WHITE)
                setBackgroundColor(color)
                setOnClickListener { action() }
            }
            root.addView(b, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 7 })
        }

        button("ENABLE ACCESSIBILITY SERVICE", Color.rgb(55, 75, 125)) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        button("RECORD", Color.rgb(160, 45, 55)) {
            command(MacroAccessibilityService.ACTION_RECORD)
            toast("Recording requested")
        }
        button("STOP RECORDING / SAVE", Color.rgb(65, 65, 78)) {
            command(MacroAccessibilityService.ACTION_STOP_RECORD)
            toast("Save requested")
        }
        button("PLAY", Color.rgb(35, 125, 85)) {
            val count = repeatInput.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: 0
            val playbackSpeed = speedInput.text.toString().toFloatOrNull()?.coerceIn(1f, 5f) ?: 1f
            sendBroadcast(
                Intent(MacroAccessibilityService.ACTION_PLAY)
                    .setPackage(packageName)
                    .putExtra("repeat", count)
                    .putExtra("speed", playbackSpeed)
            )
        }
        button("PAUSE", Color.rgb(65, 75, 95)) { command(MacroAccessibilityService.ACTION_PAUSE) }
        button("RESUME", Color.rgb(55, 100, 85)) { command(MacroAccessibilityService.ACTION_RESUME) }
        button("STOP PLAYBACK", Color.rgb(75, 55, 55)) { command(MacroAccessibilityService.ACTION_STOP) }
        button("ALLOW FLOATING CONTROLS", Color.rgb(55, 75, 125)) {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        }
        button("SHOW FLOATING CONTROLS", Color.rgb(45, 90, 115)) {
            if (Build.VERSION.SDK_INT >= 23 && Settings.canDrawOverlays(this)) {
                startService(Intent(this, FloatingOverlayService::class.java))
            } else toast("Grant overlay permission first")
        }
        root.addView(text(
            "This version records click events exposed by Android accessibility. Some games and custom screens do not expose them.",
            12f, Color.LTGRAY
        ))
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun requestOptionalPermissions() {
        if (Build.VERSION.SDK_INT < 23) return
        val needed = mutableListOf<String>()
        if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.READ_PHONE_STATE)
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isNotEmpty()) requestPermissions(needed.toTypedArray(), 100)
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}