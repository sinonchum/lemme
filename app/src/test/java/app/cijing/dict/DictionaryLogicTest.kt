package app.cijing.dict

import app.cijing.ui.Tabs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinyinTest {
    @Test
    fun tonelessAndNumberedAndMarksShareAPlainKey() {
        val a = Pinyin.analyze("zhongguo")!!
        val b = Pinyin.analyze("zhong1guo2")!!
        val c = Pinyin.analyze("zhōngguó")!!
        val d = Pinyin.analyze("Zhong1 guo2")!!
        assertEquals("zhongguo", a.plain)
        assertEquals("zhongguo", b.plain)
        assertEquals("zhongguo", c.plain)
        assertEquals("zhongguo", d.plain)
        assertEquals("zhong1guo2", b.numbered)
        assertEquals("zhong1guo2", c.numbered)
        assertEquals("zhong1guo2", d.numbered)
        assertEquals("zg", d.initials)
    }

    @Test
    fun toneMarksAndUmlaut() {
        assertEquals("zhōng guó", Pinyin.toToneMarks("zhong1 guo2"))
        assertEquals("zhōng guó", Pinyin.toToneMarks("zhōngguó"))
        assertEquals("nǐ hǎo", Pinyin.toToneMarks("ni3 hao3"))
        assertEquals("lǜ", Pinyin.toToneMarks("lü4"))
        assertEquals("lǜ", Pinyin.toToneMarks("lv4"))
        assertEquals("nǚ", Pinyin.toToneMarks("nu:3"))
        assertEquals(1, Pinyin.toneNumber("zhōng"))
        assertEquals(2, Pinyin.toneNumber("guó"))
        assertEquals(3, Pinyin.toneNumber("nǐ"))
        assertEquals(4, Pinyin.toneNumber("lǜ"))
        assertEquals(0, Pinyin.toneNumber("ma"))
        assertEquals("xuē", Pinyin.toToneMarks("xue1"))
        assertEquals("liú", Pinyin.toToneMarks("liu2"))
        assertEquals("huì", Pinyin.toToneMarks("hui4"))
        assertEquals("juān", Pinyin.toToneMarks("juan1"))
        assertEquals("nv", Pinyin.analyze("nǚ")!!.plain)
        assertEquals("lv", Pinyin.analyze("lü4")!!.plain)
    }

    @Test
    fun xianPrefersTheLongerSyllable() {
        assertEquals(listOf("xian"), Pinyin.analyze("xian")!!.syllables)
        assertEquals(listOf("xi", "an"), Pinyin.analyze("xi'an")!!.syllables)
    }
}

class LanguageDetectTest {
    @Test
    fun detectsHanPinyinFrenchAndEnglish() {
        assertEquals(QueryLanguage.ZH, LanguageDetect.detect("中国"))
        assertEquals(QueryLanguage.ZH, LanguageDetect.detect("中國"))
        assertEquals(QueryLanguage.PINYIN, LanguageDetect.detect("zhongguo"))
        assertEquals(QueryLanguage.PINYIN, LanguageDetect.detect("zhong1guo2"))
        assertEquals(QueryLanguage.PINYIN, LanguageDetect.detect("zhōngguó"))
        assertEquals(QueryLanguage.FR, LanguageDetect.detect("café"))
        assertEquals(QueryLanguage.FR, LanguageDetect.detect("être"))
        assertEquals(QueryLanguage.FR, LanguageDetect.detect("bonjour"))
        assertEquals(QueryLanguage.FR, LanguageDetect.detect("allons"))
        assertEquals(QueryLanguage.EN, LanguageDetect.detect("hello"))
        assertEquals(QueryLanguage.EN, LanguageDetect.detect("the"))
        assertEquals(QueryLanguage.LATIN, LanguageDetect.detect("chat"))
        assertEquals(QueryLanguage.ZH, LanguageDetect.detect("hello 中国"))
    }
}

class ConjugatorTest {
    @Test
    fun allonsLeadsToAller() {
        val hits = Conjugator.lookup("allons", listOf("aller", "parler"))
        assertTrue(hits.any { it.infinitive == "aller" && it.mood == "ind" && it.tense == "pres" && it.bare == "allons" })
    }

    @Test
    fun regularAndStemChangingVerbs() {
        val parler = Conjugator.conjugate("parler")!!
        assertEquals("parle", bare(parler, "ind", "pres", 0))
        assertEquals("parlons", bare(parler, "ind", "pres", 3))
        assertEquals("parlerai", bare(parler, "ind", "fut", 0))
        assertEquals("parlai", bare(parler, "ind", "ps", 0))
        assertEquals("parlèrent", bare(parler, "ind", "ps", 5))
        assertTrue(parler.blocks.first { it.mood == "part" }.rows.any { it.bare == "parlé" })

        val finir = Conjugator.conjugate("finir")!!
        assertEquals("finis", bare(finir, "ind", "pres", 0))
        assertEquals("finissons", bare(finir, "ind", "pres", 3))
        assertEquals("finisse", bare(finir, "subj", "pres", 0))

        val vendre = Conjugator.conjugate("vendre")!!
        assertEquals("vends", bare(vendre, "ind", "pres", 0))
        assertEquals("vend", bare(vendre, "ind", "pres", 2))
        assertEquals("vendons", bare(vendre, "ind", "pres", 3))
        assertEquals("vende", bare(vendre, "subj", "pres", 0))
        assertEquals("vendrai", bare(vendre, "ind", "fut", 0))

        val prefer = Conjugator.conjugate("préférer")!!
        assertEquals("préfère", bare(prefer, "ind", "pres", 0))
        assertEquals("préférons", bare(prefer, "ind", "pres", 3))
        assertEquals("préférerai", bare(prefer, "ind", "fut", 0))

        val appeler = Conjugator.conjugate("appeler")!!
        assertEquals("appelle", bare(appeler, "ind", "pres", 0))
        assertEquals("appelons", bare(appeler, "ind", "pres", 3))
        assertEquals("appellerai", bare(appeler, "ind", "fut", 0))

        val acheter = Conjugator.conjugate("acheter")!!
        assertEquals("achète", bare(acheter, "ind", "pres", 0))
        assertEquals("achetons", bare(acheter, "ind", "pres", 3))
        assertEquals("achèterai", bare(acheter, "ind", "fut", 0))

        val manger = Conjugator.conjugate("manger")!!
        assertEquals("mangeons", bare(manger, "ind", "pres", 3))
        assertEquals("mangeais", bare(manger, "ind", "impf", 0))
        assertEquals("mangions", bare(manger, "ind", "impf", 3))

        val commencer = Conjugator.conjugate("commencer")!!
        assertEquals("commençons", bare(commencer, "ind", "pres", 3))
        assertEquals("commençais", bare(commencer, "ind", "impf", 0))

        val envoyer = Conjugator.conjugate("envoyer")!!
        assertEquals("envoie", bare(envoyer, "ind", "pres", 0))
        assertEquals("envoyons", bare(envoyer, "ind", "pres", 3))
        assertEquals("enverrai", bare(envoyer, "ind", "fut", 0))
    }

    @Test
    fun irregularsAuxiliaryAndReflexive() {
        val etre = Conjugator.conjugate("être")!!
        assertEquals("suis", bare(etre, "ind", "pres", 0))
        assertEquals("sommes", bare(etre, "ind", "pres", 3))
        assertEquals("étais", bare(etre, "ind", "impf", 0))
        assertEquals("serai", bare(etre, "ind", "fut", 0))
        assertTrue(display(etre, "ind", "pres", 0).startsWith("je "))

        val avoir = Conjugator.conjugate("avoir")!!
        assertEquals("ai", bare(avoir, "ind", "pres", 0))
        assertEquals("j'ai", display(avoir, "ind", "pres", 0))

        val aller = Conjugator.conjugate("aller")!!
        assertEquals("vais", bare(aller, "ind", "pres", 0))
        assertEquals("allons", bare(aller, "ind", "pres", 3))
        assertEquals("irai", bare(aller, "ind", "fut", 0))
        assertEquals("aille", bare(aller, "subj", "pres", 0))
        assertEquals("être", aller.auxiliary)
        assertTrue(display(aller, "ind", "pc", 0).contains("suis"))
        assertTrue(display(aller, "ind", "pc", 0).contains("allé"))

        val faire = Conjugator.conjugate("faire")!!
        assertEquals("faites", bare(faire, "ind", "pres", 4))
        assertEquals("ferai", bare(faire, "ind", "fut", 0))

        val prendre = Conjugator.conjugate("prendre")!!
        assertEquals("prennent", bare(prendre, "ind", "pres", 5))
        assertTrue(prendre.blocks.first { it.mood == "part" }.rows.any { it.bare == "pris" })

        val venir = Conjugator.conjugate("venir")!!
        assertEquals("viens", bare(venir, "ind", "pres", 0))
        assertEquals("viendrai", bare(venir, "ind", "fut", 0))
        assertEquals("être", venir.auxiliary)

        val tenir = Conjugator.conjugate("tenir")!!
        assertEquals("avoir", tenir.auxiliary)
        assertEquals("être", Conjugator.conjugate("devenir")!!.auxiliary)
        assertEquals("avoir", Conjugator.conjugate("prévenir")!!.auxiliary)

        val voir = Conjugator.conjugate("voir")!!
        assertEquals("verrai", bare(voir, "ind", "fut", 0))

        val lever = Conjugator.conjugate("se lever")!!
        assertEquals("être", lever.auxiliary)
        assertEquals("lève", bare(lever, "ind", "pres", 0))
        assertEquals("je me lève", display(lever, "ind", "pres", 0))
        assertTrue(display(lever, "ind", "pc", 0).contains("suis"))

        assertEquals("contredisez", bare(Conjugator.conjugate("contredire")!!, "ind", "pres", 4))
        assertEquals("dites", bare(Conjugator.conjugate("dire")!!, "ind", "pres", 4))
        assertEquals("écris", bare(Conjugator.conjugate("écrire")!!, "ind", "pres", 0))
        assertEquals("pars", bare(Conjugator.conjugate("partir")!!, "ind", "pres", 0))
        assertEquals("dors", bare(Conjugator.conjugate("dormir")!!, "ind", "pres", 0))
        assertEquals("ouvre", bare(Conjugator.conjugate("ouvrir")!!, "ind", "pres", 0))
    }

    private fun bare(table: Conjugation, mood: String, tense: String, index: Int): String =
        table.blocks.first { it.mood == mood && it.tense == tense }.rows[index].bare

    private fun display(table: Conjugation, mood: String, tense: String, index: Int): String =
        table.blocks.first { it.mood == mood && it.tense == tense }.rows[index].display
}

class TabNavigationTest {
    @Test
    fun searchFromReviewReturnsHome() {
        val afterReview = Tabs.reduce(listOf(Tabs.HOME), Tabs.REVIEW)
        assertEquals(listOf(Tabs.HOME, Tabs.REVIEW), afterReview)
        assertEquals(listOf(Tabs.HOME), Tabs.reduce(afterReview, Tabs.HOME))
    }

    @Test
    fun everyTabPairAndBackFromEntry() {
        val tabs = listOf(Tabs.HOME, Tabs.BOOK, Tabs.REVIEW)
        for (from in tabs) {
            for (to in tabs) {
                val start = if (from == Tabs.HOME) listOf(Tabs.HOME) else listOf(Tabs.HOME, from)
                val next = Tabs.reduce(start, to)
                assertEquals(to, next.last())
                assertTrue(next.count { it == to } == 1)
                if (to == Tabs.HOME) assertEquals(listOf(Tabs.HOME), next)
            }
        }
        val fromBook = Tabs.reduce(listOf(Tabs.HOME), Tabs.BOOK) + "entry/1"
        assertEquals(Tabs.BOOK, fromBook.dropLast(1).last())
        val back = fromBook.dropLast(1)
        assertEquals(listOf(Tabs.HOME, Tabs.BOOK), back)
    }

    @Test
    fun stepsFromReviewToHomeOnlyPop() {
        assertEquals(listOf(Tabs.Step.PopToStart), Tabs.steps(Tabs.REVIEW, Tabs.HOME))
        assertEquals(
            listOf(Tabs.Step.PopToStart, Tabs.Step.Go(Tabs.BOOK)),
            Tabs.steps(Tabs.REVIEW, Tabs.BOOK),
        )
        assertTrue(Tabs.steps(Tabs.REVIEW, Tabs.REVIEW).isEmpty())
    }
}

class SrsTest {
    @Test
    fun goodThenAgain() {
        val now = 1_000_000L
        val first = Srs.review(CardState(dueAt = now), Grade.GOOD, now)
        assertEquals(1, first.intervalDays)
        assertEquals(1, first.reps)
        val second = Srs.review(first, Grade.GOOD, now)
        assertEquals(3, second.intervalDays)
        assertEquals(2, second.reps)
        val again = Srs.review(second, Grade.AGAIN, now)
        assertEquals(0, again.reps)
        assertEquals(1, again.lapses)
        assertEquals(now + Srs.AGAIN_MS, again.dueAt)
    }
}
