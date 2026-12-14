package app.cijing.dict

import java.text.Normalizer

fun foldLatin(raw: String): String {
    val width = StringBuilder(raw.length)
    for (ch in raw) {
        val mapped = when (ch) {
            in '\uFF21'..'\uFF3A', in '\uFF41'..'\uFF5A', in '\uFF10'..'\uFF19' -> (ch.code - 0xFEE0).toChar()
            '’', '‘', '´', '`' -> '\''
            else -> ch
        }
        width.append(mapped)
    }
    val lower = width.toString().lowercase().replace("œ", "oe").replace("æ", "ae")
    val nfd = Normalizer.normalize(lower, Normalizer.Form.NFD)
    val stripped = StringBuilder(nfd.length)
    for (ch in nfd) {
        if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) stripped.append(ch)
    }
    return stripped.toString()
}

fun levenshtein(a: String, b: String, limit: Int = 2): Int {
    if (a == b) return 0
    if (kotlin.math.abs(a.length - b.length) > limit) return limit + 1
    var prev = IntArray(b.length + 1) { it }
    var cur = IntArray(b.length + 1)
    for (i in 1..a.length) {
        cur[0] = i
        var rowMin = cur[0]
        for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            cur[j] = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            if (cur[j] < rowMin) rowMin = cur[j]
        }
        if (rowMin > limit) return limit + 1
        val swap = prev
        prev = cur
        cur = swap
    }
    return prev[b.length]
}

fun prefixUpperBound(value: String): String {
    if (value.isEmpty()) return value
    val last = value.last()
    return if (last == Char.MAX_VALUE) value + "\u0000" else value.dropLast(1) + (last.code + 1).toChar()
}
