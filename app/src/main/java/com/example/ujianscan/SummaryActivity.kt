package com.example.ujianscan

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.OnBackPressedCallback

/** Ringkasan Sesi Ujian: tanggal ujian dan durasi pengerjaan, tampil setelah keluar dari ujian. */
class SummaryActivity : BaseActivity() {

    companion object {
        const val EXTRA_START = "summary_start"
        const val EXTRA_END = "summary_end"

        fun formatDuration(millis: Long): String {
            val total = if (millis < 0) 0L else millis / 1000
            val h = total / 3600
            val m = (total % 3600) / 60
            val s = total % 60
            val parts = mutableListOf<String>()
            if (h > 0) parts.add("$h jam")
            if (m > 0) parts.add("$m menit")
            if (s > 0 || parts.isEmpty()) parts.add("$s detik")
            return parts.joinToString(" ")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_summary)

        val now = System.currentTimeMillis()
        val start = intent.getLongExtra(EXTRA_START, now)
        val end = intent.getLongExtra(EXTRA_END, now)

        findViewById<TextView>(R.id.tvDate).text = TimeUtil.format("d MMM yyyy", start)
        findViewById<TextView>(R.id.tvDuration).text = formatDuration(end - start)

        findViewById<Button>(R.id.btnHome).setOnClickListener { goHome() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goHome()
        })
    }

    private fun goHome() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
        finish()
    }
}
