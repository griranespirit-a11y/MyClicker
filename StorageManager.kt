package com.spirit.myclicker

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class StorageManager(context: Context) {
    private val prefs = context.getSharedPreferences("MyClicker", Context.MODE_PRIVATE)

    fun save(manager: RecordingManager) {
        val array = JSONArray()
        for (p in manager.getRecordedTouches()) {
            array.put(JSONObject().put("x", p.x.toDouble()).put("y", p.y.toDouble())
                .put("time", p.time).put("action", p.action))
        }
        prefs.edit().putString("recording", array.toString()).apply()
    }

    fun load(manager: RecordingManager) {
        val array = JSONArray(prefs.getString("recording", "[]"))
        val points = (0 until array.length()).map {
            val o = array.getJSONObject(it)
            RecordingManager.TouchPoint(o.getDouble("x").toFloat(),
                o.getDouble("y").toFloat(), o.getLong("time"), o.getInt("action"))
        }
        manager.loadRecordedTouches(points)
    }
}
