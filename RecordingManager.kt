package com.spirit.myclicker

import android.view.MotionEvent

class RecordingManager {
    class TouchPoint(val x: Float, val y: Float, val time: Long, val action: Int)

    private val touches = ArrayList<TouchPoint>()
    private var recording = false
    private var startTime = 0L

    fun startRecording() {
        touches.clear()
        startTime = System.currentTimeMillis()
        recording = true
    }

    fun stopRecording() { recording = false }

    fun recordTouch(e: MotionEvent) {
        if (!recording) return
        touches.add(TouchPoint(e.rawX, e.rawY,
            System.currentTimeMillis() - startTime, e.actionMasked))
    }

    fun getRecordingCount() = touches.size
    fun getRecordedTouches(): List<TouchPoint> = ArrayList(touches)

    fun loadRecordedTouches(points: List<TouchPoint>) {
        touches.clear()
        touches.addAll(points)
        recording = false
    }
}
