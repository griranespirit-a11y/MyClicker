package com.spirit.myclicker

import android.os.Handler
import android.os.Looper

class FishingController(
    private val recordingManager: RecordingManager,
    private val playbackManager: PlaybackManager
) {
    private val handler = Handler(Looper.getMainLooper())
    private var fishing = false
    private var wasPlaying = false
    private var delayBetweenCasts = 5000L

    private val task = object : Runnable {
        override fun run() {
            if (!fishing) return
            if (!playbackManager.isPlaying()) {
                if (wasPlaying) {
                    wasPlaying = false
                    handler.postDelayed(this, delayBetweenCasts)
                    return
                }
                playbackManager.startPlayback()
                wasPlaying = true
            }
            handler.postDelayed(this, 100L)
        }
    }

    fun startFishing() {
        if (fishing || recordingManager.getRecordingCount() == 0) return
        fishing = true
        wasPlaying = false
        handler.post(task)
    }

    fun stopFishing() {
        fishing = false
        handler.removeCallbacks(task)
        playbackManager.stopPlayback()
    }

    fun isFishing() = fishing
}
