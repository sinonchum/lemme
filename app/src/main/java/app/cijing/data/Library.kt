package app.cijing.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import app.cijing.dict.foldLatin
import app.cijing.dict.prefixUpperBound
import java.io.*
import java.util.zip.*
import kotlinx.coroutines.flow.MutableStateFlow

class Library(context: Context) {
    data class Book(val id: Long, val name: String, val lang: Int, val count: Int, val enabled: Boolean)
    private val dir = context.cacheDir
    private val db = SQLiteDatabase.openOrCreateDatabase(File(context.noBackupFilesDir,"library.db"), null)
    val revision = MutableStateFlow(0L)
    init {
        db.execSQL("CREATE TABLE IF NOT EXISTS books(id INTEGER PRIMARY KEY,name TEXT,lang INTEGER,n INTEGER,enabled INTEGER)")
        db.execSQL("CREATE TABLE IF NOT EXISTS terms(book INTEGER,key TEXT,head TEXT,meaning TEXT)")
        db.execSQL("CREATE INDEX IF NOT EXISTS lookup ON terms(book,key)")
    }
    fun books() = db.rawQuery("SELECT * FROM books ORDER BY id DESC",null).use { c ->
        buildList { while(c.moveToNext()) add(Book(c.getLong(0),c.getString(1),c.getInt(2),c.getInt(3),c.getInt(4)==1)) }
    }
    private fun update(block: () -> Unit) {
        db.beginTransaction()
        try { block(); db.setTransactionSuccessful() } finally { db.endTransaction() }
        revision.value++
    }
    fun enable(id: Long, on: Boolean) = update {
        db.execSQL("UPDATE books SET enabled=? WHERE id=?",arrayOf(if(on) 1 else 0,id))
    }
    fun remove(id: Long) = update {
        db.delete("terms","book=?",arrayOf(id.toString()))
        db.delete("books","id=?",arrayOf(id.toString()))
    }
    fun lookup(lang: Int, term: String, prefix: Boolean): List<Article> {
        val key = foldLatin(term)
        val range = if(prefix) "key>? AND key<?" else "key=?"
        val args = if(prefix) arrayOf(key,prefixUpperBound(key)) else arrayOf(key)
        val sql = "SELECT head,meaning,name FROM books JOIN terms ON book=id WHERE enabled=1 AND lang=$lang AND $range ORDER BY key,id DESC LIMIT 32"
        return db.rawQuery(sql,args).use { c ->
            buildList { while(c.moveToNext()) add(Article(c.getString(0), listOf(c.getString(1)),"",emptyList(),c.getString(2))) }
        }.groupBy { it.head }.values.map { rows -> rows.first().copy(
            meanings=rows.map { it.meanings.first() }.distinct(),credit=rows.map { it.credit }.distinct().joinToString(" · ")) }
    }
    fun install(name: String, lang: Int, input: InputStream) {
        require(lang in 1..2)
        val tmp = File.createTempFile("book", ".tmp", dir)
        try {
            copyBounded(input,tmp,128L shl 20)
            update {
                val id = db.compileStatement("INSERT INTO books VALUES(NULL,?,?,0,1)").use {
                    it.bindString(1,name.take(100)); it.bindLong(2,lang.toLong()); it.executeInsert()
                }
                var n = 0
                db.compileStatement("INSERT INTO terms VALUES(?,?,?,?)").use { stmt ->
                    fun add(raw: String, text: String) {
                        val word = raw.trim()
                        require(word.length in 1..180 && '/' !in word && text.isNotBlank() && text.length <= 32768 && '\u0000' !in word && '\u0000' !in text && ++n <= 500000)
                        stmt.bindLong(1,id); stmt.bindString(2,foldLatin(word)); stmt.bindString(3,word); stmt.bindString(4,text.trim()); stmt.executeInsert()
                    }
                    if (name.endsWith(".zip",true)) star(tmp,::add)
                    else {
                        require(tmp.length() <= (32L shl 20))
                        InputStreamReader(tmp.inputStream(), Charsets.UTF_8.newDecoder()).buffered().useLines { lines ->
                            lines.filter { it.isNotBlank() }.forEach { line ->
                                require('\t' in line)
                                add(line.removePrefix("\uFEFF").substringBefore('\t'),line.substringAfter('\t'))
                            }
                        }
                    }
                }
                require(n>0)
                db.execSQL("UPDATE books SET n=? WHERE id=?",arrayOf(n.toLong(),id))
            }
        } finally { tmp.delete() }
    }
    private fun copyBounded(input: InputStream, file: File, max: Long) {
        file.outputStream().use { out ->
            val buf = ByteArray(32768)
            var bytes = 0L
            while(true) {
                val n = input.read(buf)
                if(n<0) break
                bytes += n; require(bytes<=max); out.write(buf,0,n)
            }
        }
    }
    private fun star(file: File, add: (String,String) -> Unit) = ZipFile(file).use { zip ->
        require(zip.size()<=64)
        val ifo = zip.entries().asSequence().single { it.name.endsWith(".ifo") }
        require(ifo.size in 1L..65536L)
        val base = ifo.name.removeSuffix(".ifo")
        val info = zip.getInputStream(ifo).bufferedReader().use { it.readLines() }
        require("sametypesequence=m" in info && info.none { it=="idxoffsetbits=64" })
        val expected = info.single { it.startsWith("wordcount=") }.substringAfter('=').toInt()
        require(expected in 1..500000)
        val data = File.createTempFile("star", ".tmp",dir)
        try {
            val plain = zip.getEntry("$base.dict")
            val entry = plain ?: requireNotNull(zip.getEntry("$base.dict.dz"))
            zip.getInputStream(entry).use { source ->
                (if(plain==null) GZIPInputStream(source) else source).use { copyBounded(it,data,256L shl 20) }
            }
            val idx = requireNotNull(zip.getEntry("$base.idx"))
            require(idx.size in 1L..33554432L)
            RandomAccessFile(data,"r").use { body ->
                DataInputStream(zip.getInputStream(idx).buffered()).use { index ->
                    var total = 0L
                    repeat(expected) {
                        val head = ByteArrayOutputStream()
                        while(true) {
                            val b = index.readUnsignedByte()
                            if(b==0) break
                            require(head.size()<720); head.write(b)
                        }
                        val offset = index.readInt().toLong()
                        val size = index.readInt()
                        total += size
                        require(size in 1..131072 && offset>=0 && offset+size<=body.length() && total <= (256L shl 20))
                        body.seek(offset)
                        val bytes = ByteArray(size); body.readFully(bytes)
                        add(head.toByteArray().decodeToString(throwOnInvalidSequence=true),bytes.decodeToString(throwOnInvalidSequence=true))
                    }
                    require(index.read()==-1)
                }
            }
        } finally { data.delete() }
    }
}
