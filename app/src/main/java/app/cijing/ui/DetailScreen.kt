package app.cijing.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import app.cijing.AppContainer
import app.cijing.R
import app.cijing.data.Entry
import app.cijing.dict.verbsInGloss
import app.cijing.speech.Speaker
import app.cijing.speech.localeFor
import app.cijing.ui.theme.FlexaSpace
import app.cijing.ui.theme.LocalFlexaColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DetailRoute(app: AppContainer, id: Long, nav: NavHostController) {
    val dict = app.dictionary.value
    var entry by remember(id) { mutableStateOf<Entry?>(null) }
    var examples by remember(id) { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var saved by remember(id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(id, dict) {
        if (dict == null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) { dict.entry(id) }
        entry = loaded
        examples = if (loaded == null) emptyList() else withContext(Dispatchers.IO) { dict.examples(id) }
        saved = loaded?.let { withContext(Dispatchers.IO) { app.users.isSaved(it) } } ?: false
    }
    val current = entry
    if (current == null) {
        Column {
            ScreenTitle(stringResource(R.string.entry), onBack = { nav.popBackStack() })
            EmptyText(stringResource(R.string.missing_entry))
        }
        return
    }
    val verbs = app.verbs.value?.let { verbsInGloss(current.gloss, it) }.orEmpty()
    DetailBody(
        entry = current,
        examples = examples,
        saved = saved,
        verbs = verbs,
        onBack = { nav.popBackStack() },
        onToggle = {
            scope.launch {
                saved = withContext(Dispatchers.IO) { app.users.toggle(current) }
            }
        },
        onVerb = { verb -> openVerb(nav, verb) },
    )
}

@Composable
internal fun DetailBody(
    entry: Entry,
    examples: List<Pair<String, String>>,
    saved: Boolean,
    verbs: List<String>,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onVerb: (String) -> Unit,
) {
    val colors = LocalFlexaColors.current
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    var note by remember { mutableStateOf<String?>(null) }
    val missing = stringResource(R.string.voice_missing)
    val copied = stringResource(R.string.copied)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle(stringResource(R.string.entry), onBack = onBack)
        Column(Modifier.padding(horizontal = FlexaSpace.s16)) {
            LangChipRow(entry.src)
            Text(
                entry.simp,
                style = MaterialTheme.typography.displaySmall,
                color = colors.ink,
                modifier = Modifier.padding(top = FlexaSpace.s8),
            )
            if (!entry.trad.isNullOrBlank() && entry.trad != entry.simp) {
                Text(
                    entry.trad,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.secondary,
                    modifier = Modifier.padding(top = FlexaSpace.s4),
                )
            }
            if (!entry.pinyin.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = FlexaSpace.s8)) {
                    TonePinyin(entry.pinyin, MaterialTheme.typography.titleMedium, Modifier.weight(1f))
                    IconButton(onClick = { speaker.speak(entry.simp, localeFor(entry.src)) { note = missing } }) {
                        Icon(painterResource(R.drawable.ic_speaker), contentDescription = stringResource(R.string.speak), tint = colors.ink)
                    }
                }
            } else {
                IconButton(onClick = { speaker.speak(entry.simp, localeFor(entry.src)) { note = missing } }) {
                    Icon(painterResource(R.drawable.ic_speaker), contentDescription = stringResource(R.string.speak), tint = colors.ink)
                }
            }
            Row(Modifier.padding(vertical = FlexaSpace.s8)) {
                Text(
                    if (saved) stringResource(R.string.saved) else stringResource(R.string.save),
                    color = if (saved) colors.accent else colors.ink,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(end = FlexaSpace.s16).clickable(onClick = onToggle),
                )
                Text(
                    stringResource(R.string.copy),
                    color = colors.ink,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable {
                        copyText(
                            context,
                            listOfNotNull(entry.simp, entry.trad?.takeIf { it != entry.simp }, entry.pinyin, entry.gloss).joinToString("\n"),
                        )
                        note = copied
                    },
                )
            }
            if (note != null) {
                Text(note.orEmpty(), color = colors.secondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        Hairline()
        SelectionContainer {
            Column(Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s16)) {
                entry.gloss.lineSequence().filter { it.isNotBlank() }.forEachIndexed { index, sense ->
                    Row(Modifier.padding(bottom = FlexaSpace.s12)) {
                        Text(
                            "${index + 1}",
                            color = colors.tertiary,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(end = FlexaSpace.s12),
                        )
                        Text(sense, color = colors.ink, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        if (examples.isNotEmpty()) {
            Text(
                stringResource(R.string.examples),
                color = colors.secondary,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s8),
            )
            examples.forEach { (source, target) ->
                Column(Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s8)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(source, color = colors.ink, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        IconButton(onClick = { speaker.speak(source, localeFor(entry.src)) { note = missing } }) {
                            Icon(painterResource(R.drawable.ic_speaker), contentDescription = stringResource(R.string.speak), tint = colors.secondary)
                        }
                    }
                    Text(target, color = colors.secondary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (verbs.isNotEmpty()) {
            Text(
                stringResource(R.string.conjugation),
                color = colors.secondary,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s8),
            )
            verbs.forEach { verb ->
                Text(
                    verb,
                    color = colors.accent,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onVerb(verb) }
                        .padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s12),
                )
            }
        }
    }
}

private fun copyText(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("flexa", text))
}
