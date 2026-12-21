package com.kotoba.jlpt.data.importer

import android.content.Context
import androidx.room.withTransaction
import com.kotoba.jlpt.core.common.JapaneseTextUtils
import com.kotoba.jlpt.core.database.DeckEntity
import com.kotoba.jlpt.core.database.KanjiEntity
import com.kotoba.jlpt.core.database.KotobaDatabase
import com.kotoba.jlpt.core.database.StrokeEntity
import com.kotoba.jlpt.core.database.VocabularyEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class SeedImporter(
    private val context: Context,
    private val database: KotobaDatabase,
) {
    private val mutex = Mutex()

    /**
     * Seeds curriculum tables idempotently from bundled offline JSON assets without
     * modifying or erasing user progress, review history, favorites, or custom decks.
     */
    suspend fun ensureSeeded() = mutex.withLock {
        withContext(Dispatchers.IO) {
            val needKanji = database.kanjiDao().count() == 0
            val needVocab = database.vocabularyDao().count() == 0
            val needStrokes = database.strokeDao().count() == 0
            if (!needKanji && !needVocab && !needStrokes) return@withContext

            val kanjiList = if (needKanji) loadKanjiSeed() else emptyList()
            val vocabList = if (needVocab) loadVocabSeed() else emptyList()
            val strokeList = if (needStrokes) loadStrokeSeed() else emptyList()
            val builtInDecks = defaultDecks()

            database.withTransaction {
                if (kanjiList.isNotEmpty()) database.kanjiDao().insertAll(kanjiList)
                if (vocabList.isNotEmpty()) {
                    vocabList.chunked(500).forEach { database.vocabularyDao().insertAll(it) }
                }
                if (strokeList.isNotEmpty()) {
                    strokeList.chunked(800).forEach { database.strokeDao().insertAll(it) }
                }
                database.deckDao().insertBuiltInDecks(builtInDecks)
            }
        }
    }

    private fun loadKanjiSeed(): List<KanjiEntity> {
        val text = context.assets.open("data/kanji_seed.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        val out = ArrayList<KanjiEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val ch = o.getString("character")
            val meanings = o.getJSONArray("meanings").toStringList()
            val onyomi = o.getJSONArray("onyomi").toStringList()
            val kunyomi = o.getJSONArray("kunyomi").toStringList()
            val components = o.optJSONArray("components")?.toStringList().orEmpty()
            val romajiSearch = (onyomi + kunyomi).joinToString(" ") { JapaneseTextUtils.kanaToRomaji(it) }
            val normalizedSearch = JapaneseTextUtils.normalizeForSearch(
                "$ch ${meanings.joinToString(" ")} ${onyomi.joinToString(" ")} ${kunyomi.joinToString(" ")} $romajiSearch"
            )
            out.add(
                KanjiEntity(
                    id = o.getString("id"),
                    character = ch,
                    meaningsPipe = meanings.joinToString("|"),
                    onyomiPipe = onyomi.joinToString("|"),
                    kunyomiPipe = kunyomi.joinToString("|"),
                    jlpt = o.getString("jlpt"),
                    strokes = o.getInt("strokes"),
                    radical = o.optString("radical", ""),
                    componentsPipe = components.joinToString("|"),
                    grade = if (o.isNull("grade")) null else o.optInt("grade"),
                    freqRank = if (o.isNull("freq")) null else o.optInt("freq"),
                    mnemonic = o.optString("mnemonic", ""),
                    source = o.optString("source", "KANJIDIC2"),
                    searchText = normalizedSearch,
                )
            )
        }
        return out
    }

    private fun loadVocabSeed(): List<VocabularyEntity> {
        val text = context.assets.open("data/vocab_seed.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        val out = ArrayList<VocabularyEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val word = o.getString("word")
            val reading = o.getString("reading")
            val romaji = o.optString("romaji", JapaneseTextUtils.kanaToRomaji(reading))
            val meanings = o.getJSONArray("meanings").toStringList()
            val relatedKanji = o.optJSONArray("kanji")?.toStringList().orEmpty()
            val normalizedSearch = JapaneseTextUtils.normalizeForSearch(
                "$word $reading $romaji ${meanings.joinToString(" ")}"
            )
            out.add(
                VocabularyEntity(
                    id = o.getString("id"),
                    word = word,
                    reading = reading,
                    romaji = romaji,
                    meaningsPipe = meanings.joinToString("|"),
                    partOfSpeech = o.optString("pos", ""),
                    jlpt = o.getString("jlpt"),
                    relatedKanjiPipe = relatedKanji.joinToString("|"),
                    source = o.optString("source", "JMdict"),
                    searchText = normalizedSearch,
                )
            )
        }
        return out
    }

    private fun loadStrokeSeed(): List<StrokeEntity> {
        val text = context.assets.open("data/strokes_seed.json").bufferedReader().use { it.readText() }
        val root = JSONObject(text)
        val out = ArrayList<StrokeEntity>(8000)
        val keys = root.keys()
        while (keys.hasNext()) {
            val charId = keys.next()
            val paths = root.getJSONArray(charId)
            for (idx in 0 until paths.length()) {
                out.add(
                    StrokeEntity(
                        charId = charId,
                        strokeIndex = idx,
                        pathData = paths.getString(idx),
                        viewBoxSize = 109f,
                    )
                )
            }
        }
        return out
    }

    private fun defaultDecks(): List<DeckEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            DeckEntity("builtin_kanji_n5", "JLPT N5 Kanji", "Foundational everyday kanji study classification", "N5", "KANJI", 0, now, true),
            DeckEntity("builtin_kanji_n4", "JLPT N4 Kanji", "Elementary daily-life kanji study classification", "N4", "KANJI", 1, now, true),
            DeckEntity("builtin_kanji_n3", "JLPT N3 Kanji", "Intermediate reading & bridge kanji", "N3", "KANJI", 2, now, true),
            DeckEntity("builtin_vocab_n5", "JLPT N5 Vocabulary", "Core beginner words and expressions", "N5", "VOCAB", 3, now, true),
            DeckEntity("builtin_vocab_n4", "JLPT N4 Vocabulary", "Elementary everyday vocabulary", "N4", "VOCAB", 4, now, true),
            DeckEntity("builtin_vocab_n3", "JLPT N3 Vocabulary", "Intermediate vocabulary for news & conversation", "N3", "VOCAB", 5, now, true),
        )
    }

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }
}
