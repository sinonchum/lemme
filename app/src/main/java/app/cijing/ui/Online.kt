package app.cijing.ui

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import app.cijing.ui.theme.LocalFlexaColors
import kotlinx.coroutines.*
import org.json.JSONObject
import org.jsoup.Jsoup
import java.net.URL
import javax.net.ssl.HttpsURLConnection

internal fun Context.lookupPrefs() = getSharedPreferences("lookup", Context.MODE_PRIVATE)
internal fun Context.online() = lookupPrefs().getBoolean("online", true)

internal fun senses(html: String, pair: String): List<String> {
    val result = linkedSetOf<String>()
    var lang = ""
    for (node in Jsoup.parse(html).select("h2, ol > li")) {
        if (node.tagName() == "h2") {
            lang = when (node.text().trim()) {
                "英語", "英语" -> "EN"
                "法語", "法语" -> "FR"
                "漢語", "汉语", "中文" -> "ZH"
                else -> ""
            }
        } else if (lang.isNotEmpty() && (pair == "ALL" || pair == lang) && node.parents().none { it.tagName() == "li" }) {
            node.select("dl, ul, ol, table, sup, style, .citation, .example").remove()
            val line = node.text().trim()
            if (line.length in 1..220) result.add("$lang  $line")
        }
        if (result.size >= 16) break
    }
    return result.toList()
}

internal fun fetchWiki(term: String, pair: String): List<String> {
    val url = URL("https://zh.wiktionary.org/w/api.php?action=parse&variant=zh-hans&format=json&prop=text&redirects=1&page=" + Uri.encode(term))
    val conn = url.openConnection() as HttpsURLConnection
    try {
        conn.connectTimeout = 4000
        conn.readTimeout = 6000
        conn.instanceFollowRedirects = false
        conn.setRequestProperty("User-Agent", "Lemme/3.2 (https://github.com/sinonchum/lemme)")
        check(conn.responseCode == 200)
        val json = conn.inputStream.bufferedReader().use { reader ->
            val buf = CharArray(8192)
            buildString {
                while (true) {
                    val count = reader.read(buf)
                    if (count < 0) break
                    check(length + count <= 2000000)
                    append(buf, 0, count)
                }
            }
        }
        val response = JSONObject(json)
        if (response.optJSONObject("error")?.optString("code") == "missingtitle") return emptyList()
        return senses(response.getJSONObject("parse").getJSONObject("text").getString("*"), pair)
    } finally { conn.disconnect() }
}

@Composable
internal fun Online(term: String, pair: String) {
    val context = LocalContext.current
    if (!context.online() || term.length !in 1..96 || term.any { it in "@:/\\\n\t" }) return
    val c = LocalFlexaColors.current
    val uri = LocalUriHandler.current
    var attempt by remember(term, pair) { mutableIntStateOf(0) }
    val rows by produceState<List<String>?>(null, term, pair, attempt) {
        value = null
        value = withContext(Dispatchers.IO) {
            try { fetchWiki(term, pair).ifEmpty { listOf("暂无匹配的在线释义") } }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { emptyList() }
        }
    }
    ReadingBlock("在线释义", "中文维基词典") {
        val items = rows
        when {
            items == null -> LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 12.dp))
            items.isEmpty() -> TextButton({ attempt++ }) { Text("暂时无法联网 · 重试", color = c.accent) }
            else -> items.forEach { Text(it, Modifier.padding(top = 10.dp), color = c.ink) }
        }
        TextButton({ runCatching { uri.openUri("https://zh.wiktionary.org/wiki/" + Uri.encode(term)) } }) {
            Text("查看原词条与贡献者 · CC BY-SA 4.0 ↗", color = c.accent)
        }
    }
    Spacer(Modifier.height(20.dp))
}
