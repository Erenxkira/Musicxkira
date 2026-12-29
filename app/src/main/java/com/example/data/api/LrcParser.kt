package com.example.data.api

import com.example.data.model.LyricLine

object LrcParser {
    private val TIMESTAMP_REGEX = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    fun parseSynced(rawLrc: String?): List<LyricLine> {
        if (rawLrc.isNullOrBlank()) return emptyList()
        val result = mutableListOf<LyricLine>()

        rawLrc.lineSequence().forEach { rawLine ->
            val matches = TIMESTAMP_REGEX.findAll(rawLine).toList()
            if (matches.isEmpty()) return@forEach

            val text = rawLine.replace(TIMESTAMP_REGEX, "").trim()
            if (text.isEmpty()) return@forEach

            matches.forEach { match ->
                val minutes = match.groupValues[1].toLongOrNull() ?: return@forEach
                val seconds = match.groupValues[2].toLongOrNull() ?: return@forEach
                val fracRaw = match.groupValues[3]
                val millis = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val timeMs = minutes * 60_000L + seconds * 1_000L + millis
                result.add(LyricLine(timeMs = timeMs, text = text))
            }
        }

        return result.sortedBy { it.timeMs }
    }

    fun parsePlain(rawPlain: String?): List<String> {
        if (rawPlain.isNullOrBlank()) return emptyList()
        return rawPlain
            .lines()
            .map { it.trim() }
            .dropWhile { it.isEmpty() }
            .dropLastWhile { it.isEmpty() }
    }

    /**
     * Strips common remix/feat/parenthetical tags from Audius titles to improve LRCLIB match rates.
     */
    fun cleanTrackTitle(title: String): String {
        return title
            .replace(Regex("""\s*[\(\[][^\)\]]*(?:feat|ft|official|audio|video|lyrics|hq|master|prod|out now|free download)[^\)\]]*[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+-\s+.*$"""), "")
            .trim()
            .ifBlank { title.trim() }
    }
}
