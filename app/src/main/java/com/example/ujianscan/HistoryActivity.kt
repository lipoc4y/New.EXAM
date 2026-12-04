package com.example.ujianscan

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog

class HistoryActivity : BaseActivity() {

    private val items = mutableListOf<HistoryEntry>()
    private lateinit var adapter: ArrayAdapter<HistoryEntry>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        adapter = object : ArrayAdapter<HistoryEntry>(
            this, R.layout.item_history, R.id.tvUrl, items
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent)
                val e = getItem(position)!!
                v.findViewById<TextView>(R.id.tvUrl).text = e.url
                v.findViewById<ImageButton>(R.id.btnCopy).setOnClickListener { copyLink(e.url) }
                return v
            }
        }

        val lv = findViewById<ListView>(R.id.lvHistory)
        lv.adapter = adapter
        lv.emptyView = findViewById(R.id.tvEmpty)
        lv.setOnItemClickListener { _, _, pos, _ ->
            ExamLauncher.open(this, items[pos].url, "Riwayat")
        }

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<ImageButton>(R.id.btnClear).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Hapus semua riwayat?")
                .setMessage("Seluruh riwayat scan dan akses link akan dihapus.")
                .setPositiveButton("Hapus") { _, _ ->
                    HistoryStore.clear(this)
                    reload()
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    private fun reload() {
        items.clear()
        items.addAll(HistoryStore.all(this))
        adapter.notifyDataSetChanged()
    }

    private fun copyLink(url: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Link", url))
        // Android 13+ sudah menampilkan pemberitahuan sendiri
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(this, "Link disalin", Toast.LENGTH_SHORT).show()
        }
    }
}
