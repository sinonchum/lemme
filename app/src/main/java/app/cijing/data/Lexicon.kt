package app.cijing.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import app.cijing.dict.foldLatin
import app.cijing.dict.prefixUpperBound
import java.io.File
import java.security.MessageDigest

data class Article(val head: String, val meanings: List<String>, val phonetic: String,
                   val examples: List<String>, val credit: String) {
    fun preferVerb(): Article = copy(meanings = meanings.sortedByDescending {
        it.startsWith("v ") || it.startsWith("动词") || it.startsWith("動詞")
    })
}

class Lexicon(private val db: SQLiteDatabase) {
    fun articles(lang: Int, text: String, prefix: Boolean = false): List<Article> {
        val key = foldLatin(text)
        val where = if (prefix) "norm > ? AND norm < ?" else "norm = ?"
        val args = if (prefix) arrayOf(key, prefixUpperBound(key)) else arrayOf(key)
        return db.rawQuery("SELECT head,gloss,ipa,examples,credit FROM article WHERE lang=$lang AND $where ORDER BY norm,head LIMIT 12", args).use { c ->
            buildList {
                while (c.moveToNext()) add(Article(c.getString(0), c.getString(1).lines(), c.getString(2),
                    c.getString(3).lines().filter(String::isNotBlank), c.getString(4)))
            }
        }.sortedByDescending { if (it.head == text) 2 else if (it.head.equals(text,true)) 1 else 0 }
    }

    fun lemmas(lang: Int, text: String): List<String> = db.rawQuery(
        "SELECT head FROM variant WHERE lang=$lang AND form=? LIMIT 12", arrayOf(text.lowercase())
    ).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }

    companion object {
        fun open(context: Context): Lexicon {
            val hash = context.assets.open("lex.version").bufferedReader().use { it.readText().trim() }
            val file = File(context.filesDir, "lex-$hash.db")
            if (!file.exists()) {
                val tmp = File.createTempFile("lex", ".tmp", context.filesDir)
                try {
                    val digest = MessageDigest.getInstance("SHA-256")
                    context.assets.open("lex.db").use { input ->
                        java.security.DigestOutputStream(tmp.outputStream(), digest).use { input.copyTo(it) }
                    }
                    check(digest.digest().joinToString("") { "%02x".format(it) } == hash)
                    check(tmp.renameTo(file) || file.exists())
                } finally { tmp.delete() }
            }
            return Lexicon(SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY))
        }
    }
}
