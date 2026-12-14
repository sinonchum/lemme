package app.cijing.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import app.cijing.AppContainer
import app.cijing.R
import app.cijing.data.*
import app.cijing.speech.Speaker
import app.cijing.ui.theme.LocalFlexaColors
import java.util.Locale
import kotlinx.coroutines.*

private data class Article(val phonetic: String, val meanings: List<String>, val examples: List<String>)

private val articles = mapOf(
    (2 to "repasser") to Article("/ʁə.pɑ.se/", listOf("v.t.  熨平，熨烫（衣物）", "v.i.  再经过；再来，回头再来", "v.t.  重考；重新参加（考试）"),
        listOf("repasser une chemise   熨衬衫", "Je repasserai demain.   我明天再来。", "repasser un examen   重考", "un fer à repasser   熨斗")),
    (1 to "rogue") to Article("英 /rəʊɡ/     美 /roʊɡ/", listOf("n.  无赖，骗子；淘气鬼", "n.  离群的野兽", "adj.  失控的；擅自行动的"),
        listOf("a lovable rogue   讨人喜欢的淘气鬼", "a rogue trader   擅自违规交易的交易员", "a rogue elephant   离群的象")),
    (2 to "rogue") to Article("/ʁɔɡ/", listOf("adj.  傲慢的，态度生硬的"), listOf("un ton rogue   傲慢的口气")),
)

private fun Hit.lines(): List<String> = articles[source to head.lowercase()]?.meanings ?: when (this) {
    is Hit.Word -> senses.map { it.simp }
    is Hit.Verb -> meanings.map { it.simp }
}

@Composable
internal fun Suggestion(hit: Hit, input: String, click: () -> Unit) {
    val colors = LocalFlexaColors.current
    val title = if (hit.score != 80 && !input.equals(hit.head, true)) "$input → ${hit.head}" else hit.head
    Row(Modifier.fillMaxWidth().clickable(onClick = click).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(0.39f), color = colors.ink, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(if (hit.source == 1) "EN" else "FR", Modifier.padding(horizontal = 10.dp), style = MaterialTheme.typography.labelSmall, color = colors.accent)
        Text(hit.lines().joinToString("；").ifEmpty { stringResource(R.string.all_forms) }, Modifier.weight(0.61f), color = colors.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = colors.hairline)
}

@Composable
internal fun Definition(app: AppContainer, nav: NavHostController, term: String, pair: String, src: String, head: String) {
    val verbs by app.verbs.collectAsStateWithLifecycle()
    val db = app.dictionary.value
    val hits by produceState<List<Hit>?>(null, term, pair, verbs, db) {
        value = withContext(Dispatchers.IO) {
            db?.search(term, LangFilter.valueOf(pair), verbs).orEmpty().filter { it.score != 80 && (it is Hit.Verb || it is Hit.Word && it.lemma.isNotEmpty()) }
                .sortedByDescending { it.source.toString() == src && it.head == head }
        }
    }
    val colors = LocalFlexaColors.current
    val type = MaterialTheme.typography
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(speaker) { onDispose { speaker.shutdown() } }
    Column(Modifier.fillMaxSize().background(colors.bg)) {
        ScreenTitle(term, onBack = { nav.popBackStack() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            if (hits == null) LinearProgressIndicator()
            if (hits?.isEmpty() == true) Text(stringResource(R.string.no_results), color = colors.secondary)
            for (hit in hits.orEmpty()) {
                val article = articles[hit.source to hit.head.lowercase()]
                val en = hit.source == 1
                val label = if (en) "英语" else "法语"
                Spacer(Modifier.height(20.dp))
                Text(label, color = colors.accent, style = type.labelLarge)
                Text(hit.head, style = type.headlineLarge, color = colors.ink)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    article?.let { Text(it.phonetic, color = colors.secondary) }
                    for (locale in if (en) listOf(Locale.UK, Locale.US) else listOf(Locale.FRANCE)) {
                        TextButton(onClick = {
                            speaker.speak(hit.head, locale) { android.widget.Toast.makeText(context, R.string.voice_missing, android.widget.Toast.LENGTH_SHORT).show() }
                        }) { Text(when (locale) { Locale.UK -> "英音"; Locale.US -> "美音"; else -> "发音" }, color = colors.accent) }
                    }
                }
                if (!term.equals(hit.head, true)) Text("$term → ${hit.head}", color = colors.accent)
                Text(if (article == null) "参考译义" else "常用释义", style = type.titleMedium, color = colors.ink, modifier = Modifier.padding(vertical = 12.dp))
                hit.lines().ifEmpty { listOf(stringResource(R.string.missing_meaning)) }.forEachIndexed { index, line ->
                    Text("${index + 1}    $line", color = colors.ink, style = type.bodyLarge, modifier = Modifier.padding(bottom = 10.dp))
                }
                if (hit is Hit.Verb) {
                    for (analysis in hit.analyses.distinctBy { it.mood to it.tense }) {
                        if (analysis.mood in listOf("ind", "cond", "subj", "imp", "part")) Text(tenseName(analysis.mood,analysis.tense), color = colors.secondary)
                    }
                    TextButton(onClick = { openVerb(nav, hit.head, hit.conj.bare) }) { Text("查看变位表 →", color = colors.accent) }
                }
                if (hit is Hit.Word && hit.note.isNotBlank()) Text(hit.note, color = colors.secondary)
                if (en && hit.head.equals("rogue", true)) Text("复数    rogues", color = colors.secondary)
                if (article != null) {
                    Text("搭配与例句", style = type.titleMedium, color = colors.ink, modifier = Modifier.padding(vertical = 16.dp))
                    for (example in article.examples) Text(example, color = colors.ink, modifier = Modifier.padding(bottom = 12.dp))
                }
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = colors.hairline)
            }
        }
    }
}
