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
    @Test fun bundledDictionary() {
        val context = RuntimeEnvironment.getApplication()
        val dictionary = Dictionary.open(context)
        val verbs = VerbIndex.build(context.assets.open("verbs.txt").bufferedReader().use { it.readLines() })
        fun results(q: String, pair: LangFilter = LangFilter.ALL) = dictionary.search(q,pair,verbs)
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
