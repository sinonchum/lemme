package app.cijing.data

import app.cijing.dict.English
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import app.cijing.dict.ConjHit
import app.cijing.dict.LanguageDetect
import app.cijing.dict.Pinyin
import app.cijing.dict.QueryLanguage
import app.cijing.dict.VerbIndex
import app.cijing.dict.foldLatin
import app.cijing.dict.levenshtein
import app.cijing.dict.prefixUpperBound
import java.io.File
import java.io.FileOutputStream

enum class LangFilter { ALL, ZH, EN, FR }

data class Entry(
    val id: Long,
    val src: Int,
    val simp: String,
    val trad: String?,
    val pinyin: String?,
    val gloss: String,
    val plain: String?,
)

sealed interface Hit {
    val score: Int

    data class Word(val entry: Entry, override val score: Int, val traditionalFirst: Boolean, val lemma: String = "", val note: String = "", val senses: List<Entry> = listOf(entry)) : Hit
    data class Verb(val conj: ConjHit, override val score: Int, val meanings: List<Entry> = emptyList(), val analyses: List<ConjHit> = listOf(conj)) : Hit
}

val Hit.head: String get() = when (this) {
    is Hit.Verb -> conj.infinitive
    is Hit.Word -> lemma.ifEmpty { entry.simp }
}
val Hit.source: Int get() = if (this is Hit.Word) entry.src else 2

class Dictionary(private val db: SQLiteDatabase, private val reverse: List<String> = emptyList()) {
    private fun translations(src: Int, lemma: String): List<Entry> {
        val key = "$src${foldLatin(lemma)}"
        val i = reverse.binarySearch { it.substringBefore('\t').compareTo(key) }
        if (i < 0) return emptyList()
        val ids = reverse[i].split('\t').drop(1).sortedByDescending { it.substringBefore(':').equals(lemma, true) }
            .map { it.substringAfter(':').toLong() }.distinct()
        val rows = query("SELECT id,src,simp,trad,pinyin,gloss,plain FROM entries WHERE src=$src AND id IN (${ids.joinToString()})", emptyArray())
        return rows.sortedBy { ids.indexOf(it.id) }.distinctBy { it.simp }
    }

    fun search(raw: String, filter: LangFilter, verbs: VerbIndex?): List<Hit> {
        val query = raw.trim()
        if (query.isEmpty()) return emptyList()
        val language = LanguageDetect.detect(query)
        val traditionalHits = HashMap<Long, Boolean>()
        val scores = HashMap<Long, Int>()
        val found = HashMap<Long, Entry>()
        val han = query.filter { LanguageDetect.isHan(it) }

        fun allows(src: Int) = when (filter) {
            LangFilter.ALL -> true
            LangFilter.ZH -> src == 1 || src == 2
            LangFilter.EN -> src == 1
            LangFilter.FR -> src == 2
        }

        fun boost(src: Int) = when (language) {
            QueryLanguage.ZH, QueryLanguage.PINYIN -> if (src <= 2) 4 else 0
            QueryLanguage.FR -> if (src == 2 || src == 4) 6 else 0
            QueryLanguage.EN -> if (src == 1 || src == 3) 4 else 0
            QueryLanguage.LATIN -> 0
        }

        fun bump(entry: Entry, score: Int, traditional: Boolean) {
            if (!allows(entry.src)) return
            val next = score + boost(entry.src)
            val prev = scores[entry.id]
            if (prev == null || next > prev) {
                scores[entry.id] = next
                found[entry.id] = entry
            }
            if (traditional) traditionalHits[entry.id] = true
        }

        if (han.isNotEmpty()) {
            queryExact("simp", han).forEach { bump(it, 100, false) }
            queryExact("trad", han).forEach { bump(it, 100, true) }
            queryPrefix("simp", han).forEach { entry ->
                bump(entry, 84 - (entry.simp.length - han.length).coerceIn(0, 16), false)
            }
            queryPrefix("trad", han).forEach { entry ->
                val len = (entry.trad ?: entry.simp).length
                bump(entry, 84 - (len - han.length).coerceIn(0, 16), true)
            }
        }

        val key = Pinyin.analyze(query)
        if (key != null) {
            if (key.numbered.any { it.isDigit() }) {
                queryExact("pinyin_num", key.numbered).forEach { bump(it, 97, false) }
            }
            queryExact("plain", key.plain).forEach { bump(it, 94, false) }
            queryPrefix("plain", key.plain).forEach { entry ->
                val penalty = (entry.plain.orEmpty().length - key.plain.length).coerceIn(0, 18)
                bump(entry, 78 - penalty, false)
            }
        }

        val letters = foldLatin(query).filter { it.isLetter() }
        if (letters.length in 2..24) {
            queryExact("plain", letters).forEach { bump(it, 92, false) }
            queryPrefix("plain", letters).forEach { entry ->
                val penalty = (entry.plain.orEmpty().length - letters.length).coerceIn(0, 18)
                bump(entry, 76 - penalty, false)
            }
        }
        if (letters.length in 2..6 && letters.all { it !in "aeiouv" }) {
            queryExact("initials", letters).forEach { bump(it, 66, false) }
        }

        val fts = ftsQuery(query)
        if (fts != null) {
            try {
                query(
                    "SELECT id, src, simp, trad, pinyin, gloss, plain FROM entries WHERE id IN (SELECT rowid FROM gloss_fold WHERE gloss MATCH ? LIMIT 30)",
                    arrayOf(fts),
                ).forEach { bump(it, 56, false) }
            } catch (_: Exception) {
            }
        }

        if (scores.size < 5 && han.isEmpty() && letters.length in 4..18) {
            queryPrefix("plain", letters.take(3), 50).forEach { entry ->
                val target = entry.plain ?: return@forEach
                val distance = levenshtein(letters, target, 2)
                if (distance in 1..2) bump(entry, 42 - distance * 8, false)
            }
        }

        val words = scores.entries
            .sortedByDescending { it.value }
            .take(36)
            .map { (id, score) ->
                val entry = found.getValue(id)
                val traditional = traditionalHits[id] == true &&
                    han.isNotEmpty() &&
                    entry.trad?.startsWith(han) == true &&
                    !entry.simp.startsWith(han)
                Hit.Word(entry, score, traditional)
            }

        if (han.isNotEmpty() || query.any { !it.isLetter() && it !in "-’'" }) return words
        val direct = mutableListOf<Hit>()
        if (allows(1)) {
            for (form in English.lookup(query.lowercase())) {
                translations(1, form.lemma).firstOrNull()?.let {
                    direct += Hit.Word(it, 114, false, form.lemma, form.label + "  ·  " + form.forms)
                }
            }
            translations(1, query).firstOrNull()?.let { direct += Hit.Word(it, 111, false, query) }
        }
        if (allows(2)) {
            val grouped = verbs?.lookup(query).orEmpty().groupBy { it.infinitive }
            for ((lemma, hits) in grouped.entries.take(6)) {
                val best = hits.firstOrNull { it.bare.equals(query, true) } ?: hits.first()
                val meanings = translations(2, lemma)
                direct += Hit.Verb(best, if (meanings.isEmpty()) 86 else if (best.bare.equals(query, true)) 114 else 109, meanings, hits)
            }
            if (grouped.keys.none { it.equals(query, true) }) {
                translations(2, query).firstOrNull()?.let { direct += Hit.Word(it, 111, false, query) }
            }
        }
        val exact = direct.sortedByDescending { it.score }.map {
            if (it is Hit.Word) it.copy(senses = translations(it.entry.src, it.lemma)) else it
        }.distinctBy { it.source to it.head.lowercase() }
        val suggestions = mutableListOf<Hit>()
        for (src in 1..2) {
            if (!allows(src)) continue
            val prefix = "$src${foldLatin(query)}"
            val pos = reverse.binarySearch { it.substringBefore('\t').compareTo(prefix) }
            var i = if (pos < 0) -pos - 1 else pos + 1
            var count = 0
            while (i < reverse.size && count < 10 && reverse[i].startsWith(prefix)) {
                val head = reverse[i++].substringAfter('\t').substringBefore(':')
                val senses = translations(src, head)
                if (senses.isEmpty()) continue
                suggestions += Hit.Word(senses.first(), 80, false, head, senses = senses)
                count++
            }
        }
        val candidates = (exact + suggestions.sortedBy { foldLatin(it.head) }).distinctBy { it.source to it.head }
        if (exact.isNotEmpty()) return candidates
        val chinese = words.filter { it.score >= 92 }
        return chinese + candidates
    }

    fun entry(id: Long): Entry? = query(
        "SELECT id, src, simp, trad, pinyin, gloss, plain FROM entries WHERE id = ?",
        arrayOf(id.toString()),
    ).firstOrNull()

    fun examples(id: Long): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        db.rawQuery("SELECT a, b FROM examples WHERE entry_id = ? LIMIT 3", arrayOf(id.toString())).use { cursor ->
            while (cursor.moveToNext()) out += cursor.getString(0) to cursor.getString(1)
        }
        return out
    }

    fun hasHead(text: String): Boolean {
        db.rawQuery(
            "SELECT 1 FROM entries WHERE simp = ? OR trad = ? LIMIT 1",
            arrayOf(text, text),
        ).use { return it.moveToFirst() }
    }

    fun segment(text: String): List<String> {
        val out = ArrayList<String>()
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (ch.isWhitespace()) {
                i++
                continue
            }
            if (LanguageDetect.isHan(ch)) {
                var take = 1
                val max = minOf(6, text.length - i)
                for (len in max downTo 2) {
                    val sub = text.substring(i, i + len)
                    if (hasHead(sub)) {
                        take = len
                        break
                    }
                }
                out += text.substring(i, i + take)
                i += take
            } else if (ch.isLetter()) {
                var j = i + 1
                while (j < text.length && (text[j].isLetter() || text[j] == '\'' || text[j] == '’' || text[j] == '-')) j++
                out += text.substring(i, j)
                i = j
            } else {
                i++
            }
        }
        return out
    }



    private fun queryExact(column: String, value: String) = query(
        "SELECT id, src, simp, trad, pinyin, gloss, plain FROM entries WHERE $column = ? LIMIT 20",
        arrayOf(value),
    )

    private fun queryPrefix(column: String, prefix: String, limit: Int = 24) = query(
        "SELECT id, src, simp, trad, pinyin, gloss, plain FROM entries WHERE $column >= ? AND $column < ? LIMIT $limit",
        arrayOf(prefix, prefixUpperBound(prefix)),
    )

    private fun query(sql: String, args: Array<String>): List<Entry> {
        val out = ArrayList<Entry>()
        db.rawQuery(sql, args).use { cursor ->
            while (cursor.moveToNext()) out += cursor.toEntry()
        }
        return out
    }

    private fun ftsQuery(raw: String): String? {
        val folded = foldLatin(raw)
        val tokens = Regex("[\\p{L}\\p{N}]+").findAll(folded)
            .map { it.value }
            .filter { it.length >= 2 && it !in FTS_OPS }
            .take(4)
            .toList()
        if (tokens.isEmpty()) return null
        return tokens.joinToString(" ") { "$it*" }
    }

    companion object {
        fun open(context: Context): Dictionary {
            val version = context.assets.open("dict.version").bufferedReader().use { it.readText().trim() }
            val file = File(context.filesDir, "dict.db")
            val marker = File(context.filesDir, "dict.version")
            if (!file.exists() || !marker.exists() || marker.readText().trim() != version) {
                // The repo ships dict.db.gz. AGP unpacks *.gz assets and the APK
                // zip then deflates the SQLite, so the runtime name is dict.db and
                // AssetManager already returns the uncompressed database.
                context.assets.open("dict.db").use { input ->
                    FileOutputStream(file).use { out -> input.copyTo(out) }
                }
                marker.writeText(version)
            }
            val db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            return Dictionary(db, context.assets.open("reverse.tsv").bufferedReader().use { it.readLines() })
        }
    }
}

private fun Cursor.toEntry() = Entry(
    id = getLong(0),
    src = getInt(1),
    simp = getString(2),
    trad = getString(3),
    pinyin = getString(4),
    gloss = getString(5),
    plain = getString(6),
)

private val FTS_OPS = setOf("and", "or", "not", "near")
