package com.bonasoms.macro

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Path
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class MacroAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val actions = mutableListOf<MacroAction>()
    private var recording = false
    private var playing = false
    private var paused = false
    private var index = 0
    private var completedLoops = 0
    private var repeatCount = 1
    private var speed = 1f
    private var lastEventAt = 0L
    private var receiver: BroadcastReceiver? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        loadActions()
        val filter = IntentFilter().apply {
            addAction(ACTION_RECORD); addAction(ACTION_STOP_RECORD)
            addAction(ACTION_PLAY); addAction(ACTION_PAUSE)
            addAction(ACTION_RESUME); addAction(ACTION_STOP)
            addAction(ACTION_CALL_PAUSE)
        }
        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    ACTION_RECORD -> startRecording()
                    ACTION_STOP_RECORD -> stopRecording()
                    ACTION_PLAY -> startPlayback(
                        intent.getIntExtra("repeat", 1),
                        intent.getFloatExtra("speed", 1f)
                    )
                    ACTION_PAUSE, ACTION_CALL_PAUSE -> { paused = true; showStatus("Paused") }
                    ACTION_RESUME -> { paused = false; if (playing) playNext() }
                    ACTION_STOP -> stopPlayback()
                }
            }
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED)
        else registerReceiver(receiver, filter)
        createNotification()
        showStatus("Accessibility service ready")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!recording || event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_CLICKED &&
            event.eventType != AccessibilityEvent.TYPE_VIEW_LONG_CLICKED) return
        val source = event.source ?: return
        val rect = android.graphics.Rect()
        source.getBoundsInScreen(rect)
        source.recycle()
        if (rect.isEmpty) return
        val now = System.currentTimeMillis()
        val delay = if (lastEventAt == 0L) 250L else (now - lastEventAt).coerceIn(80L, 5000L)
        lastEventAt = now
        actions.add(MacroAction(rect.exactCenterX(), rect.exactCenterY(), delay))
        saveActions()
        showStatus("Recording • ${actions.size} actions")
    }

    private fun startRecording() {
        stopPlayback()
        actions.clear()
        lastEventAt = 0L
        recording = true
        saveActions()
        showStatus("Recording started")
    }

    private fun stopRecording() {
        recording = false
        saveActions()
        showStatus("Recording saved • ${actions.size} actions")
    }

    private fun startPlayback(repeats: Int, playbackSpeed: Float) {
        loadActions()
        if (actions.isEmpty()) { showStatus("No actions recorded"); return }
        recording = false
        stopPlayback()
        repeatCount = repeats.coerceAtLeast(0)
        speed = playbackSpeed.coerceIn(1f, 5f)
        completedLoops = 0
        index = 0
        playing = true
        paused = false
        showStatus("Playback started")
        playNext()
    }

    private fun playNext() {
        if (!playing || paused) return
        if (index >= actions.size) {
            completedLoops++
            if (repeatCount != 0 && completedLoops >= repeatCount) {
                stopPlayback()
                showStatus("Playback completed")
                return
            }
            index = 0
        }
        val item = actions[index++]
        val path = Path().apply { moveTo(item.x, item.y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 55))
            .build()
        val delay = (item.delayMs / speed).toLong().coerceAtLeast(35L)
        handler.postDelayed({
            if (playing && !paused) {
                dispatchGesture(gesture, null, null)
                handler.postDelayed({ playNext() }, 90L)
            }
        }, delay)
    }

    private fun stopPlayback() {
        playing = false
        paused = false
        handler.removeCallbacksAndMessages(null)
        showStatus("Playback stopped")
    }

    private fun saveActions() {
        val packed = actions.joinToString(";") { "${it.x},${it.y},${it.delayMs}" }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("actions", packed).apply()
    }

    private fun loadActions() {
        if (actions.isNotEmpty()) return
        val packed = getSharedPreferences(PREFS, MODE_PRIVATE).getString("actions", "") ?: ""
        packed.split(";").filter { it.isNotBlank() }.forEach { row ->
            val p = row.split(",")
            if (p.size >= 3) runCatching {
                actions.add(MacroAction(p[0].toFloat(), p[1].toFloat(), p[2].toLong()))
            }
        }
    }

    private fun createNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel("macro_status", "Macro status", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun showStatus(message: String) {
        if (Build.VERSION.SDK_INT >= 26) {
            val notification = Notification.Builder(this, "macro_status")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("BONA Macro")
                .setContentText(message)
                .setOngoing(playing || recording)
                .build()
            getSystemService(NotificationManager::class.java).notify(41, notification)
        }
    }

    override fun onInterrupt() {
        recording = false
        stopPlayback()
    }

    override fun onDestroy() {
        receiver?.let { runCatching { unregisterReceiver(it) } }
        stopPlayback()
        super.onDestroy()
    }

    companion object {
        const val PREFS = "bona_macro"
        const val ACTION_RECORD = "com.bonasoms.macro.RECORD"
        const val ACTION_STOP_RECORD = "com.bonasoms.macro.STOP_RECORD"
        const val ACTION_PLAY = "com.bonasoms.macro.PLAY"
        const val ACTION_PAUSE = "com.bonasoms.macro.PAUSE"
        const val ACTION_RESUME = "com.bonasoms.macro.RESUME"
        const val ACTION_STOP = "com.bonasoms.macro.STOP"
        const val ACTION_CALL_PAUSE = "com.bonasoms.macro.CALL_PAUSE"
    }
}