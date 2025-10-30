package com.example.odometerv7.util

import android.content.Context
import android.graphics.Rect
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HistoryItem(
    val originalPath: String,
    val cropPath: String,
    val text: String,
    val confidence: Float,
    val bbox: Rect?,
    val timestamp: Date
)

class HistoryStore(private val context: Context) {

    private val file = File(context.filesDir, "history.json")
    private val maxItems = 5

    fun readAll(): List<HistoryItem> {
        if (!file.exists()) return emptyList()
        val arr = JSONArray(file.readText())
        val out = mutableListOf<HistoryItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(
                HistoryItem(
                    originalPath = o.getString("originalPath"),
                    cropPath = o.optString("cropPath", ""),
                    text = o.optString("text", ""),
                    confidence = o.optDouble("confidence", 0.0).toFloat(),
                    bbox = o.optJSONObject("bbox")?.let {
                        Rect(it.getInt("l"), it.getInt("t"), it.getInt("r"), it.getInt("b"))
                    },
                    timestamp = Date(o.optLong("ts", 0L).takeIf { it > 0 } ?: System.currentTimeMillis())
                )
            )
        }
        return out
    }

    fun append(
        originalPath: String,
        cropPath: String,
        bbox: Rect?,
        text: String,
        confidence: Float
    ) {
        val list = readAll().toMutableList()
        list.add(0, HistoryItem(originalPath, cropPath, text, confidence, bbox, Date()))
        while (list.size > maxItems) {
            val removed = list.removeLast()
            // best-effort: clean up removed images
            runCatching { File(removed.cropPath).delete() }
        }
        // write
        val arr = JSONArray()
        list.forEach { item ->
            val o = JSONObject()
                .put("originalPath", item.originalPath)
                .put("cropPath", item.cropPath)
                .put("text", item.text)
                .put("confidence", item.confidence.toDouble())
                .put("ts", item.timestamp.time)
            item.bbox?.let { bb ->
                o.put("bbox", JSONObject().put("l", bb.left).put("t", bb.top).put("r", bb.right).put("b", bb.bottom))
            }
            arr.put(o)
        }
        file.writeText(arr.toString())
    }
}
