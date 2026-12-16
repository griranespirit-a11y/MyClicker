package com.spirit.myclicker

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

// الخدمة: هي اللي كتربط كلشي
class ClickService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val recording = RecordingManager()
    private lateinit var storage: StorageManager
    private lateinit var playback: PlaybackManager
    private lateinit var fishing: FishingController
    private lateinit var overlay: OverlayManager
    private var capture: View? = null

    private val wm get() = getSystemService(WINDOW_SERVICE) as WindowManager

    override fun onServiceConnected() {
        storage = StorageManager(this)
        storage.load(recording)
        playback = PlaybackManager(this, recording)
        fishing = FishingController(recording, playback)
        overlay = OverlayManager(this, playback, fishing,
            TimelineEditor(recording, storage))
        overlay.show()
    }

    fun startCapture() {
        stopCapture()
        fishing.stopFishing()
        playback.stopPlayback()
        recording.startRecording()

        val view = View(this)
        view.setBackgroundColor(0x22FF0000)
        val params = WindowManager.LayoutParams(
            -1, -1,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        var path = Path()
        var down = 0L
        view.setOnTouchListener { _, e ->
            recording.recordTouch(e)
            val x = e.rawX.coerceAtLeast(0f)
            val y = e.rawY.coerceAtLeast(0f)
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    down = e.eventTime
                    path = Path().apply { moveTo(x, y) }
                }
                MotionEvent.ACTION_MOVE -> path.lineTo(x, y)
                MotionEvent.ACTION_UP ->
                    passThrough(path, (e.eventTime - down).coerceIn(1L, 59000L), params)
            }
            true
        }
        wm.addView(view, params)
        capture = view
        // نرجعو الأزرار فوق طبقة التسجيل
        overlay.hide()
        overlay.show()
    }

    // كنوصلو اللمسة للعبة
    private fun passThrough(path: Path, duration: Long, params: WindowManager.LayoutParams) {
        val view = capture ?: return
        val flag = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        params.flags = params.flags or flag
        wm.updateViewLayout(view, params)

        fun restore() {
            if (capture !== view) return
            params.flags = params.flags and flag.inv()
            wm.updateViewLayout(view, params)
        }

        handler.postDelayed({
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0L, duration))
                .build()
            val sent = dispatchGesture(gesture, object : AccessibilityService.GestureResultCallback() {
                override fun onCompleted(g: GestureDescription) = restore()
                override fun onCancelled(g: GestureDescription) = restore()
            }, handler)
            if (!sent) restore()
        }, 100L)
    }

    fun stopCapture() {
        val view = capture ?: return
        capture = null
        wm.removeView(view)
        recording.stopRecording()
        storage.save(recording)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        stopCapture()
        if (::overlay.isInitialized) { fishing.stopFishing(); overlay.hide() }
        super.onDestroy()
    }
}

