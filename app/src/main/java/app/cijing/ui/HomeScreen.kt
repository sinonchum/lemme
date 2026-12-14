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
import app.cijing.data.*
import androidx.compose.runtime.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import app.cijing.data.LangFilter
import app.cijing.ui.theme.FlexaSpace
import app.cijing.ui.theme.LocalFlexaColors

@Composable
fun HomeRoute(app: AppContainer, nav: NavHostController) {
    val vm = homeViewModel(app)
    val context = LocalContext.current
    var submitted by remember(vm.query, vm.filter) { mutableStateOf(false) }
    fun open(hit: Hit) {
        vm.submit()
        if (hit is Hit.Word && hit.lemma.isBlank()) openEntry(nav, hit.entry.id)
        else {
            val key = if (hit.score == 80) hit.head else vm.query.trim()
            nav.navigate("definition/${android.net.Uri.encode(key)}/${vm.filter.name}/${hit.source}/${android.net.Uri.encode(hit.head)}")
        }
    }
    val ready = vm.completed == (vm.query to vm.filter)
    LaunchedEffect(submitted, ready, vm.results) {
        if (submitted && ready) {
            submitted = false
            val first = vm.results.firstOrNull()
            if (context.online() && (first == null || first.score == 80)) {
                vm.submit()
                val key = android.net.Uri.encode(vm.query.trim())
                nav.navigate("definition/$key/${vm.filter.name}/0/$key")
            } else first?.let { open(it) }
        }
    }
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
        onFilter = vm::selectPair,
        loading = vm.loading,
        failed = vm.failed,
        results = if (ready) vm.results else emptyList(),
        history = vm.history,
        clipboard = vm.clipboardText,
        onSubmit = { if (vm.query.isNotBlank()) submitted = true },
        onClipboard = vm::acceptClipboard,
        onDismissClipboard = { vm.clipboardText = null },
        onHistory = { vm.query = it; vm.submit() },
        onWord = ::open,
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
    loading: Boolean = false,
    failed: Boolean = false,
) {
    val colors = LocalFlexaColors.current
    val focus = remember { FocusRequester() }
    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = FlexaSpace.s24, end = FlexaSpace.s8, top = FlexaSpace.s16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, color = colors.ink, modifier = Modifier.weight(1f))
            IconButton44(R.drawable.ic_camera, stringResource(R.string.ocr), onOcr)
            IconButton44(R.drawable.ic_settings, stringResource(R.string.settings), onSettings)
        }
        SearchField(query, onQuery, onSubmit, focus)
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(FlexaSpace.radius)).background(colors.sunken).selectableGroup()) {
            listOf(LangFilter.ALL to R.string.pair_both, LangFilter.FR to R.string.pair_fr,
                LangFilter.EN to R.string.pair_en).forEach { (value, label) ->
                val selected = filter == value
                Box(Modifier.weight(1f).height(48.dp)
                    .background(if (selected) colors.ink else colors.sunken)
                    .selectable(selected, role = Role.RadioButton) { onFilter(value) },
                    contentAlignment = Alignment.Center) {
                    Text(stringResource(label), color = if (selected) colors.bg else colors.secondary,
                        style = MaterialTheme.typography.labelLarge)
                }
            }
        }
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
            val rows = if (history.isEmpty()) listOf("吃", "pain", "went", "allons") else history
            Text(stringResource(R.string.conjugation), color = colors.accent, modifier = Modifier.clickable(onClick = onConjugate).padding(horizontal = 24.dp, vertical = 12.dp))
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
                stringResource(if (loading) R.string.lookup_wait else if (failed) R.string.lookup_failed else R.string.no_results),
                color = if (failed) colors.danger else colors.secondary,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = FlexaSpace.s24, vertical = FlexaSpace.s16),
            )
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(results) { hit ->
                    if (hit is Hit.Word && hit.lemma.isEmpty()) AnswerLine(hit, query.trim(), onWord)
                    else Suggestion(hit, query.trim()) { onWord(hit) }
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
                    Text("查询", style = MaterialTheme.typography.titleMedium, color = colors.accent,
                        modifier = Modifier.clickable(onClick = onSubmit).padding(horizontal = 12.dp, vertical = 13.dp))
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
