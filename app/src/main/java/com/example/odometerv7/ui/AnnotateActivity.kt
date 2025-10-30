package com.example.odometerv7.ui

import android.graphics.*
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import coil.load
import com.example.odometerv7.R
import com.example.odometerv7.ml.ParseqRunner
import com.example.odometerv7.util.BitmapUtils
import com.example.odometerv7.util.HistoryStore
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.concurrent.thread

class AnnotateActivity : AppCompatActivity() {

    companion object { const val EXTRA_IMAGE_PATH = "image_path" }

    private lateinit var imageView: ImageView
    private lateinit var overlay: SelectionOverlayView

    private lateinit var srcBitmap: Bitmap
    private lateinit var runner: ParseqRunner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_annotate)

        imageView = findViewById(R.id.imageView)
        overlay = findViewById(R.id.overlay)

        val path = intent.getStringExtra(EXTRA_IMAGE_PATH) ?: run { finish(); return }
        srcBitmap = BitmapUtils.decodeRotated(path) ?: run { finish(); return }
        imageView.load(srcBitmap)

        runner = ParseqRunner(this)

        findViewById<Button>(R.id.btnRun).setOnClickListener { runOcr(path) }
        findViewById<Button>(R.id.btnCancel).setOnClickListener { finish() }
    }

    private fun runOcr(originalPath: String) {
        val viewRect = overlay.getSelectionRect() ?: return
        // Map view-rect -> bitmap-rect using ImageView matrix
        val bmpRect = BitmapUtils.viewRectToBitmapRect(imageView, srcBitmap, viewRect)
            ?: return

        // Crop
        val crop = Bitmap.createBitmap(
            srcBitmap,
            bmpRect.left, bmpRect.top,
            bmpRect.width(), bmpRect.height()
        )

        // Save crop (for history preview)
        val cropsDir = File(filesDir, "crops").apply { mkdirs() }
        val name = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis())
        val cropFile = File(cropsDir, "crop_$name.jpg")
        FileOutputStream(cropFile).use { out ->
            crop.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }

        // Run OCR off main thread
        thread {
            val (digits, conf) = runner.inferDigits(crop)
            // Save result to history (ring size 5)
            HistoryStore(this).append(
                originalPath = originalPath,
                cropPath = cropFile.absolutePath,
                bbox = bmpRect,
                text = digits,
                confidence = conf
            )
            runOnUiThread {
                // After saving, open history so user can verify
                startActivity(android.content.Intent(this, HistoryActivity::class.java))
                finish()
            }
        }
    }
}
