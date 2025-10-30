package com.example.odometerv7.ui

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class SelectionOverlayView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private var startX = -1f
    private var startY = -1f
    private var endX = -1f
    private var endY = -1f

    private val rectPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = Color.YELLOW
        isAntiAlias = true
    }
    private val shadePaint = Paint().apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#66000000")
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x; startY = event.y
                endX = startX; endY = startY
                invalidate(); return true
            }
            MotionEvent.ACTION_MOVE -> {
                endX = event.x; endY = event.y
                invalidate(); return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                endX = event.x; endY = event.y
                invalidate(); return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (startX < 0 || startY < 0 || endX < 0 || endY < 0) return
        val l = min(startX, endX)
        val t = min(startY, endY)
        val r = max(startX, endX)
        val b = max(startY, endY)
        // Shade outside
        canvas.drawRect(0f, 0f, width.toFloat(), t, shadePaint)
        canvas.drawRect(0f, t, l, b, shadePaint)
        canvas.drawRect(r, t, width.toFloat(), b, shadePaint)
        canvas.drawRect(0f, b, width.toFloat(), height.toFloat(), shadePaint)
        // Draw border
        canvas.drawRect(l, t, r, b, rectPaint)
    }

    fun getSelectionRect(): Rect? {
        if (startX < 0 || startY < 0 || endX < 0 || endY < 0) return null
        val l = min(startX, endX).toInt()
        val t = min(startY, endY).toInt()
        val r = max(startX, endX).toInt()
        val b = max(startY, endY).toInt()
        if (abs(r - l) < 10 || abs(b - t) < 10) return null
        return Rect(l, t, r, b)
    }
}
