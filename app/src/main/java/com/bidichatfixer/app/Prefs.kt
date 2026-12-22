package com.bidichatfixer.app

import android.content.Context

object Prefs {
    private const val PREF_NAME = "bidi_chat_fixer_prefs"
    private const val KEY_MODE = "mode"
    private const val KEY_KEEP_MATH = "keep_math"

    fun getMode(context: Context): FixMode {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return FixMode.fromId(sp.getInt(KEY_MODE, FixMode.EMBED.id))
    }

    fun setMode(context: Context, mode: FixMode) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_MODE, mode.id)
            .apply()
    }

    fun getKeepMath(context: Context): Boolean {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return sp.getBoolean(KEY_KEEP_MATH, true)
    }

    fun setKeepMath(context: Context, keepMath: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_KEEP_MATH, keepMath)
            .apply()
    }
}
