package com.example.ujianscan

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : BaseActivity() {

    private lateinit var etLink: EditText

    private val scanLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val text = result.data?.getStringExtra(ScannerActivity.EXTRA_RESULT)
            if (text != null) ExamLauncher.open(this, text, "Scan")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etLink = findViewById(R.id.etLink)

        val startScan = { scanLauncher.launch(Intent(this, ScannerActivity::class.java)) }
        findViewById<Button>(R.id.btnScan).setOnClickListener { startScan() }
        findViewById<ImageButton>(R.id.btnScanTop).setOnClickListener { startScan() }
        findViewById<ImageButton>(R.id.btnScanField).setOnClickListener { startScan() }
        findViewById<Button>(R.id.btnOpen).setOnClickListener {
            ExamLauncher.open(this, etLink.text.toString(), "Link")
        }
        findViewById<ImageButton>(R.id.btnHistory).setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        // Minta izin Jangan Ganggu satu kali saja saat pertama dibuka
        if (DndManager.isEnabled(this) && !DndManager.hasAccess(this) && !DndManager.askedBefore(this)) {
            DndManager.markAsked(this)
            DndManager.requestAccess(this)
        }
    }
}
