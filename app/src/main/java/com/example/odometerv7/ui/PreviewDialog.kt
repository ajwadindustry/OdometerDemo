package com.example.odometerv7.ui

import android.app.Dialog
import android.content.Context
import android.graphics.*
import android.widget.ImageView
import coil.load
import com.example.odometerv7.util.HistoryItem

object PreviewDialog {
    fun show(ctx: Context, item: HistoryItem) {
        val d = Dialog(ctx)
        val iv = ImageView(ctx)
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        d.setContentView(iv)
        d.window?.setLayout(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT
        )
        iv.load(item.originalPath) {
            listener(onSuccess = { _, _ ->
                // Optional: draw bbox overlay by composing into a bitmap if desired.
                // Keeping minimal for now—original image only.
            })
        }
        d.show()
    }
}
