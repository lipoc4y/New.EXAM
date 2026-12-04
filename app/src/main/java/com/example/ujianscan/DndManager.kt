package com.example.ujianscan

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.appcompat.app.AlertDialog

/**
 * Mode Jangan Ganggu: selama Exambro dibuka, notifikasi dan dering telepon dibisukan
 * (mode "Alarm saja"). Saat Exambro ditutup/ke latar belakang, pengaturan lama dikembalikan.
 * Membutuhkan izin "Akses Jangan Ganggu" yang diberikan pengguna di Pengaturan.
 */
object DndManager {
    private const val KEY_ENABLED = "dnd_enabled"
    private const val KEY_PREV = "dnd_prev"
    private const val KEY_ASKED = "dnd_asked"
    private var foreground = false

    private fun nm(c: Context) =
        c.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun isEnabled(c: Context): Boolean = Prefs.get(c).getBoolean(KEY_ENABLED, true)

    fun setEnabled(c: Context, on: Boolean) {
        Prefs.get(c).edit().putBoolean(KEY_ENABLED, on).apply()
        refresh(c)
    }

    fun hasAccess(c: Context): Boolean = nm(c).isNotificationPolicyAccessGranted

    fun askedBefore(c: Context): Boolean = Prefs.get(c).getBoolean(KEY_ASKED, false)

    fun markAsked(c: Context) {
        Prefs.get(c).edit().putBoolean(KEY_ASKED, true).apply()
    }

    fun setForeground(c: Context, fg: Boolean) {
        foreground = fg
        refresh(c)
    }

    fun refresh(c: Context) {
        val app = c.applicationContext
        val p = Prefs.get(app)
        val want = foreground && isEnabled(app) && hasAccess(app)
        val engaged = p.contains(KEY_PREV)
        if (want && !engaged) {
            p.edit().putInt(KEY_PREV, nm(app).currentInterruptionFilter).apply()
            nm(app).setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        } else if (!want && engaged) {
            val prev = p.getInt(KEY_PREV, NotificationManager.INTERRUPTION_FILTER_ALL)
            p.edit().remove(KEY_PREV).apply()
            if (hasAccess(app)) {
                val restore = if (prev == NotificationManager.INTERRUPTION_FILTER_UNKNOWN)
                    NotificationManager.INTERRUPTION_FILTER_ALL else prev
                nm(app).setInterruptionFilter(restore)
            }
        }
    }

    fun requestAccess(act: Activity) {
        AlertDialog.Builder(act)
            .setTitle("Izin Mode Jangan Ganggu")
            .setMessage(
                "Agar notifikasi dan telepon masuk dibisukan selama ujian, Exambro memerlukan " +
                    "izin \"Akses Jangan Ganggu\". Buka pengaturan dan aktifkan untuk Exambro?"
            )
            .setPositiveButton("Buka Pengaturan") { _, _ ->
                act.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            }
            .setNegativeButton("Nanti", null)
            .show()
    }
}
