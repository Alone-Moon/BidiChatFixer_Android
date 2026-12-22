package com.bidichatfixer.app

import java.util.regex.Pattern

enum class FixMode(val id: Int) {
    EMBED(0),
    MARKS(1),
    REORDER(2);

    companion object {
        fun fromId(id: Int): FixMode = values().firstOrNull { it.id == id } ?: EMBED
    }
}

object BidiTransformer {
    private const val LRM = '\u200E'
    private const val RLM = '\u200F'
    private const val LRE = '\u202A'
    private const val RLE = '\u202B'
    private const val PDF = '\u202C'

    private val stripControlsRe = Regex("[\u200E\u200F\u202A-\u202E\u2066-\u2069]")
    private val rtlLetterRe = Regex("[\u0600-\u065F\u066A-\u06EF\u06FA-\u06FF\u0750-\u077F\u08A0-\u08FF\uFB50-\uFDFF\uFE70-\uFEFF]")
    private val ltrLetterRe = Regex("[A-Za-z]")
    private val digitRe = Regex("[0-9\u0660-\u0669\u06F0-\u06F9]")
    private val persianPunctRe = Regex("[،؛؟]")
    private val mathOpRe = Regex("[+\\-*/=<>^_]")
    private val listPrefixPattern = Pattern.compile("^(\\s*)([0-9\\u0660-\\u0669\\u06F0-\\u06F9]+\\s*[\\-\\u2013.:_)]+)(.*)$", Pattern.DOTALL)
    private val listPrefixSplitPattern = Pattern.compile("^([0-9\\u0660-\\u0669\\u06F0-\\u06F9]+)([\\-\\u2013.:_)]+)$")

    private data class Run(val type: String, var text: String, val isListPrefix: Boolean = false)

    private fun isRtlLetter(ch: Char): Boolean {
        val s = ch.toString()
        return rtlLetterRe.containsMatchIn(s) && !persianPunctRe.containsMatchIn(s)
    }

    private fun isPersianPunct(ch: Char): Boolean = persianPunctRe.containsMatchIn(ch.toString())

    private fun hasRtl(str: String): Boolean = str.any { isRtlLetter(it) }

    private fun tokenizeLine(line: String, keepMath: Boolean): List<Run> {
        val runsOut = mutableListOf<Run>()
        var src = line

        if (hasRtl(line)) {
            val m = listPrefixPattern.matcher(line)
            if (m.matches()) {
                val ws = m.group(1) ?: ""
                val prefix = m.group(2) ?: ""
                if (ws.isNotEmpty()) runsOut.add(Run("ws", ws))
                runsOut.add(Run("ltr", prefix, isListPrefix = true))
                src = m.group(3) ?: ""
            }
        }

        val parts = mutableListOf<Run>()
        var idx = 0
        while (idx < src.length) {
            val ch = src[idx]
            if (ch.isWhitespace()) {
                val sb = StringBuilder()
                while (idx < src.length && src[idx].isWhitespace()) sb.append(src[idx++])
                parts.add(Run("ws", sb.toString()))
                continue
            }
            if (isRtlLetter(ch) || isPersianPunct(ch)) {
                val sb = StringBuilder()
                while (idx < src.length && (isRtlLetter(src[idx]) || isPersianPunct(src[idx]))) {
                    sb.append(src[idx++])
                }
                parts.add(Run("rtl", sb.toString()))
                continue
            }
            val lsb = StringBuilder()
            while (idx < src.length && !src[idx].isWhitespace() && !isRtlLetter(src[idx]) && !isPersianPunct(src[idx])) {
                lsb.append(src[idx++])
            }
            parts.add(Run("ltr", lsb.toString()))
        }

        val merged = mutableListOf<Run>()
        var k = 0
        while (k < parts.size) {
            val p = parts[k]
            if (merged.isEmpty()) {
                merged.add(Run(p.type, p.text, p.isListPrefix))
                k++
                continue
            }
            val last = merged.last()
            if (p.type == "ws") {
                val next = if (k + 1 < parts.size) parts[k + 1] else null
                if (next != null && last.type == next.type && (last.type == "rtl" || (last.type == "ltr" && keepMath))) {
                    last.text = last.text + p.text + next.text
                    k += 2
                    continue
                }
                merged.add(Run("ws", p.text))
                k++
                continue
            }
            if (last.type == p.type) {
                last.text += p.text
            } else {
                merged.add(Run(p.type, p.text, p.isListPrefix))
            }
            k++
        }

        runsOut.addAll(merged)
        return runsOut
    }

    fun transformLine(rawLine: String, mode: FixMode, keepMath: Boolean): String {
        val line = stripControlsRe.replace(rawLine, "")
        if (line.isBlank()) return line

        val rtlPresent = hasRtl(line)
        val ltrPresent = ltrLetterRe.containsMatchIn(line)
        val digitPresent = digitRe.containsMatchIn(line)

        if (!rtlPresent) {
            return when (mode) {
                FixMode.EMBED -> "$LRE$line$PDF"
                FixMode.MARKS -> "$LRM$line$LRM"
                FixMode.REORDER -> line
            }
        }

        if (!ltrPresent && !digitPresent && !mathOpRe.containsMatchIn(line)) {
            return when (mode) {
                FixMode.EMBED -> "$RLE$line$PDF"
                FixMode.MARKS -> "$RLM$line$RLM"
                FixMode.REORDER -> line
            }
        }

        val runs = tokenizeLine(line, keepMath)

        if (mode == FixMode.EMBED) {
            val sb = StringBuilder().append(RLE)
            for (run in runs) {
                when {
                    run.type == "ws" -> sb.append(run.text)
                    run.type == "rtl" -> sb.append(RLM).append(run.text).append(RLM)
                    run.isListPrefix -> sb.append(RLM).append(run.text).append(RLM)
                    else -> sb.append(LRE).append(run.text).append(PDF)
                }
            }
            return sb.append(PDF).toString()
        }

        if (mode == FixMode.MARKS) {
            val sb = StringBuilder().append(RLM)
            for (run in runs) {
                when {
                    run.type == "ws" || run.type == "rtl" -> sb.append(run.text)
                    run.isListPrefix -> sb.append(RLM).append(run.text).append(RLM)
                    else -> sb.append(LRM).append(run.text).append(LRM)
                }
            }
            return sb.append(RLM).toString()
        }

        val chunks = mutableListOf<Run>()
        var i = 0
        while (i < runs.size) {
            val cur = runs[i]
            if (cur.isListPrefix) {
                val next = if (i + 1 < runs.size) runs[i + 1] else null
                val next2 = if (i + 2 < runs.size) runs[i + 2] else null
                if (next != null && next.type == "rtl") {
                    chunks.add(Run("rtl", cur.text + next.text))
                    i += 2
                    continue
                }
                if (next != null && next.type == "ws" && next2 != null && next2.type == "rtl") {
                    chunks.add(Run("rtl", cur.text + next.text + next2.text))
                    i += 3
                    continue
                }
            }
            chunks.add(cur)
            i++
        }

        val rsb = StringBuilder()
        for (chunk in chunks.asReversed()) {
            if (chunk.isListPrefix) {
                val m = listPrefixSplitPattern.matcher(chunk.text)
                if (m.matches()) {
                    rsb.append(m.group(2)).append(m.group(1))
                    continue
                }
            }
            rsb.append(chunk.text)
        }
        return rsb.toString()
    }

    fun transformText(text: String, mode: FixMode, keepMath: Boolean): String {
        if (text.isEmpty()) return text
        return text.replace("\r\n", "\n")
            .replace("\r", "\n")
            .split("\n")
            .joinToString("\n") { transformLine(it, mode, keepMath) }
    }
}
