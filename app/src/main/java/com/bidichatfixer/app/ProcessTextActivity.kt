package com.bidichatfixer.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

class ProcessTextActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
        val isReadOnly = intent.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, false)

        if (!text.isNullOrBlank()) {
            val mode = Prefs.getMode(this)
            val keepMath = Prefs.getKeepMath(this)
            val fixed = BidiTransformer.transformText(text, mode, keepMath)

            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("BidiChatFixer", fixed))

            if (!isReadOnly) {
                val resultIntent = Intent()
                resultIntent.putExtra(Intent.EXTRA_PROCESS_TEXT, fixed)
                setResult(RESULT_OK, resultIntent)
                Toast.makeText(this, "✓ انجام شد", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "✓ اصلاح و کپی شد", Toast.LENGTH_SHORT).show()
            }
        }

        finish()
    }
}
