package com.spirit.myclicker

import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView

class OverlayManager(
    private val service: ClickService,
    private val playback: PlaybackManager,
    private val fishing: FishingController,
    private val editor: TimelineEditor
) {
    private val wm = service.getSystemService(WindowManager::class.java)
    private var view: LinearLayout? = null
    private var list: ScrollView? = null

    fun show() {
        if (view != null) return
        val layout = LinearLayout(service).apply { orientation = LinearLayout.VERTICAL }

        fun add(label: String, action: () -> Unit) {
            val button = Button(service).apply {
                text = label
                minHeight = 0
                minimumHeight = 0
                setPadding(0, 0, 0, 0)
                setOnClickListener { action() }
            }
            layout.addView(button, LinearLayout.LayoutParams(180, 84))
        }

        add("REC") { closeEditor(); service.startCapture() }
        add("SAVE") { service.stopCapture() }
        add("PLAY") { closeEditor(); service.stopCapture(); fishing.stopFishing(); playback.startPlayback() }
        add("LOOP") { closeEditor(); service.stopCapture(); fishing.startFishing() }
        add("STOP") { service.stopCapture(); fishing.stopFishing() }
        add("EDIT") { service.stopCapture(); fishing.stopFishing(); showEditor() }
        add("CLOSE") { service.stopCapture(); fishing.stopFishing(); service.disableSelf() }

        val params = WindowManager.LayoutParams(-2, -2,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT)
        params.gravity = Gravity.START or Gravity.CENTER_VERTICAL
        wm.addView(layout, params)
        view = layout
    }

    private fun showEditor() {
        closeEditor()
        val rows = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xEE222222.toInt())
        }
        fun row(label: String, action: () -> Unit) {
            rows.addView(Button(service).apply {
                text = label
                setOnClickListener { action() }
            })
        }
        row("BACK") { closeEditor() }
        editor.gestures().forEachIndexed { i, g ->
            row("DELETE ${i + 1}  (${g[0].time / 1000.0}s)") {
                editor.delete(i)
                showEditor()
            }
        }
        val scroll = ScrollView(service)
        scroll.addView(rows)
        wm.addView(scroll, WindowManager.LayoutParams(600, -1,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT))
        list = scroll
    }

    private fun closeEditor() {
        list?.let { wm.removeView(it) }
        list = null
    }

    fun hide() {
        closeEditor()
        view?.let { wm.removeView(it) }
        view = null
    }
}
