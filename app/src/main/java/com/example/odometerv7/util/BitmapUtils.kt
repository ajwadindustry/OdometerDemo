package com.example.odometerv7.util

import android.graphics.*
import android.widget.ImageView
import androidx.exifinterface.media.ExifInterface
import java.io.File

object BitmapUtils {

    fun decodeRotated(path: String): Bitmap? {
        val bm = BitmapFactory.decodeFile(path) ?: return null
        val degree = try {
            val exif = ExifInterface(path)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } catch (_: Exception) { 0 }
        return if (degree == 0) bm else {
            val m = Matrix().apply { postRotate(degree.toFloat()) }
            Bitmap.createBitmap(bm, 0, 0, bm.width, bm.height, m, true)
        }
    }

    /**
     * Map a rectangle drawn on the ImageView (with scaleType=fitCenter) back to the
     * coordinates of the underlying bitmap.
     */
    fun viewRectToBitmapRect(imageView: ImageView, bitmap: Bitmap, viewRect: Rect): Rect? {
        val ivWidth = imageView.width.toFloat()
        val ivHeight = imageView.height.toFloat()
        if (ivWidth <= 0f || ivHeight <= 0f) return null

        val bmWidth = bitmap.width.toFloat()
        val bmHeight = bitmap.height.toFloat()

        val scale = minOf(ivWidth / bmWidth, ivHeight / bmHeight)
        val dx = (ivWidth - bmWidth * scale) / 2f
        val dy = (ivHeight - bmHeight * scale) / 2f

        val left = ((viewRect.left - dx) / scale).toInt().coerceIn(0, bitmap.width - 1)
        val top = ((viewRect.top - dy) / scale).toInt().coerceIn(0, bitmap.height - 1)
        val right = ((viewRect.right - dx) / scale).toInt().coerceIn(left + 1, bitmap.width)
        val bottom = ((viewRect.bottom - dy) / scale).toInt().coerceIn(top + 1, bitmap.height)

        return if (right > left && bottom > top) Rect(left, top, right, bottom) else null
    }
}
