package app.cijing.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
        onConjugate = { nav.navigate("conj-lookup") },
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
    onConjugate: () -> Unit = {},
) {
    val colors = LocalFlexaColors.current
    val focus = remember { FocusRequester() }
    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = FlexaSpace.s24, end = FlexaSpace.s8, top = FlexaSpace.s16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.lookup_title), style = MaterialTheme.typography.headlineMedium, color = colors.ink, modifier = Modifier.weight(1f))
            IconButton44(R.drawable.ic_camera, stringResource(R.string.ocr), onOcr)
            IconButton44(R.drawable.ic_settings, stringResource(R.string.settings), onSettings)
        }
        Row(Modifier.padding(horizontal = FlexaSpace.s24, vertical = FlexaSpace.s8)) {
            listOf(
                LangFilter.ALL to R.string.filter_all,
                LangFilter.ZH to R.string.filter_zh,
                LangFilter.EN to R.string.filter_en,
                LangFilter.FR to R.string.filter_fr,
            ).forEach { (value, label) ->
                val selected = filter == value
                Text(
                    stringResource(label),
                    color = if (selected) colors.accent else colors.secondary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .padding(end = FlexaSpace.s16)
                        .clickable { onFilter(value) }
                        .padding(vertical = FlexaSpace.s8),
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.home_conj),
                color = colors.accent,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clickable(onClick = onConjugate).padding(vertical = FlexaSpace.s8),
            )
        }
        SearchField(query, onQuery, onSubmit, focus)
        if (!clipboard.isNullOrBlank()) {
            Row(
                Modifier
                    .padding(horizontal = FlexaSpace.s24, vertical = FlexaSpace.s8)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(FlexaSpace.radius))
                    .background(colors.sunken)
                    .clickable(onClick = onClipboard)
                    .padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.clipboard), color = colors.secondary, style = MaterialTheme.typography.labelMedium)
                Text(clipboard, color = colors.ink, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = FlexaSpace.s12))
                Text(stringResource(R.string.dismiss), color = colors.accent, modifier = Modifier.clickable(onClick = onDismissClipboard))
            }
        }
        if (query.isBlank()) {
            Text(
                stringResource(if (history.isEmpty()) R.string.try_these else R.string.recent),
                color = colors.secondary,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = FlexaSpace.s24, vertical = FlexaSpace.s12),
            )
            val rows = if (history.isEmpty()) listOf("中国", "hello", "aller") else history
            LazyColumn(Modifier.weight(1f)) {
                items(rows, key = { it }) { item ->
                    ListLine(
                        icon = R.drawable.ic_history,
                        title = item,
                        subtitle = null,
                        onClick = { onHistory(item) },
                    )
                }
            }
        } else if (results.isEmpty()) {
            Text(
                stringResource(R.string.no_results),
                color = colors.danger,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = FlexaSpace.s24, vertical = FlexaSpace.s16),
            )
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(results, key = { hit ->
                    when (hit) {
                        is Hit.Word -> "w${hit.entry.id}"
                        is Hit.Verb -> "v${hit.conj.infinitive}:${hit.conj.bare}"
                    }
                }) { hit ->
                    when (hit) {
                        is Hit.Word -> {
                            val entry = hit.entry
                            val primary = if (hit.traditionalFirst && entry.trad != null) entry.trad else entry.simp
                            ListLine(
                                icon = R.drawable.ic_search,
                                title = primary,
                                subtitle = entry.gloss.lineSequence().firstOrNull().orEmpty().ifBlank { entry.pinyin },
                                onClick = { onWord(hit) },
                            )
                        }
                        is Hit.Verb -> ListLine(
                            icon = R.drawable.ic_search,
                            title = hit.conj.infinitive,
                            subtitle = if (hit.conj.bare.equals(hit.conj.infinitive, ignoreCase = true)) {
                                stringResource(R.string.verb_infinitive)
                            } else {
                                stringResource(R.string.verb_form, hit.conj.bare)
                            },
                            onClick = { onWord(hit) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit, onSubmit: () -> Unit, focus: FocusRequester) {
    val colors = LocalFlexaColors.current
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
            .padding(horizontal = FlexaSpace.s24)
            .height(52.dp)
            .focusRequester(focus)
            .clip(RoundedCornerShape(FlexaSpace.radius))
            .background(colors.sunken),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxSize().padding(start = FlexaSpace.s16, end = FlexaSpace.s4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = colors.secondary, modifier = Modifier.size(21.dp))
                Spacer(Modifier.width(FlexaSpace.s12))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.search_hint), color = colors.secondary, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    inner()
                }
                if (query.isNotEmpty()) {
                    IconButton44(R.drawable.ic_close, stringResource(R.string.clear)) { onQuery("") }
                }
            }
        },
    )
}

@Composable
internal fun ListLine(icon: Int, title: String, subtitle: String?, onClick: () -> Unit) {
    val colors = LocalFlexaColors.current
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = FlexaSpace.s24)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(icon), contentDescription = null, tint = colors.secondary, modifier = Modifier.size(18.dp))
            Column(Modifier.weight(1f).padding(horizontal = FlexaSpace.s12)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(painterResource(R.drawable.ic_next), contentDescription = null, tint = colors.secondary, modifier = Modifier.size(18.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
    }
}

@Composable
private fun IconButton44(icon: Int, label: String, onClick: () -> Unit) {
    val colors = LocalFlexaColors.current
    Box(Modifier.size(FlexaSpace.touch).clip(RoundedCornerShape(FlexaSpace.radius)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = label, tint = colors.ink, modifier = Modifier.size(21.dp))
    }
}

fun directionLabel(src: Int) = when (src) {
    1 -> R.string.dir_zh_en
    2 -> R.string.dir_zh_fr
    3 -> R.string.dir_en_fr
    else -> R.string.dir_fr_en
}
