package app.cijing.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import app.cijing.AppContainer
import app.cijing.R
import app.cijing.data.Entry
import app.cijing.dict.verbsInGloss
import app.cijing.speech.Speaker
import app.cijing.speech.localeFor
import app.cijing.ui.theme.ExampleStyle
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
        Column(Modifier.background(LocalFlexaColors.current.bg)) {
            ScreenTitle(stringResource(R.string.entry), onBack = { nav.popBackStack() })
            EmptyText(stringResource(R.string.missing_entry))
        }
        return
    }
    val verbIndex by app.verbs.collectAsStateWithLifecycle()
    val verbs = verbIndex?.let { verbsInGloss(current.gloss, it) }.orEmpty()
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
        onTheme = {
            val next = if (app.settings.theme.value == "dark") "light" else "dark"
            app.settings.setTheme(next)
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
    onTheme: () -> Unit = {},
) {
    val colors = LocalFlexaColors.current
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    var note by remember { mutableStateOf<String?>(null) }
    val missing = stringResource(R.string.voice_missing)
    val copied = stringResource(R.string.copied)
    val senses = entry.gloss.lineSequence().filter { it.isNotBlank() }.toList()
    Column(Modifier.fillMaxSize().background(colors.bg).verticalScroll(rememberScrollState())) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = FlexaSpace.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpecIcon(R.drawable.ic_back, stringResource(R.string.back), colors.ink, onBack)
            Box(Modifier.weight(1f))
            SpecIcon(R.drawable.ic_moon, stringResource(R.string.appearance), colors.ink, onTheme)
            SpecIcon(
                if (saved) R.drawable.ic_bookmark_fill else R.drawable.ic_bookmark,
                stringResource(if (saved) R.string.saved else R.string.save),
                if (saved) colors.accent else colors.ink,
                onToggle,
            )
            SpecIcon(R.drawable.ic_copy, stringResource(R.string.copy), colors.ink) {
                copyText(
                    context,
                    listOfNotNull(entry.simp, entry.trad?.takeIf { it != entry.simp }, entry.pinyin, entry.gloss).joinToString("\n"),
                )
                note = copied
            }
        }
        Column(Modifier.padding(horizontal = FlexaSpace.s24)) {
            Text(stringResource(directionLabel(entry.src)), color = colors.secondary, style = MaterialTheme.typography.labelMedium)
            Text(entry.simp, style = MaterialTheme.typography.displaySmall, color = colors.ink, modifier = Modifier.padding(top = FlexaSpace.s8))
            if (!entry.trad.isNullOrBlank() && entry.trad != entry.simp) {
                Text(entry.trad, style = MaterialTheme.typography.bodyLarge, color = colors.secondary, modifier = Modifier.padding(top = FlexaSpace.s4))
            }
            if (!entry.pinyin.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = FlexaSpace.s8)) {
                    Text(entry.pinyin, color = colors.accent, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    SpecIcon(R.drawable.ic_speaker, stringResource(R.string.speak), colors.accent) {
                        speaker.speak(entry.simp, localeFor(entry.src)) { note = missing }
                    }
                }
            }
            if (note != null) {
                Text(note.orEmpty(), color = colors.secondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        SelectionContainer {
            Column(Modifier.padding(horizontal = FlexaSpace.s24, vertical = FlexaSpace.s8)) {
                senses.forEachIndexed { index, sense ->
                    Column(Modifier.fillMaxWidth().padding(top = FlexaSpace.s16).padding(top = if (index == 0) 0.dp else 0.dp)) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
                        Text(
                            sense,
                            color = colors.ink,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = FlexaSpace.s16),
                        )
                    }
                }
            }
        }
        if (examples.isNotEmpty()) {
            Text(
                stringResource(R.string.examples),
                color = colors.secondary,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = FlexaSpace.s24, vertical = FlexaSpace.s8),
            )
            examples.forEach { (source, target) ->
                Column(Modifier.padding(horizontal = FlexaSpace.s24, vertical = FlexaSpace.s8)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(source, color = colors.ink, style = ExampleStyle, modifier = Modifier.weight(1f))
                        SpecIcon(R.drawable.ic_speaker, stringResource(R.string.speak), colors.secondary) {
                            speaker.speak(source, localeFor(entry.src)) { note = missing }
                        }
                    }
                    Text(target, color = colors.secondary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = FlexaSpace.s4))
                }
            }
        }
        if (verbs.isNotEmpty()) {
            Text(
                stringResource(R.string.conjugation),
                color = colors.secondary,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = FlexaSpace.s24, vertical = FlexaSpace.s8),
            )
            verbs.forEach { verb ->
                Text(
                    verb,
                    color = colors.accent,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.fillMaxWidth().clickable { onVerb(verb) }.padding(horizontal = FlexaSpace.s24, vertical = FlexaSpace.s12),
                )
            }
        }
        if (entry.src in 1..2) Column(Modifier.padding(horizontal = FlexaSpace.s16)) { Online(entry.simp, "ZH") }
        Box(Modifier.padding(bottom = FlexaSpace.s32))
    }
}

@Composable
private fun SpecIcon(icon: Int, label: String, tint: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Box(
        Modifier.size(FlexaSpace.touch).clip(RoundedCornerShape(FlexaSpace.radius)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
    }
}

private fun copyText(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("flexa", text))
}
