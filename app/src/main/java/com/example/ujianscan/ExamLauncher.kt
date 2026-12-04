package com.example.ujianscan

import android.content.Context
import android.content.Intent
import android.widget.Toast

object ExamLauncher {
    /** Membuka halaman ujian. source: "Scan", "Link", "Pintasan", atau "Riwayat". */
    fun open(context: Context, raw: String, source: String): Boolean {
        val url = UrlUtil.normalize(raw)
        if (url == null) {
            Toast.makeText(context, "Link tidak valid. Periksa kembali link atau barcode.", Toast.LENGTH_LONG).show()
            return false
        }
        if (!NetUtil.isOnline(context)) {
            Toast.makeText(context, "Tidak ada koneksi internet. Aplikasi ini hanya bisa dipakai online.", Toast.LENGTH_LONG).show()
            return false
        }
        context.startActivity(
            Intent(context, ExamActivity::class.java)
                .putExtra(ExamActivity.EXTRA_URL, url)
                .putExtra(ExamActivity.EXTRA_SOURCE, source)
        )
        return true
    }
}
