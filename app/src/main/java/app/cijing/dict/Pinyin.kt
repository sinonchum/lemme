package app.cijing.dict

data class PinyinKey(
    val plain: String,
    val numbered: String,
    val syllables: List<String>,
    val tones: List<Int>,
    val initials: String,
)

object Pinyin {
    private val toneMap: Map<Char, Pair<Char, Int>> = buildMap {
        fun put(marked: String, base: Char) {
            marked.forEachIndexed { index, ch -> put(ch, base to (index + 1)) }
        }
        put("āáǎà", 'a')
        put("ēéěè", 'e')
        put("īíǐì", 'i')
        put("ōóǒò", 'o')
        put("ūúǔù", 'u')
        put("ǖǘǚǜ", 'v')
    }

    fun hasExplicitTone(raw: String): Boolean {
        val lower = raw.lowercase()
        if (lower.any { it in toneMap }) return true
        return Regex("[a-z]+[1-5]").containsMatchIn(lower.replace("u:", "v"))
    }

    private val toneGlyph = mapOf(
        'a' to "āáǎàa",
        'e' to "ēéěèe",
        'i' to "īíǐìi",
        'o' to "ōóǒòo",
        'u' to "ūúǔùu",
        'ü' to "ǖǘǚǜü",
    )

    val syllables: Set<String> = SYLLABLE_TEXT.split(Regex("\\s+")).filter { it.isNotEmpty() }.toHashSet()

    fun analyze(raw: String): PinyinKey? {
        val segments = segments(raw)
        if (segments.isEmpty()) return null
        val syllables = ArrayList<String>()
        val tones = ArrayList<Int>()
        for (segment in segments) {
            val plainSeg = segment.cells.joinToString("") { it.base.toString() }
            if (plainSeg.isEmpty()) return null
            val parts = splitSyllables(plainSeg) ?: return null
            if (segment.digitTone != 0 && parts.size != 1) return null
            var offset = 0
            for (part in parts) {
                val slice = segment.cells.subList(offset, offset + part.length)
                val tone = when {
                    segment.digitTone != 0 -> segment.digitTone
                    else -> slice.firstOrNull { it.tone in 1..4 }?.tone ?: 0
                }
                syllables += part
                tones += tone
                offset += part.length
            }
        }
        if (syllables.isEmpty()) return null
        val plain = syllables.joinToString("")
        val numbered = buildString {
            syllables.forEachIndexed { index, syllable ->
                append(syllable)
                val tone = tones[index]
                if (tone in 1..5) append(tone)
            }
        }
        return PinyinKey(
            plain = plain,
            numbered = numbered,
            syllables = syllables,
            tones = tones,
            initials = syllables.joinToString("") { it.take(1) },
        )
    }

    fun toToneMarks(raw: String): String {
        val key = analyze(raw) ?: return raw.trim()
        return key.syllables.mapIndexed { index, syllable -> pretty(syllable, key.tones[index]) }.joinToString(" ")
    }

    fun toneNumber(markedSyllable: String): Int {
        for (ch in markedSyllable) {
            when (ch) {
                'ā', 'ē', 'ī', 'ō', 'ū', 'ǖ', 'Ā', 'Ē', 'Ī', 'Ō', 'Ū', 'Ǖ' -> return 1
                'á', 'é', 'í', 'ó', 'ú', 'ǘ', 'Á', 'É', 'Í', 'Ó', 'Ú', 'Ǘ' -> return 2
                'ǎ', 'ě', 'ǐ', 'ǒ', 'ǔ', 'ǚ', 'Ǎ', 'Ě', 'Ǐ', 'Ǒ', 'Ǔ', 'Ǚ' -> return 3
                'à', 'è', 'ì', 'ò', 'ù', 'ǜ', 'À', 'È', 'Ì', 'Ò', 'Ù', 'Ǜ' -> return 4
            }
        }
        return 0
    }

    fun splitSyllables(plain: String): List<String>? {
        if (plain.isEmpty()) return null
        val out = ArrayList<String>()
        var i = 0
        while (i < plain.length) {
            var matched: String? = null
            val max = minOf(6, plain.length - i)
            for (len in max downTo 1) {
                val sub = plain.substring(i, i + len)
                if (sub in syllables) {
                    matched = sub
                    break
                }
            }
            if (matched == null) return null
            out += matched
            i += matched.length
        }
        return out
    }

    private fun pretty(body: String, tone: Int): String {
        val chars = body.replace('v', 'ü').toCharArray()
        if (tone !in 1..4 || chars.isEmpty()) return String(chars)
        val index = vowelIndex(String(chars))
        if (index < 0) return String(chars)
        val glyph = toneGlyph[chars[index]] ?: return String(chars)
        chars[index] = glyph[tone - 1]
        return String(chars)
    }

    private fun vowelIndex(body: String): Int {
        val a = body.indexOf('a')
        if (a >= 0) return a
        val e = body.indexOf('e')
        if (e >= 0) return e
        val ou = body.indexOf("ou")
        if (ou >= 0) return ou
        for (i in body.lastIndex downTo 0) {
            if (body[i] in "aeiouü") return i
        }
        return -1
    }

    private data class Cell(val base: Char, val tone: Int)
    private data class Segment(val cells: List<Cell>, val digitTone: Int)

    private fun segments(raw: String): List<Segment> {
        val text = raw.trim().lowercase().replace("u:", "v")
        val out = ArrayList<Segment>()
        val cells = ArrayList<Cell>()
        var digitTone = 0
        fun flush() {
            if (cells.isEmpty() && digitTone == 0) return
            if (cells.isEmpty()) {
                cells.clear()
                digitTone = 0
                return
            }
            out += Segment(cells.toList(), digitTone)
            cells.clear()
            digitTone = 0
        }
        for (ch0 in text) {
            val ch = when (ch0) {
                in '\uFF21'..'\uFF3A', in '\uFF41'..'\uFF5A', in '\uFF10'..'\uFF19' -> (ch0.code - 0xFEE0).toChar()
                else -> ch0
            }
            when {
                ch.isWhitespace() || ch == '\'' || ch == '’' || ch == '-' -> flush()
                ch in '1'..'5' -> {
                    digitTone = ch - '0'
                    flush()
                }
                ch in 'a'..'z' -> cells += Cell(ch, 0)
                ch == 'ü' -> cells += Cell('v', 0)
                else -> {
                    val mapped = toneMap[ch]
                    if (mapped != null) cells += Cell(mapped.first, mapped.second)
                }
            }
        }
        flush()
        return out
    }
}

private const val SYLLABLE_TEXT = """
a ai an ang ao ba bai ban bang bao bei ben beng bi bian biao bie bin bing bo bu
ca cai can cang cao ce cen ceng cha chai chan chang chao che chen cheng chi chong chou chu chua chuai chuan chuang chui chun chuo ci cong cou cu cuan cui cun cuo
da dai dan dang dao de dei den deng di dia dian diao die ding diu dong dou du duan dui dun duo
e ei en eng er
fa fan fang fei fen feng fo fou fu
ga gai gan gang gao ge gei gen geng gong gou gu gua guai guan guang gui gun guo
ha hai han hang hao he hei hen heng hong hou hu hua huai huan huang hui hun huo
ji jia jian jiang jiao jie jin jing jiong jiu ju juan jue jun
ka kai kan kang kao ke ken keng kong kou ku kua kuai kuan kuang kui kun kuo
la lai lan lang lao le lei leng li lia lian liang liao lie lin ling liu lo long lou lu lv luan lue lve lun luo
ma mai man mang mao me mei men meng mi mian miao mie min ming miu mo mou mu
na nai nan nang nao ne nei nen neng ni nian niang niao nie nin ning niu nong nou nu nv nuan nue nve nuo
o ou
pa pai pan pang pao pei pen peng pi pian piao pie pin ping po pou pu
qi qia qian qiang qiao qie qin qing qiong qiu qu quan que qun
ran rang rao re ren reng ri rong rou ru rua ruan rui run ruo
sa sai san sang sao se sen seng sha shai shan shang shao she shei shen sheng shi shou shu shua shuai shuan shuang shui shun shuo si song sou su suan sui sun suo
ta tai tan tang tao te teng ti tian tiao tie ting tong tou tu tuan tui tun tuo
wa wai wan wang wei wen weng wo wu
xi xia xian xiang xiao xie xin xing xiong xiu xu xuan xue xun
ya yan yang yao ye yi yin ying yo yong you yu yuan yue yun
za zai zan zang zao ze zei zen zeng zha zhai zhan zhang zhao zhe zhei zhen zheng zhi zhong zhou zhu zhua zhuai zhuan zhuang zhui zhun zhuo zi zong zou zu zuan zui zun zuo
"""
