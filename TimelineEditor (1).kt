package com.spirit.myclicker

import android.view.MotionEvent

class TimelineEditor(
    private val recording: RecordingManager,
    private val storage: StorageManager
) {
    // كل لمسة كاملة: من DOWN حتى DOWN اللي بعدها
    fun gestures(): List<List<RecordingManager.TouchPoint>> {
        val result = ArrayList<MutableList<RecordingManager.TouchPoint>>()
        for (p in recording.getRecordedTouches()) {
            if (p.action == MotionEvent.ACTION_DOWN) result.add(ArrayList())
            result.lastOrNull()?.add(p)
        }
        return result
    }

    fun delete(index: Int) {
        val list = gestures().toMutableList()
        if (index !in list.indices) return
        list.removeAt(index)
        recording.loadRecordedTouches(list.flatten())
        storage.save(recording)
    }
}
