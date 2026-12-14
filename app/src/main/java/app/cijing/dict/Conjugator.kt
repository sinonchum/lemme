package app.cijing.dict

data class FormRow(val bare: String, val display: String, val index: Boolean = true)

data class TenseBlock(val mood: String, val tense: String, val rows: List<FormRow>)

data class Conjugation(
    val infinitive: String,
    val auxiliary: String,
    val eitherAuxiliary: Boolean,
    val blocks: List<TenseBlock>,
)

data class ConjHit(
    val infinitive: String,
    val mood: String,
    val tense: String,
    val bare: String,
)

object Conjugator {
    fun conjugate(raw: String): Conjugation? {
        val parsed = parse(raw) ?: return null
        val simple = simpleFor(parsed.base) ?: return null
        return assemble(parsed, simple)
    }

    fun lookup(form: String, infinitives: Iterable<String>): List<ConjHit> {
        val key = foldKey(form)
        if (key.length < 2) return emptyList()
        val out = ArrayList<ConjHit>()
        val seen = HashSet<String>()
        for (infinitive in infinitives) {
            val table = conjugate(infinitive) ?: continue
            for (block in table.blocks) {
                for (row in block.rows) {
                    if (!row.index || foldKey(row.bare) != key) continue
                    val stamp = "${table.infinitive}|${block.mood}|${block.tense}|${row.bare}"
                    if (seen.add(stamp)) {
                        out += ConjHit(table.infinitive, block.mood, block.tense, row.bare)
                    }
                }
            }
        }
        return out
    }

    fun index(infinitives: Iterable<String>): Map<String, List<ConjHit>> {
        val map = HashMap<String, MutableList<ConjHit>>()
        val seen = HashSet<String>()
        for (infinitive in infinitives) {
            val table = conjugate(infinitive) ?: continue
            fun add(bare: String, mood: String, tense: String) {
                val key = foldKey(bare)
                if (key.length < 2) return
                val stamp = "$key|${table.infinitive}|$mood|$tense|$bare"
                if (!seen.add(stamp)) return
                map.getOrPut(key) { ArrayList() }.add(ConjHit(table.infinitive, mood, tense, bare))
            }
            add(table.infinitive, "inf", "inf")
            for (block in table.blocks) {
                for (row in block.rows) if (row.index) add(row.bare, block.mood, block.tense)
            }
        }
        return map
    }

    private fun foldKey(value: String): String = foldLatin(value).filter { it.isLetter() }
}

private data class Parsed(val infinitive: String, val base: String, val reflexive: Boolean, val aspirate: Boolean)

private data class Pp(val ms: String, val fs: String, val mp: String, val fp: String)

private data class Simple(
    val present: List<String>,
    val imparfait: List<String>,
    val passe: List<String>,
    val future: List<String>,
    val conditional: List<String>,
    val subjunctive: List<String>,
    val subjunctiveImperfect: List<String>,
    val imperative: List<String>,
    val pp: String,
    val ppr: String,
    val impersonal: Boolean = false,
)

private val PERSONS = listOf("je", "tu", "il", "nous", "vous", "ils")
private val ASPIRATE = setOf(
    "haïr", "hair", "hacher", "hâter", "hater", "hausser", "heurter", "hisser",
    "hocher", "hurler", "haleter", "hanter", "harceler", "hérisser", "herisser",
)

private fun parse(raw: String): Parsed? {
    var text = raw.trim().lowercase().replace('’', '\'')
    if (text.isEmpty()) return null
    val reflexive = text.startsWith("se ") || text.startsWith("s'")
    var base = when {
        text.startsWith("se ") -> text.removePrefix("se ").trim()
        text.startsWith("s'") -> text.removePrefix("s'")
        else -> text
    }
    base = when (base) {
        "etre" -> "être"
        "naitre" -> "naître"
        else -> base
    }
    if (base.isEmpty()) return null
    val infinitive = if (reflexive) {
        if (base.first() in "aeiouàâäéèêëïîôùûühœ") "s'$base" else "se $base"
    } else {
        base
    }
    return Parsed(infinitive, base, reflexive, base in ASPIRATE)
}

private fun expandPp(ms: String): Pp = when (ms) {
    "été" -> Pp("été", "été", "été", "été")
    "dû" -> Pp("dû", "due", "dus", "dues")
    else -> if (ms.endsWith("s")) Pp(ms, ms + "e", ms, ms + "es") else Pp(ms, ms + "e", ms + "s", ms + "es")
}

private fun futurOf(stem: String) = listOf("${stem}ai", "${stem}as", "${stem}a", "${stem}ons", "${stem}ez", "${stem}ont")
private fun condOf(stem: String) = listOf("${stem}ais", "${stem}ais", "${stem}ait", "${stem}ions", "${stem}iez", "${stem}aient")

private fun subjImpf(passe: List<String>): List<String> {
    val tu = passe[1]
    val stem = if (tu.endsWith("s")) tu.dropLast(1) else tu
    val il = circumflexLast(stem) + "t"
    return listOf(stem + "sse", stem + "sses", il, stem + "ssions", stem + "ssiez", stem + "ssent")
}

private fun circumflexLast(stem: String): String {
    val map = mapOf('a' to 'â', 'e' to 'ê', 'i' to 'î', 'o' to 'ô', 'u' to 'û')
    val idx = stem.indexOfLast { it in map }
    if (idx < 0) return stem
    return stem.replaceRange(idx, idx + 1, map.getValue(stem[idx]).toString())
}

private fun derive(
    present: List<String>,
    passe: List<String>,
    futureStem: String,
    pp: String,
    ppr: String? = null,
    subjunctive: List<String>? = null,
    imparfait: List<String>? = null,
    imperative: List<String>? = null,
    impersonal: Boolean = false,
    dropImperativeS: Boolean = false,
): Simple {
    val nousStem = present[3].removeSuffix("ons")
    val imp = imparfait ?: listOf(
        nousStem + "ais", nousStem + "ais", nousStem + "ait",
        nousStem + "ions", nousStem + "iez", nousStem + "aient",
    )
    val ils = present[5]
    val subStem = if (ils.endsWith("ent")) ils.removeSuffix("ent") else nousStem
    val sub = subjunctive ?: listOf(
        subStem + "e", subStem + "es", subStem + "e", imp[3], imp[4], subStem + "ent",
    )
    val tuImp = if (dropImperativeS && present[1].endsWith("s")) present[1].dropLast(1) else present[1]
    val impv = imperative ?: listOf(tuImp, present[3], present[4])
    return Simple(
        present = present,
        imparfait = imp,
        passe = passe,
        future = futurOf(futureStem),
        conditional = condOf(futureStem),
        subjunctive = sub,
        subjunctiveImperfect = subjImpf(passe),
        imperative = impv,
        pp = pp,
        ppr = ppr ?: (nousStem + "ant"),
        impersonal = impersonal,
    )
}

private fun prefix(p: String, s: Simple): Simple = Simple(
    present = s.present.map { if (it.isEmpty()) "" else p + it },
    imparfait = s.imparfait.map { if (it.isEmpty()) "" else p + it },
    passe = s.passe.map { if (it.isEmpty()) "" else p + it },
    future = s.future.map { if (it.isEmpty()) "" else p + it },
    conditional = s.conditional.map { if (it.isEmpty()) "" else p + it },
    subjunctive = s.subjunctive.map { if (it.isEmpty()) "" else p + it },
    subjunctiveImperfect = s.subjunctiveImperfect.map { if (it.isEmpty()) "" else p + it },
    imperative = s.imperative.map { if (it.isEmpty()) "" else p + it },
    pp = p + s.pp,
    ppr = p + s.ppr,
    impersonal = s.impersonal,
)

private val ETRE_PRES = listOf("suis", "es", "est", "sommes", "êtes", "sont")
private val ETRE_IMPF = listOf("étais", "étais", "était", "étions", "étiez", "étaient")
private val ETRE_PS = listOf("fus", "fus", "fut", "fûmes", "fûtes", "furent")
private val ETRE_SUB = listOf("sois", "sois", "soit", "soyons", "soyez", "soient")
private val AVOIR_PRES = listOf("ai", "as", "a", "avons", "avez", "ont")
private val AVOIR_IMPF = listOf("avais", "avais", "avait", "avions", "aviez", "avaient")
private val AVOIR_PS = listOf("eus", "eus", "eut", "eûmes", "eûtes", "eurent")
private val AVOIR_SUB = listOf("aie", "aies", "ait", "ayons", "ayez", "aient")

private fun simpleFor(base: String): Simple? {
    exact(base)?.let { return it }
    suffixed(base)?.let { return it }
    if (base.endsWith("er")) return regularEr(base)
    if (isPartir(base)) return partirLike(base)
    if (isOuvrir(base)) return ouvrirLike(base)
    if (base.endsWith("cueillir")) return cueillirLike(base)
    if (base.endsWith("ir")) return regularIr(base)
    if (base.endsWith("re")) return regularRe(base)
    return null
}

private fun exact(base: String): Simple? = when (base) {
    "être" -> derive(
        present = ETRE_PRES,
        passe = ETRE_PS,
        futureStem = "ser",
        pp = "été",
        ppr = "étant",
        subjunctive = ETRE_SUB,
        imparfait = ETRE_IMPF,
        imperative = listOf("sois", "soyons", "soyez"),
    )
    "avoir" -> derive(
        present = AVOIR_PRES,
        passe = AVOIR_PS,
        futureStem = "aur",
        pp = "eu",
        ppr = "ayant",
        subjunctive = AVOIR_SUB,
        imperative = listOf("aie", "ayons", "ayez"),
    )
    "aller" -> derive(
        present = listOf("vais", "vas", "va", "allons", "allez", "vont"),
        passe = listOf("allai", "allas", "alla", "allâmes", "allâtes", "allèrent"),
        futureStem = "ir",
        pp = "allé",
        subjunctive = listOf("aille", "ailles", "aille", "allions", "alliez", "aillent"),
        imperative = listOf("va", "allons", "allez"),
    )
    "falloir" -> impersonal(
        present = "faut", imparfait = "fallait", futur = "faudra", passe = "fallut",
        sub = "faille", pp = "fallu", ppr = "",
    )
    "pleuvoir" -> impersonal(
        present = "pleut", imparfait = "pleuvait", futur = "pleuvra", passe = "plut",
        sub = "pleuve", pp = "plu", ppr = "pleuvant",
    )
    "asseoir", "rasseoir" -> {
        val p = if (base == "rasseoir") "r" else ""
        prefix(p, derive(
            present = listOf("assieds", "assieds", "assied", "asseyons", "asseyez", "asseyent"),
            passe = listOf("assis", "assis", "assit", "assîmes", "assîtes", "assirent"),
            futureStem = "assiér",
            pp = "assis",
            ppr = "asseyant",
        ))
    }
    "maudire" -> derive(
        present = listOf("maudis", "maudis", "maudit", "maudissons", "maudissez", "maudissent"),
        passe = listOf("maudis", "maudis", "maudit", "maudîmes", "maudîtes", "maudirent"),
        futureStem = "maudir",
        pp = "maudit",
    )
    else -> null
}

private fun impersonal(present: String, imparfait: String, futur: String, passe: String, sub: String, pp: String, ppr: String): Simple {
    fun only(form: String) = listOf("", "", form, "", "", "")
    val ps = only(passe)
    return Simple(
        present = only(present),
        imparfait = only(imparfait),
        passe = ps,
        future = only(futur),
        conditional = only(futur.dropLast(1) + "ait"),
        subjunctive = only(sub),
        subjunctiveImperfect = only(circumflexLast(passe.dropLast(1)) + "t"),
        imperative = listOf("", "", ""),
        pp = pp,
        ppr = ppr,
        impersonal = true,
    )
}

private fun suffixed(base: String): Simple? {
    fun take(suffix: String, core: Simple, future: ((String) -> String)? = null): Simple? {
        if (base != suffix && !base.endsWith(suffix)) return null
        val p = base.removeSuffix(suffix)
        val built = prefix(p, core)
        return if (future == null) built else built.copy(future = futurOf(future(p)), conditional = condOf(future(p)))
    }
    take("faire", faire())?.let { return it }
    if (base.endsWith("dire")) {
        val p = base.removeSuffix("dire")
        val vous = if (p.isEmpty() || p == "re") "${p}dites" else "${p}disez"
        return prefix(p, dire()).let { it.copy(present = it.present.toMutableList().also { l -> l[4] = vous }, imperative = listOf(it.imperative[0], it.imperative[1], vous)) }
    }
    take("prendre", prendre())?.let { return it }
    take("mettre", mettre())?.let { return it }
    if (base.endsWith("venir")) return prefix(base.removeSuffix("venir"), venir())
    if (base.endsWith("tenir")) return prefix(base.removeSuffix("tenir"), tenir())
    take("crire", ecrire())?.let { return it }
    if (base.endsWith("lire")) return prefix(base.removeSuffix("lire"), lire())
    take("boire", boire())?.let { return it }
    take("croire", croire())?.let { return it }
    if (base.endsWith("cevoir")) return prefix(base.removeSuffix("cevoir"), cevoir())
    if (base == "savoir") return savoir()
    if (base == "pouvoir") return pouvoir()
    if (base == "vouloir" || base == "revouloir") {
        val p = if (base.startsWith("re")) "re" else ""
        return prefix(p, vouloir())
    }
    if (base.endsWith("devoir")) return prefix(base.removeSuffix("devoir"), devoir())
    if (base.endsWith("valoir")) return prefix(base.removeSuffix("valoir"), valoir())
    if (base.endsWith("voir")) {
        val futureStem = if (base == "prévoir" || base == "pourvoir") base else base.removeSuffix("voir") + "verr"
        return prefix(base.removeSuffix("voir"), voir()).let {
            it.copy(future = futurOf(futureStem), conditional = condOf(futureStem))
        }
    }
    if (base.endsWith("connaître") || base.endsWith("connaitre")) {
        return prefix(base.removeSuffix("connaître").removeSuffix("connaitre"), connaitre())
    }
    if (base.endsWith("paraître") || base.endsWith("paraitre")) {
        return prefix(base.removeSuffix("paraître").removeSuffix("paraitre"), paraitre())
    }
    if (base == "naître" || base == "naitre" || base.endsWith("renaître") || base.endsWith("renaitre")) {
        val p = when {
            base.startsWith("re") -> "re"
            else -> ""
        }
        return prefix(p, naitre())
    }
    take("suivre", suivre())?.let { return it }
    take("vivre", vivre())?.let { return it }
    if (base.endsWith("aindre")) return indre(base.removeSuffix("aindre"), "ain")
    if (base.endsWith("eindre")) return indre(base.removeSuffix("eindre"), "ein")
    if (base.endsWith("oindre")) return indre(base.removeSuffix("oindre"), "oin")
    if (base == "nuire" || base == "luire") return nuireLuire(base)
    if (base.endsWith("uire")) return uire(base.removeSuffix("uire"))
    if (base.endsWith("quérir")) return querir(base.removeSuffix("quérir"))
    if (base == "mourir") return mourir()
    if (base.endsWith("courir")) return prefix(base.removeSuffix("courir"), courir())
    if (base.endsWith("battre")) return prefix(base.removeSuffix("battre"), battre())
    if (base.endsWith("clure")) return prefix(base.removeSuffix("clure"), clure())
    if (base.endsWith("vaincre")) return prefix(base.removeSuffix("vaincre"), vaincre())
    if (base.endsWith("rire") && !base.endsWith("crire")) return prefix(base.removeSuffix("rire"), rire())
    if (base.endsWith("plaire")) return prefix(base.removeSuffix("plaire"), plaire())
    if (base.endsWith("taire")) return prefix(base.removeSuffix("taire"), taire())
    return null
}

private fun faire() = derive(
    present = listOf("fais", "fais", "fait", "faisons", "faites", "font"),
    passe = listOf("fis", "fis", "fit", "fîmes", "fîtes", "firent"),
    futureStem = "fer",
    pp = "fait",
    subjunctive = listOf("fasse", "fasses", "fasse", "fassions", "fassiez", "fassent"),
)
private fun dire() = derive(
    present = listOf("dis", "dis", "dit", "disons", "dites", "disent"),
    passe = listOf("dis", "dis", "dit", "dîmes", "dîtes", "dirent"),
    futureStem = "dir",
    pp = "dit",
)
private fun prendre() = derive(
    present = listOf("prends", "prends", "prend", "prenons", "prenez", "prennent"),
    passe = listOf("pris", "pris", "prit", "prîmes", "prîtes", "prirent"),
    futureStem = "prendr",
    pp = "pris",
)
private fun mettre() = derive(
    present = listOf("mets", "mets", "met", "mettons", "mettez", "mettent"),
    passe = listOf("mis", "mis", "mit", "mîmes", "mîtes", "mirent"),
    futureStem = "mettr",
    pp = "mis",
)
private fun venir() = derive(
    present = listOf("viens", "viens", "vient", "venons", "venez", "viennent"),
    passe = listOf("vins", "vins", "vint", "vînmes", "vîntes", "vinrent"),
    futureStem = "viendr",
    pp = "venu",
)
private fun tenir() = derive(
    present = listOf("tiens", "tiens", "tient", "tenons", "tenez", "tiennent"),
    passe = listOf("tins", "tins", "tint", "tînmes", "tîntes", "tinrent"),
    futureStem = "tiendr",
    pp = "tenu",
)
private fun ecrire() = derive(
    present = listOf("cris", "cris", "crit", "crivons", "crivez", "crivent"),
    passe = listOf("crivis", "crivis", "crivit", "crivîmes", "crivîtes", "crivirent"),
    futureStem = "crir",
    pp = "crit",
)
private fun lire() = derive(
    present = listOf("lis", "lis", "lit", "lisons", "lisez", "lisent"),
    passe = listOf("lus", "lus", "lut", "lûmes", "lûtes", "lurent"),
    futureStem = "lir",
    pp = "lu",
)
private fun boire() = derive(
    present = listOf("bois", "bois", "boit", "buvons", "buvez", "boivent"),
    passe = listOf("bus", "bus", "but", "bûmes", "bûtes", "burent"),
    futureStem = "boir",
    pp = "bu",
)
private fun croire() = derive(
    present = listOf("crois", "crois", "croit", "croyons", "croyez", "croient"),
    passe = listOf("crus", "crus", "crut", "crûmes", "crûtes", "crurent"),
    futureStem = "croir",
    pp = "cru",
)
private fun cevoir() = derive(
    present = listOf("çois", "çois", "çoit", "cevons", "cevez", "çoivent"),
    passe = listOf("çus", "çus", "çut", "çûmes", "çûtes", "çurent"),
    futureStem = "cevr",
    pp = "çu",
)
private fun voir() = derive(
    present = listOf("vois", "vois", "voit", "voyons", "voyez", "voient"),
    passe = listOf("vis", "vis", "vit", "vîmes", "vîtes", "virent"),
    futureStem = "verr",
    pp = "vu",
)
private fun savoir() = derive(
    present = listOf("sais", "sais", "sait", "savons", "savez", "savent"),
    passe = listOf("sus", "sus", "sut", "sûmes", "sûtes", "surent"),
    futureStem = "saur",
    pp = "su",
    ppr = "sachant",
    subjunctive = listOf("sache", "saches", "sache", "sachions", "sachiez", "sachent"),
    imperative = listOf("sache", "sachons", "sachez"),
)
private fun pouvoir() = derive(
    present = listOf("peux", "peux", "peut", "pouvons", "pouvez", "peuvent"),
    passe = listOf("pus", "pus", "put", "pûmes", "pûtes", "purent"),
    futureStem = "pourr",
    pp = "pu",
    subjunctive = listOf("puisse", "puisses", "puisse", "puissions", "puissiez", "puissent"),
    imperative = listOf("", "", ""),
)
private fun vouloir() = derive(
    present = listOf("veux", "veux", "veut", "voulons", "voulez", "veulent"),
    passe = listOf("voulus", "voulus", "voulut", "voulûmes", "voulûtes", "voulurent"),
    futureStem = "voudr",
    pp = "voulu",
    subjunctive = listOf("veuille", "veuilles", "veuille", "voulions", "vouliez", "veuillent"),
    imperative = listOf("veuille", "voulons", "veuillez"),
)
private fun devoir() = derive(
    present = listOf("dois", "dois", "doit", "devons", "devez", "doivent"),
    passe = listOf("dus", "dus", "dut", "dûmes", "dûtes", "durent"),
    futureStem = "devr",
    pp = "dû",
)
private fun valoir() = derive(
    present = listOf("vaux", "vaux", "vaut", "valons", "valez", "valent"),
    passe = listOf("valus", "valus", "valut", "valûmes", "valûtes", "valurent"),
    futureStem = "vaudr",
    pp = "valu",
    subjunctive = listOf("vaille", "vailles", "vaille", "valions", "valiez", "vaillent"),
)
private fun connaitre() = derive(
    present = listOf("connais", "connais", "connaît", "connaissons", "connaissez", "connaissent"),
    passe = listOf("connus", "connus", "connut", "connûmes", "connûtes", "connurent"),
    futureStem = "connaîtr",
    pp = "connu",
)
private fun paraitre() = derive(
    present = listOf("parais", "parais", "paraît", "paraissons", "paraissez", "paraissent"),
    passe = listOf("parus", "parus", "parut", "parûmes", "parûtes", "parurent"),
    futureStem = "paraîtr",
    pp = "paru",
)
private fun naitre() = derive(
    present = listOf("nais", "nais", "naît", "naissons", "naissez", "naissent"),
    passe = listOf("naquis", "naquis", "naquit", "naquîmes", "naquîtes", "naquirent"),
    futureStem = "naîtr",
    pp = "né",
)
private fun suivre() = derive(
    present = listOf("suis", "suis", "suit", "suivons", "suivez", "suivent"),
    passe = listOf("suivis", "suivis", "suivit", "suivîmes", "suivîtes", "suivirent"),
    futureStem = "suivr",
    pp = "suivi",
)
private fun vivre() = derive(
    present = listOf("vis", "vis", "vit", "vivons", "vivez", "vivent"),
    passe = listOf("vécus", "vécus", "vécut", "vécûmes", "vécûtes", "vécurent"),
    futureStem = "vivr",
    pp = "vécu",
)
private fun courir() = derive(
    present = listOf("cours", "cours", "court", "courons", "courez", "courent"),
    passe = listOf("courus", "courus", "courut", "courûmes", "courûtes", "coururent"),
    futureStem = "courr",
    pp = "couru",
)
private fun mourir() = derive(
    present = listOf("meurs", "meurs", "meurt", "mourons", "mourez", "meurent"),
    passe = listOf("mourus", "mourus", "mourut", "mourûmes", "mourûtes", "moururent"),
    futureStem = "mourr",
    pp = "mort",
)
private fun battre() = derive(
    present = listOf("bats", "bats", "bat", "battons", "battez", "battent"),
    passe = listOf("battis", "battis", "battit", "battîmes", "battîtes", "battirent"),
    futureStem = "battr",
    pp = "battu",
)
private fun clure() = derive(
    present = listOf("clus", "clus", "clut", "cluons", "cluez", "cluent"),
    passe = listOf("clus", "clus", "clut", "clûmes", "clûtes", "clurent"),
    futureStem = "clur",
    pp = "clu",
)
private fun vaincre() = derive(
    present = listOf("vaincs", "vaincs", "vainc", "vainquons", "vainquez", "vainquent"),
    passe = listOf("vainquis", "vainquis", "vainquit", "vainquîmes", "vainquîtes", "vainquirent"),
    futureStem = "vaincr",
    pp = "vaincu",
)
private fun rire() = derive(
    present = listOf("ris", "ris", "rit", "rions", "riez", "rient"),
    passe = listOf("ris", "ris", "rit", "rîmes", "rîtes", "rirent"),
    futureStem = "rir",
    pp = "ri",
)
private fun plaire() = derive(
    present = listOf("plais", "plais", "plaît", "plaisons", "plaisez", "plaisent"),
    passe = listOf("plus", "plus", "plut", "plûmes", "plûtes", "plurent"),
    futureStem = "plair",
    pp = "plu",
)
private fun taire() = derive(
    present = listOf("tais", "tais", "tait", "taisons", "taisez", "taisent"),
    passe = listOf("tus", "tus", "tut", "tûmes", "tûtes", "turent"),
    futureStem = "tair",
    pp = "tu",
)

private fun indre(prefix: String, vowel: String): Simple = prefix(
    prefix,
    derive(
        present = listOf("${vowel}s", "${vowel}s", "${vowel}t", "${vowel}gnons", "${vowel}gnez", "${vowel}gnent"),
        passe = listOf("${vowel}gnis", "${vowel}gnis", "${vowel}gnit", "${vowel}gnîmes", "${vowel}gnîtes", "${vowel}gnirent"),
        futureStem = "${vowel}dr",
        pp = "${vowel}t",
    ),
)

private fun uire(prefix: String): Simple = prefix(
    prefix,
    derive(
        present = listOf("uis", "uis", "uit", "uisons", "uisez", "uisent"),
        passe = listOf("uisis", "uisis", "uisit", "uisîmes", "uisîtes", "uisirent"),
        futureStem = "uir",
        pp = "uit",
    ),
)

private fun nuireLuire(base: String): Simple {
    val p = if (base == "nuire") "nu" else "lu"
    return derive(
        present = listOf("${p}is", "${p}is", "${p}it", "${p}isons", "${p}isez", "${p}isent"),
        passe = listOf("${p}isis", "${p}isis", "${p}isit", "${p}isîmes", "${p}isîtes", "${p}isirent"),
        futureStem = "${p}ir",
        pp = "${p}i",
    )
}

private fun querir(prefix: String): Simple = prefix(
    prefix,
    derive(
        present = listOf("quiers", "quiers", "quiert", "quérons", "quérez", "quièrent"),
        passe = listOf("quis", "quis", "quit", "quîmes", "quîtes", "quirent"),
        futureStem = "querr",
        pp = "quis",
    ),
)

private val GRAVE_ELER = setOf(
    "acheter", "racheter", "bégueter", "corseter", "crocheter", "fileter", "fureter", "haleter",
    "celer", "receler", "déceler", "ciseler", "geler", "dégeler", "peler", "modeler",
    "démanteler", "écarteler", "marteler", "harceler",
)

private fun regularEr(base: String): Simple {
    val stem = base.removeSuffix("er")
    val envoyer = base.endsWith("envoyer")
    val yer = base.endsWith("yer")
    val cer = base.endsWith("cer")
    val ger = base.endsWith("ger")
    val eler = base.endsWith("eler") || base.endsWith("eter")
    val double = eler && base !in GRAVE_ELER && !yer
    val grave = !double && !yer && plainEBeforeConsonant(stem)
    val aigu = !grave && !double && !yer && acuteBeforeConsonant(stem)
    val jeStem = when {
        yer -> base.removeSuffix("yer") + "i"
        double -> stem + stem.last()
        grave -> replaceLast(stem, 'e', 'è')
        aigu -> replaceLast(stem, 'é', 'è')
        else -> stem
    }
    val yStem = if (yer) base.removeSuffix("yer") + "y" else stem
    val nousStem = when {
        yer -> yStem
        cer -> stem.dropLast(1) + "ç"
        ger -> stem + "e"
        else -> stem
    }
    val present = listOf(
        jeStem + "e", jeStem + "es", jeStem + "e",
        nousStem + "ons", yStem + "ez", jeStem + "ent",
    )
    val soft = when {
        cer -> stem.dropLast(1) + "ç"
        ger -> stem + "e"
        else -> stem
    }
    val imparfait = listOf(
        soft + "ais", soft + "ais", soft + "ait", stem + "ions", stem + "iez", soft + "aient",
    )
    val passe = listOf(
        soft + "ai", soft + "as", soft + "a", soft + "âmes", soft + "âtes", stem + "èrent",
    )
    val futureStem = when {
        envoyer -> base.removeSuffix("envoyer") + "enverr"
        yer -> base.removeSuffix("yer") + "ier"
        double || grave -> jeStem + "er"
        else -> base
    }
    val sub = listOf(
        present[0], present[1], present[2], stem + "ions", stem + "iez", present[5],
    )
    val ppr = when {
        cer -> stem.dropLast(1) + "çant"
        ger -> stem + "eant"
        else -> stem + "ant"
    }
    return derive(
        present = present,
        passe = passe,
        futureStem = futureStem,
        pp = stem + "é",
        ppr = ppr,
        subjunctive = sub,
        imparfait = imparfait,
        dropImperativeS = true,
    )
}

private fun plainEBeforeConsonant(stem: String): Boolean {
    val idx = stem.indexOfLast { it == 'e' }
    if (idx < 0 || idx == stem.lastIndex) return false
    return stem.substring(idx + 1).all { it !in "aàâeéèêëiîïoôuûüœy" }
}

private fun acuteBeforeConsonant(stem: String): Boolean {
    val idx = stem.indexOfLast { it == 'é' }
    if (idx < 0 || idx == stem.lastIndex) return false
    return stem.substring(idx + 1).all { it !in "aàâeéèêëiîïoôuûüœy" }
}

private fun replaceLast(stem: String, from: Char, to: Char): String {
    val idx = stem.lastIndexOf(from)
    if (idx < 0) return stem
    return stem.replaceRange(idx, idx + 1, to.toString())
}

private fun isPartir(base: String): Boolean {
    val suffixes = listOf("partir", "sortir", "dormir", "mentir", "sentir", "servir")
    return suffixes.any { base == it || base.endsWith(it) }
}

private fun partirLike(base: String): Simple {
    val suffix = listOf("partir", "sortir", "dormir", "mentir", "sentir", "servir").first { base.endsWith(it) }
    val head = base.removeSuffix(suffix)
    val stem = suffix.removeSuffix("ir")
    val je = stem.dropLast(1) + "s"
    val il = if (stem.endsWith("t")) stem else stem.dropLast(1) + "t"
    return prefix(head, derive(
        present = listOf(je, je, il, stem + "ons", stem + "ez", stem + "ent"),
        passe = listOf(stem + "is", stem + "is", stem + "it", stem + "îmes", stem + "îtes", stem + "irent"),
        futureStem = suffix,
        pp = stem + "i",
    ))
}

private fun isOuvrir(base: String): Boolean {
    val suffixes = listOf("ouvrir", "couvrir", "offrir", "souffrir")
    return suffixes.any { base == it || base.endsWith(it) }
}

private fun ouvrirLike(base: String): Simple {
    val suffix = listOf("ouvrir", "couvrir", "offrir", "souffrir").first { base.endsWith(it) }
    val head = base.removeSuffix(suffix)
    val stem = suffix.removeSuffix("ir")
    val pp = suffix.removeSuffix("rir") + "ert"
    return prefix(head, derive(
        present = listOf(stem + "e", stem + "es", stem + "e", stem + "ons", stem + "ez", stem + "ent"),
        passe = listOf(stem + "is", stem + "is", stem + "it", stem + "îmes", stem + "îtes", stem + "irent"),
        futureStem = suffix,
        pp = pp,
        dropImperativeS = true,
    ))
}

private fun cueillirLike(base: String): Simple {
    val head = base.removeSuffix("cueillir")
    return prefix(head, derive(
        present = listOf("cueille", "cueilles", "cueille", "cueillons", "cueillez", "cueillent"),
        passe = listOf("cueillis", "cueillis", "cueillit", "cueillîmes", "cueillîtes", "cueillirent"),
        futureStem = "cueiller",
        pp = "cueilli",
        dropImperativeS = true,
    ))
}

private fun regularIr(base: String): Simple {
    val stem = base.removeSuffix("ir")
    return derive(
        present = listOf(
            stem + "is", stem + "is", stem + "it",
            stem + "issons", stem + "issez", stem + "issent",
        ),
        passe = listOf(stem + "is", stem + "is", stem + "it", stem + "îmes", stem + "îtes", stem + "irent"),
        futureStem = base,
        pp = stem + "i",
    )
}

private fun regularRe(base: String): Simple {
    val stem = base.removeSuffix("re")
    val il = if (stem.endsWith("d") || stem.endsWith("t")) stem else stem + "t"
    return derive(
        present = listOf(stem + "s", stem + "s", il, stem + "ons", stem + "ez", stem + "ent"),
        passe = listOf(stem + "is", stem + "is", stem + "it", stem + "îmes", stem + "îtes", stem + "irent"),
        futureStem = stem + "r",
        pp = stem + "u",
    )
}

private fun usesEtre(base: String, reflexive: Boolean): Pair<String, Boolean> {
    if (reflexive) return "être" to false
    val either = listOf("passer", "descendre", "monter", "sortir", "retourner").any {
        base == it || base.endsWith(it)
    }
    val etre = either || venirEtre(base) || listOf(
        "aller", "arriver", "entrer", "rentrer", "partir", "rester", "tomber", "mourir",
        "naître", "décéder",
    ).any { base == it || (base.endsWith(it) && base.length > it.length) }
    return (if (etre) "être" else "avoir") to either
}

private fun venirEtre(base: String): Boolean {
    if (!base.endsWith("venir")) return false
    return base.removeSuffix("venir") in setOf("", "de", "re", "par", "sur", "inter", "pro", "ad")
}

private fun assemble(parsed: Parsed, simple: Simple): Conjugation {
    val (auxName, either) = usesEtre(parsed.base, parsed.reflexive)
    val auxPres = if (auxName == "être") ETRE_PRES else AVOIR_PRES
    val auxImpf = if (auxName == "être") ETRE_IMPF else AVOIR_IMPF
    val auxPs = if (auxName == "être") ETRE_PS else AVOIR_PS
    val auxFut = if (auxName == "être") futurOf("ser") else futurOf("aur")
    val auxCond = if (auxName == "être") condOf("ser") else condOf("aur")
    val auxSub = if (auxName == "être") ETRE_SUB else AVOIR_SUB
    val auxSubImpf = if (auxName == "être") subjImpf(ETRE_PS) else subjImpf(AVOIR_PS)
    val pp = expandPp(simple.pp)
    val blocks = listOf(
        block("ind", "pres", simple.present, parsed, que = false, compound = false, pp = pp),
        block("ind", "impf", simple.imparfait, parsed, que = false, compound = false, pp = pp),
        block("ind", "ps", simple.passe, parsed, que = false, compound = false, pp = pp),
        block("ind", "fut", simple.future, parsed, que = false, compound = false, pp = pp),
        compound("ind", "pc", auxPres, parsed, pp, auxName == "être"),
        compound("ind", "pqp", auxImpf, parsed, pp, auxName == "être"),
        compound("ind", "pa", auxPs, parsed, pp, auxName == "être"),
        compound("ind", "fa", auxFut, parsed, pp, auxName == "être"),
        block("cond", "pres", simple.conditional, parsed, que = false, compound = false, pp = pp),
        compound("cond", "past", auxCond, parsed, pp, auxName == "être"),
        block("subj", "pres", simple.subjunctive, parsed, que = true, compound = false, pp = pp),
        compound("subj", "past", auxSub, parsed, pp, auxName == "être", que = true),
        block("subj", "impf", simple.subjunctiveImperfect, parsed, que = true, compound = false, pp = pp),
        compound("subj", "pqp", auxSubImpf, parsed, pp, auxName == "être", que = true),
        imperative(simple.imperative, parsed),
        participles(simple, pp, auxName),
    )
    return Conjugation(parsed.infinitive, auxName, either, blocks.filter { it.rows.any { row -> row.display.isNotEmpty() } })
}

private fun block(
    mood: String,
    tense: String,
    forms: List<String>,
    parsed: Parsed,
    que: Boolean,
    compound: Boolean,
    pp: Pp,
): TenseBlock {
    val rows = ArrayList<FormRow>()
    forms.forEachIndexed { index, bare ->
        if (bare.isEmpty()) return@forEachIndexed
        val person = PERSONS[index]
        val display = speak(person, bare, parsed, que)
        rows += FormRow(bare, display, index = !compound)
    }
    return TenseBlock(mood, tense, rows)
}

private fun imperative(forms: List<String>, parsed: Parsed): TenseBlock {
    val rows = ArrayList<FormRow>()
    forms.forEachIndexed { index, bare ->
        if (bare.isEmpty()) return@forEachIndexed
        val display = if (!parsed.reflexive) bare else {
            val pro = listOf("toi", "nous", "vous")[index]
            "$bare-$pro"
        }
        rows += FormRow(bare, display, index = true)
    }
    return TenseBlock("imp", "pres", rows)
}

private fun participles(simple: Simple, pp: Pp, aux: String): TenseBlock {
    val pastInf = if (aux == "être") "être ${pp.ms}(e)" else "avoir ${pp.ms}"
    val rows = listOf(
        FormRow(simple.ppr, simple.ppr),
        FormRow(pp.ms, "${pp.ms}, ${pp.fs}, ${pp.mp}, ${pp.fp}"),
        FormRow(pp.fs, "", index = true),
        FormRow(pp.mp, "", index = true),
        FormRow(pp.fp, "", index = true),
        FormRow("en ${simple.ppr}", "en ${simple.ppr}", index = false),
        FormRow(pastInf, pastInf, index = false),
    ).filter { it.bare.isNotEmpty() }
    return TenseBlock("part", "all", rows)
}

private fun compound(
    mood: String,
    tense: String,
    auxForms: List<String>,
    parsed: Parsed,
    pp: Pp,
    etre: Boolean,
    que: Boolean = false,
): TenseBlock {
    val rows = ArrayList<FormRow>()
    auxForms.forEachIndexed { index, aux ->
        if (aux.isEmpty()) return@forEachIndexed
        val person = PERSONS[index]
        val agree = agreement(pp, person, etre)
        val display = compoundDisplay(person, aux, agree, parsed, etre, pp, que)
        rows += FormRow("$aux ${pp.ms}", display, index = false)
    }
    return TenseBlock(mood, tense, rows)
}

private fun agreement(pp: Pp, person: String, etre: Boolean): String {
    if (!etre) return pp.ms
    return when (person) {
        "je", "tu" -> "${pp.ms}(e)"
        "nous" -> "${pp.ms}(e)s"
        "vous" -> "${pp.ms}(e)(s)"
        "ils" -> pp.mp
        else -> pp.ms
    }
}

private fun compoundDisplay(
    person: String,
    aux: String,
    agree: String,
    parsed: Parsed,
    etre: Boolean,
    pp: Pp,
    que: Boolean,
): String {
    fun core(): String {
        if (etre && person == "il") {
            val left = attach(person, aux, parsed, elle = false)
            val right = attach("elle", aux, parsed, elle = true)
            return "$left ${pp.ms} / $right ${pp.fs}"
        }
        if (etre && person == "ils") {
            val left = attach("ils", aux, parsed, elle = false)
            val right = attach("elles", aux, parsed, elle = true)
            return "$left ${pp.mp} / $right ${pp.fp}"
        }
        return attach(person, aux, parsed, elle = false) + " " + agree
    }
    val text = core()
    return if (que) elide("que", text, false) else text
}

private fun attach(person: String, aux: String, parsed: Parsed, elle: Boolean): String {
    if (!parsed.reflexive) return elide(person, aux, parsed.aspirate)
    val pro = when (person) {
        "je" -> "me"
        "tu" -> "te"
        "nous" -> "nous"
        "vous" -> "vous"
        else -> "se"
    }
    return elide(person, elide(pro, aux, false), false)
}

private fun speak(person: String, bare: String, parsed: Parsed, que: Boolean): String {
    val core = if (!parsed.reflexive) {
        elide(person, bare, parsed.aspirate)
    } else {
        val pro = when (person) {
            "je" -> "me"
            "tu" -> "te"
            "nous" -> "nous"
            "vous" -> "vous"
            else -> "se"
        }
        elide(person, elide(pro, bare, parsed.aspirate), false)
    }
    return if (que) elide("que", core, false) else core
}

private fun elide(left: String, right: String, aspirate: Boolean): String {
    if (left.isEmpty()) return right
    if (right.isEmpty()) return left
    val c = right[0].lowercaseChar()
    val blocked = c == 'h' && aspirate
    val vowel = !blocked && c in "aeiouàâäéèêëïîôùûüœh"
    if (vowel && left in setOf("je", "me", "te", "se", "le", "la", "ne", "que", "de")) {
        return left.dropLast(1) + "'" + right
    }
    return "$left $right"
}
