package com.bidichatfixer.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val modeGroup = findViewById<RadioGroup>(R.id.modeGroup)
        val rbEmbed = findViewById<RadioButton>(R.id.rbEmbed)
        val rbMarks = findViewById<RadioButton>(R.id.rbMarks)
        val rbReorder = findViewById<RadioButton>(R.id.rbReorder)
        val cbKeepMath = findViewById<CheckBox>(R.id.cbKeepMath)
        val etInput = findViewById<EditText>(R.id.etInput)
        val btnFixCopy = findViewById<Button>(R.id.btnFixCopy)

        when (Prefs.getMode(this)) {
            FixMode.EMBED -> rbEmbed.isChecked = true
            FixMode.MARKS -> rbMarks.isChecked = true
            FixMode.REORDER -> rbReorder.isChecked = true
        }
        cbKeepMath.isChecked = Prefs.getKeepMath(this)

        modeGroup.setOnCheckedChangeListener { _, checkedId ->
            val next = when (checkedId) {
                R.id.rbMarks -> FixMode.MARKS
                R.id.rbReorder -> FixMode.REORDER
                else -> FixMode.EMBED
            }
            Prefs.setMode(this, next)
        }

        cbKeepMath.setOnCheckedChangeListener { _, isChecked ->
            Prefs.setKeepMath(this, isChecked)
        }

        btnFixCopy.setOnClickListener {
            val raw = etInput.text?.toString().orEmpty()
            if (raw.isBlank()) {
                Toast.makeText(this, "ابتدا متنی بنویسید", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val fixed = BidiTransformer.transformText(raw, Prefs.getMode(this), Prefs.getKeepMath(this))
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("BidiChatFixer", fixed))
            Toast.makeText(this, "✓ انجام شد", Toast.LENGTH_SHORT).show()
        }
    }
}
