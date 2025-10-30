package com.example.odometerv7.ui

import android.os.Bundle
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import coil.load
import com.example.odometerv7.R
import com.example.odometerv7.util.HistoryStore
import java.text.SimpleDateFormat
import java.util.Locale
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter

class HistoryActivity : AppCompatActivity() {

    private val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        val listView = findViewById<ListView>(R.id.listView)
        val items = HistoryStore(this).readAll()
        listView.adapter = object : BaseAdapter() {
            override fun getCount() = items.size
            override fun getItem(position: Int) = items[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = convertView ?: layoutInflater.inflate(R.layout.item_history, parent, false)
                val item = items[position]
                v.findViewById<ImageView>(R.id.imgThumb).load(item.cropPath.ifEmpty { item.originalPath })
                v.findViewById<TextView>(R.id.txtReading).text = "Reading: ${item.text} (≈${"%.2f".format(item.confidence)})"
                v.findViewById<TextView>(R.id.txtWhen).text = fmt.format(item.timestamp)
                v.setOnClickListener {
                    // Tap to preview full original with bbox overlay
                    PreviewDialog.show(this@HistoryActivity, item)
                }
                return v
            }
        }
    }
}
