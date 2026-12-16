package com.spirit.myclicker

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent

class PlaybackManager(
    private val service: AccessibilityService,
    private val recordingManager: RecordingManager
) {
    private val handler = Handler(Looper.getMainLooper())
    private var points: List<RecordingManager.TouchPoint> = emptyList()
    private var playing = false
    private var run = 0

    fun startPlayback() {
        if (playing) return
        points = recordingManager.getRecordedTouches()
        if (points.isEmpty()) return
        playing = true
        next(0, 0L, run)
    }

    private fun next(from: Int, lastEnd: Long, id: Int) {
        if (id != run) return
        var i = from
        while (i < points.size && points[i].action != MotionEvent.ACTION_DOWN) i++
        if (i >= points.size) {
            stopPlayback()
            return
        }
        val start = points[i]
        val path = Path().apply { moveTo(start.x.coerceAtLeast(0f), start.y.coerceAtLeast(0f)) }
        var end = start.time
        i++
        while (i < points.size && points[i].action != MotionEvent.ACTION_DOWN) {
            val p = points[i++]
            path.lineTo(p.x.coerceAtLeast(0f), p.y.coerceAtLeast(0f))
            end = p.time
            if (p.action == MotionEvent.ACTION_UP) break
        }
        val wait = if (lastEnd == 0L) 0L else (start.time - lastEnd).coerceAtLeast(0L)
        val duration = (end - start.time).coerceIn(1L, 59000L)

        handler.postDelayed({
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0L, duration))
                .build()
            val sent = service.dispatchGesture(gesture,
                object : AccessibilityService.GestureResultCallback() {
                    override fun onCompleted(g: GestureDescription) = next(i, end, id)
                    override fun onCancelled(g: GestureDescription) {
                        if (id == run) stopPlayback()
                    }
                }, handler)
            if (!sent) stopPlayback()
        }, wait)
    }

    fun stopPlayback() {
        run++
        playing = false
        handler.removeCallbacksAndMessages(null)
    }

    fun isPlaying() = playing
    fun release() = stopPlayback()
}

