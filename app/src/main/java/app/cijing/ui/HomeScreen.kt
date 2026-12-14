package app.cijing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import app.cijing.AppContainer
import app.cijing.R
import app.cijing.data.Hit
import app.cijing.data.LangFilter
import app.cijing.ui.theme.FlexaSpace
import app.cijing.ui.theme.LocalFlexaColors
@Composable
fun HomeRoute(app: AppContainer, nav: NavHostController) {
    val vm = homeViewModel(app)
    val context = LocalContext.current
    val pending by app.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pending) {
        val text = pending ?: return@LaunchedEffect
        vm.query = text
        vm.submit()
        app.pending.value = null
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, app.settings.clipboard.value) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.suggestClipboard(context)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    HomeScreen(
        query = vm.query,
        onQuery = { vm.query = it },
        filter = vm.filter,
        onFilter = { vm.filter = it },
        results = vm.results,
        history = vm.history,
        clipboard = vm.clipboardText,
        onSubmit = vm::submit,
        onClipboard = vm::acceptClipboard,
        onDismissClipboard = { vm.clipboardText = null },
        onHistory = { vm.query = it; vm.submit() },
        onWord = { hit ->
            vm.submit()
            when (hit) {
                is Hit.Word -> openEntry(nav, hit.entry.id)
                is Hit.Verb -> openVerb(nav, hit.conj.infinitive, hit.conj.bare)
            }
        },
        onOcr = { nav.navigate("ocr") },
        onSettings = { nav.navigate("settings") },
    )
}

@Composable
internal fun HomeScreen(
    query: String,
    onQuery: (String) -> Unit,
    filter: LangFilter,
    onFilter: (LangFilter) -> Unit,
    results: List<Hit>,
    history: List<String>,
    clipboard: String?,
    onSubmit: () -> Unit,
    onClipboard: () -> Unit,
    onDismissClipboard: () -> Unit,
    onHistory: (String) -> Unit,
    onWord: (Hit) -> Unit,
    onOcr: () -> Unit,
    onSettings: () -> Unit,
) {
    val colors = LocalFlexaColors.current
    val focus = androidx.compose.runtime.remember { FocusRequester() }
    Column(Modifier.fillMaxSize().background(colors.bg)) {
        Row(
            Modifier.fillMaxWidth().padding(start = FlexaSpace.s16, end = FlexaSpace.s4, top = FlexaSpace.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                Text(
                    stringResource(R.string.tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondary,
                )
            }
            IconButton(onClick = onOcr) {
                Icon(painterResource(R.drawable.ic_camera), contentDescription = stringResource(R.string.ocr), tint = colors.ink)
            }
            IconButton(onClick = onSettings) {
                Icon(painterResource(R.drawable.ic_settings), contentDescription = stringResource(R.string.settings), tint = colors.ink)
            }
        }
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.accent),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s12)
                .focusRequester(focus)
                .height(52.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, colors.hairline, RoundedCornerShape(10.dp))
                .background(colors.sunken),
            decorationBox = { inner ->
                Row(Modifier.fillMaxSize().padding(horizontal = FlexaSpace.s16), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = colors.tertiary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(FlexaSpace.s8))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(stringResource(R.string.search_hint), color = colors.tertiary, style = MaterialTheme.typography.bodyLarge)
                        }
                        inner()
                    }
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQuery("") }) {
                            Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.clear), tint = colors.secondary)
                        }
                    }
                }
            },
        )
        FilterRow(filter, onFilter)
        if (!clipboard.isNullOrBlank()) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onClipboard).padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.clipboard), color = colors.secondary, style = MaterialTheme.typography.labelMedium)
                Text(
                    clipboard,
                    color = colors.ink,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = FlexaSpace.s12),
                )
                Text(stringResource(R.string.dismiss), color = colors.secondary, modifier = Modifier.clickable(onClick = onDismissClipboard))
            }
            Hairline()
        }
        if (query.isBlank()) {
            if (history.isEmpty()) {
                Text(
                    stringResource(R.string.search_empty),
                    color = colors.secondary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = FlexaSpace.s16),
                )
                Row(Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s16)) {
                    listOf("中国", "hello", "aller").forEach { sample ->
                        Text(
                            sample,
                            color = colors.ink,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier
                                .padding(end = FlexaSpace.s8)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, colors.hairline, RoundedCornerShape(8.dp))
                                .clickable { onHistory(sample) }
                                .padding(horizontal = FlexaSpace.s12, vertical = FlexaSpace.s8),
                        )
                    }
                }
            } else {
                Text(
                    stringResource(R.string.recent),
                    color = colors.secondary,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s8),
                )
                LazyColumn {
                    items(history, key = { it }) { item ->
                        Text(
                            item,
                            color = colors.ink,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.fillMaxWidth().clickable { onHistory(item) }.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s12),
                        )
                        Hairline()
                    }
                }
            }
        } else if (results.isEmpty()) {
            EmptyText(stringResource(R.string.no_results))
        } else {
            LazyColumn {
                items(results, key = { hit ->
                    when (hit) {
                        is Hit.Word -> "w${hit.entry.id}"
                        is Hit.Verb -> "v${hit.conj.infinitive}"
                    }
                }) { hit ->
                    when (hit) {
                        is Hit.Word -> WordRow(hit, Modifier.clickable { onWord(hit) })
                        is Hit.Verb -> VerbRow(hit, Modifier.clickable { onWord(hit) })
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(filter: LangFilter, onFilter: (LangFilter) -> Unit) {
    val colors = LocalFlexaColors.current
    Row(Modifier.fillMaxWidth().padding(horizontal = FlexaSpace.s8)) {
        listOf(
            LangFilter.ALL to R.string.filter_all,
            LangFilter.ZH to R.string.filter_zh,
            LangFilter.EN to R.string.filter_en,
            LangFilter.FR to R.string.filter_fr,
        ).forEach { (value, label) ->
            val selected = filter == value
            Column(
                Modifier.clickable { onFilter(value) }.padding(horizontal = FlexaSpace.s8, vertical = FlexaSpace.s8),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(label),
                    color = if (selected) colors.accent else colors.secondary,
                    style = MaterialTheme.typography.labelLarge,
                )
                Box(
                    Modifier.padding(top = FlexaSpace.s4).height(2.dp).width(24.dp).background(if (selected) colors.accent else colors.bg),
                )
            }
        }
    }
}

@Composable
private fun WordRow(hit: Hit.Word, modifier: Modifier) {
    val colors = LocalFlexaColors.current
    val entry = hit.entry
    val primary = if (hit.traditionalFirst && entry.trad != null) entry.trad else entry.simp
    val secondary = if (primary == entry.simp) entry.trad else entry.simp
    Column(
        modifier
            .padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s8)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, colors.hairline, RoundedCornerShape(12.dp))
            .padding(FlexaSpace.s16),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(primary, style = MaterialTheme.typography.titleLarge, color = colors.ink, modifier = Modifier.weight(1f))
            LangChipRow(entry.src)
        }
        if (!secondary.isNullOrBlank() && secondary != primary) {
            Text(secondary, style = MaterialTheme.typography.bodyMedium, color = colors.secondary, modifier = Modifier.padding(top = 2.dp))
        }
        if (!entry.pinyin.isNullOrBlank()) {
            TonePinyin(entry.pinyin, MaterialTheme.typography.bodyMedium, Modifier.padding(top = 2.dp))
        }
        val sense = entry.gloss.lineSequence().firstOrNull().orEmpty()
        if (sense.isNotBlank()) {
            Text(
                sense,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = FlexaSpace.s4),
            )
        }
    }
}

@Composable
private fun VerbRow(hit: Hit.Verb, modifier: Modifier) {
    val colors = LocalFlexaColors.current
    Column(
        modifier
            .padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s8)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, colors.hairline, RoundedCornerShape(12.dp))
            .padding(FlexaSpace.s16),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(hit.conj.infinitive, style = MaterialTheme.typography.titleLarge, color = colors.ink, modifier = Modifier.weight(1f))
            LangChip("fr")
        }
        val form = if (hit.conj.bare.equals(hit.conj.infinitive, ignoreCase = true)) {
            stringResource(R.string.verb_infinitive)
        } else {
            stringResource(R.string.verb_form, hit.conj.bare)
        }
        Text(form, style = MaterialTheme.typography.bodyMedium, color = colors.secondary, modifier = Modifier.padding(top = 2.dp))
    }
}

fun directionLabel(src: Int) = when (src) {
    1 -> R.string.dir_zh_en
    2 -> R.string.dir_zh_fr
    3 -> R.string.dir_en_fr
    else -> R.string.dir_fr_en
}
