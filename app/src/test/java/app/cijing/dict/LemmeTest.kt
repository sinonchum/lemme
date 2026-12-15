package app.cijing.dict

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import app.cijing.data.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class LemmeTest {
    @Test fun separateBookmarks() {
        fun word(src: Int, name: String) = Entry(-1, src, name, null, null, "meaning", null)
        assertNotEquals(word(4, "pain").key(), word(4, "concubin").key())
        assertNotEquals(word(3, "pain").key(), word(4, "pain").key())
        assertEquals("3:42", word(3, "pain").copy(id = 42).key())
    }

    @Test fun offlineIPA() {
        val context = RuntimeEnvironment.getApplication()
        val uk = app.cijing.ui.phonetics(context, "rogue state", java.util.Locale.UK)
        val us = app.cijing.ui.phonetics(context, "rogue state", java.util.Locale.US)
        assertTrue("əʊ" in uk && "oʊ" in us && "eɪ" in uk && "eɪ" in us)
        assertTrue(app.cijing.ui.phonetics(context, "repasser", java.util.Locale.FRANCE).isNotBlank())
    }
    @Test fun webLanguages() {
        val html = "<h2>英語</h2><ol><li>面包以外<dl><dd>例句</dd></dl></li></ol><h2>法语</h2><ol><li>面包</li></ol>"
        assertEquals(listOf("FR  面包"), app.cijing.ui.senses(html,"FR"))
        assertEquals(listOf("EN  面包以外"), app.cijing.ui.senses(html,"EN"))
    }

    @Test fun personalLibrary() {
        val context = RuntimeEnvironment.getApplication()
        val dict = Dictionary.open(context)
        val library = requireNotNull(dict.library)
        fun find(lang: LangFilter) = dict.search("zorbix",lang,null).mapNotNull { it.article }.flatMap { it.meanings }
        library.install("a.tsv",2,"zorbix\t法语示例".byteInputStream())
        val id = library.books().first().id
        assertTrue("法语示例" in find(LangFilter.FR))
        assertFalse("法语示例" in find(LangFilter.EN))
        assertTrue(runCatching { library.install("broken.tsv",1,"test\t测试\nbad".byteInputStream()) }.isFailure)
        assertEquals(1,library.books().size)
        val out = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(out).use { zip ->
            fun put(name: String, bytes: ByteArray) {
                zip.putNextEntry(java.util.zip.ZipEntry("test.$name")); zip.write(bytes); zip.closeEntry()
            }
            val text = "英语示例".toByteArray()
            put("ifo","StarDict's dict ifo file\nwordcount=1\nsametypesequence=m".toByteArray())
            put("idx","zorbix\u0000".toByteArray()+java.nio.ByteBuffer.allocate(8).putInt(0).putInt(text.size).array())
            put("dict",text)
        }
        library.install("test.zip",1,out.toByteArray().inputStream())
        assertTrue(find(LangFilter.ALL).containsAll(listOf("英语示例","法语示例")))
        library.enable(id,false)
        assertFalse("法语示例" in find(LangFilter.ALL))
        library.enable(id,true)
        assertTrue(Library(context).books().all { it.enabled })
        library.books().forEach { library.remove(it.id) }
        assertTrue(library.books().isEmpty())
    }

    @Test fun bundledDictionary() {
        val context = RuntimeEnvironment.getApplication()
        val dictionary = Dictionary.open(context)
        val verbs = VerbIndex.build(context.assets.open("verbs.txt").bufferedReader().use { it.readLines() })
        fun results(q: String, pair: LangFilter = LangFilter.ALL) = dictionary.search(q,pair,verbs)
        fun sensesOf(q: String, lang: LangFilter) = results(q, lang).first { it.head == q }.article!!.meanings
        assertTrue("去" in sensesOf("go", LangFilter.EN).first())
        assertTrue("出席" in sensesOf("attend", LangFilter.EN).first())
        assertTrue("有道理" in sensesOf("sensible", LangFilter.EN).first())
        assertTrue("敏感" in sensesOf("sensible", LangFilter.FR).first())
        assertEquals(1, sensesOf("chat", LangFilter.FR).count { "猫" in it })
        assertTrue(sensesOf("bank", LangFilter.EN).any { "河岸" in it })
        val demure = results("demure", LangFilter.EN).first().article!!
        assertTrue("娴静" in demure.meanings.first())
        assertTrue("故作" in demure.meanings.last())
        assertTrue("同居伴侣" in results("concubin", LangFilter.FR).first().article!!.meanings.first())
        fun heads(q: String, pair: LangFilter = LangFilter.ALL) = results(q,pair).take(3).filterIsInstance<Hit.Word>().map { it.entry.simp }
        assertTrue(heads("pain").containsAll(listOf("疼痛", "面包")))
        assertEquals("面包", heads("pain", LangFilter.FR).first())
        assertEquals("疼痛", heads("pain", LangFilter.EN).first())
        assertTrue(results("pain", LangFilter.EN).all { it is Hit.Word && it.entry.src == 1 })
        assertTrue(heads("saw").containsAll(listOf("锯", "看见")))
        assertEquals("去", heads("went").first())
        assertEquals("孩子", heads("children").first())
        assertTrue(results("repasser").first() is Hit.Verb)
        assertFalse(results("repasser").any { it is Hit.Word && it.lemma.isBlank() })
        assertTrue(results("rogu").any { it is Hit.Word && it.lemma == "rogue" })
        assertEquals("rogue", (results("rogue").first() as Hit.Word).lemma)
        assertTrue(results("chevaux", LangFilter.FR).any { it.head == "cheval" })
        assertTrue(results("rogues", LangFilter.EN).any { it.head == "rogue" })
        assertTrue(results("repasser").first().article!!.meanings.any { "熨" in it })
        assertTrue(results("prendre").first().article!!.examples.isNotEmpty())
        assertTrue(results("went").first().article!!.meanings.first().contains("去"))
        assertTrue(results("chevaux", LangFilter.FR).first().article!!.meanings.any { "马" in it })
        val allons = results("allons").first() as Hit.Verb
        assertEquals("aller", allons.conj.infinitive)
        assertEquals("去", allons.meanings.first().simp)
        assertTrue(allons.analyses.map { it.mood }.containsAll(listOf("imp", "ind")))
        assertTrue(results("suis").filterIsInstance<Hit.Verb>().map { it.conj.infinitive }.containsAll(listOf("être", "suivre")))
        assertEquals("être", (results("étaient").first() as Hit.Verb).conj.infinitive)
        for (q in listOf("中國", "zhong1guo2", "zhōngguó")) assertTrue(q, "中国" in heads(q))
    }
}
