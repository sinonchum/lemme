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
import kotlinx.coroutines.*

private fun Hit.lines(): List<String> = article?.meanings ?: when (this) {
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
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            if (hits == null) LinearProgressIndicator()
            if (hits?.isEmpty() == true) Text(stringResource(R.string.no_results), color = colors.secondary)
            for (hit in hits.orEmpty()) {
                val article = hit.article
                val en = hit.source == 1
                val label = if (en) "英语" else "法语"
                Spacer(Modifier.height(20.dp))
                Text(label, color = colors.accent, style = type.labelLarge)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(hit.head, Modifier.weight(1f), style = type.headlineLarge, color = colors.ink)
                    SaveWord(app.users, hit)
                }
                Pronunciation(hit.head, en, article?.phonetic.orEmpty(), speaker)
                if (!term.equals(hit.head, true)) Text("$term → ${hit.head}", color = colors.accent)
                Spacer(Modifier.height(12.dp))
                ReadingBlock(if (article == null) "反查参考（非完整释义）" else "常用释义") {
                    hit.lines().ifEmpty { listOf(stringResource(R.string.missing_meaning)) }.forEachIndexed { index, line ->
                        if (index > 0) HorizontalDivider(color = colors.hairline)
                        Row(Modifier.padding(vertical = 12.dp)) {
                            Text("${index + 1}", Modifier.widthIn(min = 28.dp), color = colors.accent, style = type.titleMedium)
                            Text(line, color = colors.ink, style = type.bodyLarge)
                        }
                    }
                    if (hit is Hit.Word && hit.note.isNotBlank()) Text(hit.note, Modifier.padding(bottom = 12.dp), color = colors.secondary)
                    if (hit is Hit.Verb) {
                        HorizontalDivider(color = colors.hairline)
                        for (analysis in hit.analyses.distinctBy { it.mood to it.tense }) {
                            if (analysis.mood in listOf("ind", "cond", "subj", "imp", "part"))
                                Text(tenseName(analysis.mood,analysis.tense), Modifier.padding(top = 8.dp), color = colors.secondary)
                        }
                        Text("查看变位表 →", Modifier.fillMaxWidth().clickable { openVerb(nav, hit.head, hit.conj.bare) }
                            .padding(vertical = 15.dp), color = colors.accent, style = type.titleMedium)
                    }
                }
                if (article != null && article.examples.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    ReadingBlock("搭配与例句") {
                        article.examples.forEachIndexed { index, example ->
                            if (index > 0) HorizontalDivider(color = colors.hairline)
                            Column(Modifier.padding(vertical = 12.dp)) {
                                Text(example.substringBefore("  "), color = colors.ink, style = type.bodyLarge)
                                val translation = example.substringAfter("  ", "").trim()
                                if (translation.isNotEmpty()) Text(translation, Modifier.padding(top = 5.dp), color = colors.secondary, style = type.bodyMedium)
                            }
                        }
                    }
                }
                article?.let { Text(it.credit, Modifier.padding(top = 12.dp), color = colors.secondary, style = type.labelMedium) }
                Spacer(Modifier.height(20.dp))
            }
            Online(term, if (term.any { it in '一'..'龥' }) "ZH" else pair)
        }
    }
}

@Composable
private fun SaveWord(users: UserRepository, hit: Hit) {
    val colors = LocalFlexaColors.current
    // Wordbook categories 3 and 4 are English and French, not Chinese reverse hits.
    val entry = Entry(-1, hit.source + 2, hit.head, null, null, hit.lines().joinToString("\n"), null)
    val key = entry.key()
    val scope = rememberCoroutineScope()
    val state by remember(key) { users.saved(key) }.collectAsStateWithLifecycle<Boolean?>(null)
    val saved = state == true
    var busy by remember(key) { mutableStateOf(false) }
    OutlinedButton(
        enabled = state != null && !busy,
        onClick = {
            busy = true
            scope.launch {
                try { users.toggle(entry) } finally { busy = false }
            }
        },
        modifier = Modifier.heightIn(min = 48.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accent),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Icon(androidx.compose.ui.res.painterResource(if (saved) R.drawable.ic_bookmark_fill else R.drawable.ic_bookmark),
            contentDescription = null, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(if (saved) R.string.word_added else R.string.add_word))
    }
}
