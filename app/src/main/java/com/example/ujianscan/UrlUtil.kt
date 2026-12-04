package com.example.ujianscan

import android.net.Uri

object UrlUtil {
    /**
     * Menerima link apa saja (tidak harus Google Form).
     * Jika tanpa http/https, otomatis ditambah https://.
     * Skema lain (javascript:, file:, intent:, dll.) ditolak demi keamanan.
     */
    fun normalize(raw: String?): String? {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty() || s.contains(' ')) return null

        val hasScheme = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(s)
        val full = if (hasScheme) s else "https://$s"

        val uri = runCatching { Uri.parse(full) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return null
        if (uri.host.isNullOrEmpty()) return null
        return full
    }
}
