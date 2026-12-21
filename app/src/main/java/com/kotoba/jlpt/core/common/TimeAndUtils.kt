package com.kotoba.jlpt.core.common

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

interface TimeProvider {
    fun nowMillis(): Long
    fun todayKey(): String
}

class SystemTimeProvider(
    private val timeZone: TimeZone = TimeZone.getDefault(),
) : TimeProvider {
    override fun nowMillis(): Long = System.currentTimeMillis()
    override fun todayKey(): String = DateUtils.formatLocalDay(nowMillis(), timeZone)
}

object DateUtils {
    const val DAY_MILLIS = 86_400_000L
    const val MINUTE_MILLIS = 60_000L

    fun formatLocalDay(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = timeZone
        return sdf.format(Date(epochMillis))
    }

    fun dayKeyOffset(baseEpochMillis: Long, daysOffset: Int, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone)
        cal.timeInMillis = baseEpochMillis
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return formatLocalDay(cal.timeInMillis, timeZone)
    }

    fun startOfDayMillis(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
        val cal = Calendar.getInstance(timeZone)
        cal.timeInMillis = epochMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun daysUntil(fromMillis: Long, targetMillis: Long): Int {
        if (targetMillis <= fromMillis) return 0
        return ((targetMillis - fromMillis + DAY_MILLIS - 1) / DAY_MILLIS).toInt()
    }

    fun formatShortDate(epochMillis: Long): String {
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun formatInterval(days: Int): String = when {
        days <= 0 -> "10m"
        days == 1 -> "1d"
        days < 30 -> "${days}d"
        days < 365 -> "${(days / 30.0).let { if (it >= 2) "${it.toInt()}mo" else "1mo" }}"
        else -> "${String.format(Locale.US, "%.1f", days / 365.0)}y"
    }
}

object JapaneseTextUtils {
    private val digraphs = mapOf(
        "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
        "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho",
        "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho",
        "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
        "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
        "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
        "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
        "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
        "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo",
        "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
        "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo",
    )

    private val singles = mapOf(
        'あ' to "a", 'い' to "i", 'う' to "u", 'え' to "e", 'お' to "o",
        'か' to "ka", 'き' to "ki", 'く' to "ku", 'け' to "ke", 'こ' to "ko",
        'さ' to "sa", 'し' to "shi", 'す' to "su", 'せ' to "se", 'そ' to "so",
        'た' to "ta", 'ち' to "chi", 'つ' to "tsu", 'て' to "te", 'と' to "to",
        'な' to "na", 'に' to "ni", 'ぬ' to "nu", 'ね' to "ne", 'の' to "no",
        'は' to "ha", 'ひ' to "hi", 'ふ' to "fu", 'へ' to "he", 'ほ' to "ho",
        'ま' to "ma", 'み' to "mi", 'む' to "mu", 'め' to "me", 'も' to "mo",
        'や' to "ya", 'ゆ' to "yu", 'よ' to "yo",
        'ら' to "ra", 'り' to "ri", 'る' to "ru", 'れ' to "re", 'ろ' to "ro",
        'わ' to "wa", 'を' to "o", 'ん' to "n",
        'が' to "ga", 'ぎ' to "gi", 'ぐ' to "gu", 'げ' to "ge", 'ご' to "go",
        'ざ' to "za", 'じ' to "ji", 'ず' to "zu", 'ぜ' to "ze", 'ぞ' to "zo",
        'だ' to "da", 'ぢ' to "ji", 'づ' to "zu", 'で' to "de", 'ど' to "do",
        'ば' to "ba", 'び' to "bi", 'ぶ' to "bu", 'べ' to "be", 'ぼ' to "bo",
        'ぱ' to "pa", 'ぴ' to "pi", 'ぷ' to "pu", 'ぺ' to "pe", 'ぽ' to "po",
        'ぁ' to "a", 'ぃ' to "i", 'ぅ' to "u", 'ぇ' to "e", 'ぉ' to "o",
        'ゃ' to "ya", 'ゅ' to "yu", 'ょ' to "yo", 'ー' to "-", '.' to "·", '-' to "",
    )

    fun katakanaToHiragana(input: String): String = buildString(input.length) {
        for (ch in input) {
            if (ch in '\u30A1'..'\u30F6') append((ch.code - 0x60).toChar()) else append(ch)
        }
    }

    fun kanaToRomaji(input: String): String {
        val h = katakanaToHiragana(input)
        val out = StringBuilder()
        var i = 0
        while (i < h.length) {
            val c = h[i]
            if (c == 'っ' && i + 1 < h.length) {
                val nxt = if (i + 2 < h.length) digraphs[h.substring(i + 1, i + 3)] else null
                val mapped = nxt ?: singles[h[i + 1]] ?: ""
                if (mapped.isNotEmpty() && mapped[0].isLetter()) out.append(mapped[0])
                i++
                continue
            }
            if (i + 1 < h.length) {
                val pair = h.substring(i, i + 2)
                val mapped = digraphs[pair]
                if (mapped != null) {
                    out.append(mapped)
                    i += 2
                    continue
                }
            }
            out.append(singles[c] ?: c)
            i++
        }
        return out.toString()
    }

    fun normalizeForSearch(input: String): String =
        katakanaToHiragana(input.trim().lowercase(Locale.ROOT))

    fun greetingForHour(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        in 18..22 -> "Good evening"
        else -> "Late-night study"
    }

    fun greetingJpForHour(hour: Int): String = when (hour) {
        in 5..11 -> "おはようございます"
        in 12..17 -> "こんにちは"
        in 18..22 -> "こんばんは"
        else -> "おつかれさま"
    }
}

data class CsvRow(val front: String, val back: String, val tags: String)

data class CsvParseResult(
    val rows: List<CsvRow>,
    val errors: List<String>,
)

object CsvCodec {
    fun parse(csvContent: String): CsvParseResult {
        val rows = mutableListOf<CsvRow>()
        val errors = mutableListOf<String>()
        val lines = csvContent.replace("\r\n", "\n").replace("\r", "\n").split("\n")
        lines.forEachIndexed { idx, rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEachIndexed
            val fields = splitCsvLine(line)
            if (idx == 0 && fields.size >= 2 &&
                fields[0].equals("front", ignoreCase = true) &&
                fields[1].equals("back", ignoreCase = true)
            ) {
                return@forEachIndexed
            }
            if (fields.size < 2 || fields[0].isBlank() || fields[1].isBlank()) {
                errors.add("Line ${idx + 1}: expected at least non-empty front,back columns.")
            } else {
                rows.add(CsvRow(fields[0].trim(), fields[1].trim(), fields.getOrElse(2) { "" }.trim()))
            }
        }
        return CsvParseResult(rows, errors)
    }

    fun export(rows: List<CsvRow>): String = buildString {
        appendLine("front,back,tags")
        rows.forEach { row ->
            append(escape(row.front)).append(',')
            append(escape(row.back)).append(',')
            append(escape(row.tags)).append('\n')
        }
    }

    private fun escape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        if (!needsQuotes) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun splitCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    out.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        out.add(current.toString())
        return out
    }
}

data class BackupPayload(
    val schemaVersion: Int,
    val exportedAt: Long,
    val favorites: List<Pair<String, String>>,
    val reviewStatesJson: JSONArray,
    val dailyProgressJson: JSONArray,
    val customDecksJson: JSONArray,
    val customCardsJson: JSONArray,
)

object BackupCodec {
    const val CURRENT_SCHEMA = 1

    fun serialize(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("schemaVersion", payload.schemaVersion)
        root.put("exportedAt", payload.exportedAt)
        val favs = JSONArray()
        payload.favorites.forEach { (id, type) ->
            favs.put(JSONObject().put("cardId", id).put("cardType", type))
        }
        root.put("favorites", favs)
        root.put("reviewStates", payload.reviewStatesJson)
        root.put("dailyProgress", payload.dailyProgressJson)
        root.put("customDecks", payload.customDecksJson)
        root.put("customCards", payload.customCardsJson)
        return root.toString(2)
    }

    fun deserialize(jsonText: String): Result<BackupPayload> = runCatching {
        val root = JSONObject(jsonText)
        val version = root.getInt("schemaVersion")
        require(version in 1..CURRENT_SCHEMA) { "Unsupported backup schema version: $version" }
        val favArray = root.optJSONArray("favorites") ?: JSONArray()
        val favs = (0 until favArray.length()).map { i ->
            val obj = favArray.getJSONObject(i)
            obj.getString("cardId") to obj.optString("cardType", "KANJI")
        }
        BackupPayload(
            schemaVersion = version,
            exportedAt = root.optLong("exportedAt", 0L),
            favorites = favs,
            reviewStatesJson = root.optJSONArray("reviewStates") ?: JSONArray(),
            dailyProgressJson = root.optJSONArray("dailyProgress") ?: JSONArray(),
            customDecksJson = root.optJSONArray("customDecks") ?: JSONArray(),
            customCardsJson = root.optJSONArray("customCards") ?: JSONArray(),
        )
    }
}
