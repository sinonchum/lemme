package app.cijing.dict

class VerbIndex(private val map: Map<String, List<ConjHit>>) {
    fun lookup(form: String): List<ConjHit> {
        val key = foldLatin(form).filter { it.isLetter() }
        if (key.length < 2) return emptyList()
        return map[key].orEmpty()
    }

    fun matchInfinitive(token: String): String? {
        val key = foldLatin(token).filter { it.isLetter() }
        if (key.length < 3) return null
        val hits = map[key].orEmpty()
        return hits.firstOrNull { it.tense == "inf" }?.infinitive
    }

    companion object {
        fun build(words: Collection<String>): VerbIndex = VerbIndex(Conjugator.index(words))
    }
}

fun verbsInGloss(gloss: String, index: VerbIndex): List<String> {
    val out = LinkedHashSet<String>()
    for (line in gloss.lineSequence()) {
        index.matchInfinitive(line.trim())?.let { out += it }
        for (match in TOKEN.findAll(line)) {
            index.matchInfinitive(match.value)?.let { out += it }
            if (out.size >= 4) return out.toList()
        }
    }
    return out.toList()
}

private val TOKEN = Regex("[A-Za-zÀ-ÿŒœ'-]+")
