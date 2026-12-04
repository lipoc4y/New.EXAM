package com.example.ujianscan

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    fun get(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences("exambro_prefs", Context.MODE_PRIVATE)
}
