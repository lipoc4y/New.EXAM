package com.example.ujianscan

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Waktu Indonesia: WIB (default), WITA, atau WIT mengikuti zona waktu HP. */
object TimeUtil {
    private val localeId = Locale("id", "ID")

    fun zone(): TimeZone = when (TimeZone.getDefault().id) {
        "Asia/Makassar", "Asia/Ujung_Pandang" -> TimeZone.getTimeZone("Asia/Makassar")
        "Asia/Jayapura" -> TimeZone.getTimeZone("Asia/Jayapura")
        else -> TimeZone.getTimeZone("Asia/Jakarta")
    }

    fun label(): String = when (zone().id) {
        "Asia/Makassar" -> "WITA"
        "Asia/Jayapura" -> "WIT"
        else -> "WIB"
    }

    fun format(pattern: String, millis: Long): String {
        val f = SimpleDateFormat(pattern, localeId)
        f.timeZone = zone()
        return f.format(Date(millis))
    }
}
