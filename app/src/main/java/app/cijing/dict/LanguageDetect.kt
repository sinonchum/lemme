package app.cijing.dict

enum class QueryLanguage {
    ZH,
    PINYIN,
    FR,
    EN,
    LATIN,
}

object LanguageDetect {
    private val english = setOf(
        "hello", "hi", "hey", "the", "and", "water", "cat", "dog", "house", "book",
        "good", "yes", "please", "thanks", "thank", "what", "where", "when", "who",
        "how", "this", "that", "with", "from", "have", "are", "was", "were", "you",
        "my", "your", "not", "but", "for", "she", "his", "her", "they", "them",
        "english", "china", "french", "word", "language",
    )

    private val french = setOf(
        "bonjour", "merci", "oui", "non", "maison", "homme", "femme", "jour", "nuit",
        "eau", "pain", "livre", "chien", "rouge", "bleu", "vert", "noir", "blanc",
        "petit", "grand", "avec", "dans", "pour", "mais", "donc", "car", "que", "qui",
        "quoi", "comment", "pourquoi", "aller", "etre", "avoir", "faire", "dire",
        "pouvoir", "vouloir", "savoir", "voir", "venir", "prendre", "parler", "aimer",
        "manger", "boire", "les", "une", "des", "est", "suis", "sont", "avez", "ont",
        "pas", "plus", "tres", "bien", "tout", "cette", "mon", "ton", "son", "notre",
        "votre", "leur", "ici", "elle", "nous", "vous", "ils", "elles", "dans", "sur",
        "bonjour", "francais", "chinoise", "dictionnaire",
    )

    private val frEndings = listOf(
        "aient", "issons", "issez", "irons", "eront", "erai", "eras", "eriez",
        "ions", "iez", "ons", "ez", "ais", "ait",
    )

    fun detect(raw: String): QueryLanguage {
        val text = raw.trim()
        if (text.isEmpty()) return QueryLanguage.LATIN
        if (text.any { isHan(it) }) return QueryLanguage.ZH
        if (Pinyin.hasExplicitTone(text) && Pinyin.analyze(text) != null) return QueryLanguage.PINYIN
        if (text.any { it in FRENCH_MARKS }) return QueryLanguage.FR
        val folded = foldLatin(text).filter { it.isLetter() }
        if (folded.isEmpty()) return QueryLanguage.LATIN
        if (folded in english) return QueryLanguage.EN
        if (folded in french) return QueryLanguage.FR
        val key = Pinyin.analyze(text)
        if (key != null && key.syllables.size >= 2 && key.plain == folded) return QueryLanguage.PINYIN
        if (folded.length >= 5 && frEndings.any { folded.endsWith(it) } && folded !in english) {
            return QueryLanguage.FR
        }
        return QueryLanguage.LATIN
    }

    fun isHan(ch: Char): Boolean {
        val c = ch.code
        return c in 0x3400..0x9FFF || c in 0xF900..0xFAFF
    }

    private val FRENCH_MARKS = "àâäéèêëïîôùûüçœæÀÂÄÉÈÊËÏÎÔÙÛÜÇŒÆ"
}
