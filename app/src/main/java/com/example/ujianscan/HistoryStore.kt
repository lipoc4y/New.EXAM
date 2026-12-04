package com.example.ujianscan

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** end = 0 berarti belum tercatat selesai. */
data class HistoryEntry(
    val id: Long,
    val url: String,
    val source: String,
    val start: Long,
    val end: Long
)

object HistoryStore {
    private const val KEY = "history"
    private const val MAX = 200

    fun all(c: Context): MutableList<HistoryEntry> {
        val out = mutableListOf<HistoryEntry>()
        val arr = runCatching { JSONArray(Prefs.get(c).getString(KEY, "[]")) }.getOrNull() ?: return out
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                HistoryEntry(
                    o.optLong("id"), o.optString("url"), o.optString("source"),
                    o.optLong("start"), o.optLong("end")
                )
            )
        }
        return out
    }

    private fun save(c: Context, list: List<HistoryEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("id", it.id).put("url", it.url).put("source", it.source)
                    .put("start", it.start).put("end", it.end)
            )
        }
        Prefs.get(c).edit().putString(KEY, arr.toString()).apply()
    }

    /** Mencatat sesi baru (scan / link / pintasan / riwayat). Mengembalikan id sesi. */
    fun start(c: Context, url: String, source: String): Long {
        val now = System.currentTimeMillis()
        val list = all(c)
        list.add(0, HistoryEntry(now, url, source, now, 0L))
        while (list.size > MAX) list.removeAt(list.size - 1)
        save(c, list)
        return now
    }

    /** Menandai waktu selesai (dipanggil saat layar ujian ditutup / ditinggalkan). */
    fun finish(c: Context, id: Long) {
        val list = all(c)
        val idx = list.indexOfFirst { it.id == id }
        if (idx >= 0) {
            list[idx] = list[idx].copy(end = System.currentTimeMillis())
            save(c, list)
        }
    }

    fun clear(c: Context) {
        Prefs.get(c).edit().remove(KEY).apply()
    }
}
