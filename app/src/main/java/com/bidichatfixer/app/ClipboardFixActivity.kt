package com.bidichatfixer.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast

class ClipboardFixActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return

        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = clipboard.primaryClip
        val text = if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0).coerceToText(this)?.toString()
        } else {
            null
        }

        if (!text.isNullOrBlank()) {
            val mode = Prefs.getMode(this)
            val keepMath = Prefs.getKeepMath(this)
            val fixed = BidiTransformer.transformText(text, mode, keepMath)
            clipboard.setPrimaryClip(ClipData.newPlainText("BidiChatFixer", fixed))
            Toast.makeText(this, "✓ انجام شد", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "متنی در کلیپ‌بورد نیست", Toast.LENGTH_SHORT).show()
        }

        finish()
    }
}
