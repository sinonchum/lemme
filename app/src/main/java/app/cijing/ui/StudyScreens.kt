package app.cijing.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import app.cijing.AppContainer
import app.cijing.R
import app.cijing.data.CardEntity
import app.cijing.data.LangFilter
import app.cijing.dict.Conjugator
import app.cijing.dict.Grade
import app.cijing.ui.theme.DarkColors
import app.cijing.ui.theme.ExampleStyle
import app.cijing.ui.theme.FlexaMotion
import app.cijing.ui.theme.FlexaPalette
import app.cijing.ui.theme.FlexaSerif
import app.cijing.ui.theme.FlexaSpace
import app.cijing.ui.theme.LocalFlexaColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource

@Composable
fun WordbookRoute(app: AppContainer, nav: NavHostController) {
    val cards by app.users.cards().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    WordbookBody(
        cards = cards,
        onOpen = { card ->
            if (card.key.startsWith("lemma:")) {
                val word = android.net.Uri.encode(card.head)
                val pair = if (card.src == 3) LangFilter.EN else LangFilter.FR
                nav.navigate("definition/$word/${pair.name}/${card.src - 2}/$word")
            } else openEntry(nav, card.entryId)
        },
        onRemove = { key -> scope.launch(Dispatchers.IO) { app.users.remove(key) } },
        onSearch = { nav.openTab(Tabs.HOME) },
        onReview = { nav.openTab(Tabs.REVIEW) },
    )
}

@Composable
internal fun WordbookBody(
    cards: List<CardEntity>,
    onOpen: (CardEntity) -> Unit,
    onRemove: (String) -> Unit,
    onSearch: () -> Unit,
    onReview: () -> Unit = onSearch,
) {
    CompositionLocalProvider(LocalFlexaColors provides DarkColors) {
        val colors = LocalFlexaColors.current
        var filter by remember { mutableStateOf(LangFilter.ALL) }
        val shown = cards.filter { matchesLang(it.src, filter) }
        Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = FlexaSpace.s24, vertical = FlexaSpace.s16),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.collection), style = MaterialTheme.typography.headlineMedium, color = colors.ink, modifier = Modifier.weight(1f))
                Text(androidx.compose.ui.res.pluralStringResource(R.plurals.book_count, cards.size, cards.size), color = colors.secondary, style = MaterialTheme.typography.bodyMedium)
            }
            Text(stringResource(R.string.collection_mine), color = colors.secondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = FlexaSpace.s24))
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
                        modifier = Modifier.padding(end = FlexaSpace.s16).clickable { filter = value }.padding(vertical = FlexaSpace.s8),
                    )
                }
            }
            if (shown.isEmpty()) {
                Text(
                    stringResource(if (cards.isEmpty()) R.string.book_empty else R.string.book_filter_empty),
                    color = colors.secondary,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(FlexaSpace.s24).weight(1f),
                )
            } else {
                LazyColumn(Modifier.weight(1f)) {
                    items(shown, key = { it.key }) { card ->
                        val dismiss = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    onRemove(card.key)
                                    true
                                } else {
                                    false
                                }
                            },
                        )
                        SwipeToDismissBox(
                            state = dismiss,
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                Box(Modifier.fillMaxSize().background(colors.accent).padding(end = FlexaSpace.s24), contentAlignment = Alignment.CenterEnd) {
                                    Text(stringResource(R.string.remove), color = colors.onAccent, style = MaterialTheme.typography.labelLarge)
                                }
                            },
                        ) {
                            Column(Modifier.fillMaxWidth().background(colors.bg).clickable { onOpen(card) }.padding(horizontal = FlexaSpace.s24)) {
                                Row(Modifier.fillMaxWidth().padding(vertical = FlexaSpace.s16), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(painterResource(R.drawable.ic_bookmark), contentDescription = null, tint = colors.secondary, modifier = Modifier.size(18.dp))
                                    Column(Modifier.weight(1f).padding(horizontal = FlexaSpace.s12)) {
                                        Text(card.head, style = MaterialTheme.typography.titleLarge, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(card.gloss.lineSequence().firstOrNull().orEmpty(), color = colors.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(painterResource(R.drawable.ic_next), contentDescription = null, tint = colors.secondary, modifier = Modifier.size(18.dp))
                                }
                                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
                            }
                        }
                    }
                }
            }
            val enabled = cards.isNotEmpty()
            Row(
                Modifier
                    .padding(FlexaSpace.s24)
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(FlexaSpace.radius))
                    .background(colors.ink.copy(alpha = if (enabled) 1f else 0.42f))
                    .clickable(enabled = enabled, onClick = onReview),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.review_go), color = colors.bg, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(8.dp))
                Icon(painterResource(R.drawable.ic_cards), contentDescription = null, tint = colors.bg, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun matchesLang(src: Int, filter: LangFilter) = when (filter) {
    LangFilter.ALL -> true
    LangFilter.ZH -> src == 1 || src == 2
    LangFilter.EN -> src == 3
    LangFilter.FR -> src == 4
}

@Composable
fun ReviewRoute(app: AppContainer, onSearch: () -> Unit) {
    val cards by app.users.cards().collectAsStateWithLifecycle(emptyList())
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val now = System.currentTimeMillis()
    val due = cards.filter { it.dueAt <= now }
    val next = cards.filter { it.dueAt > now }.minByOrNull { it.dueAt }?.dueAt
    val card = due.getOrNull(index)
    ReviewBody(
        card = card,
        dueCount = due.size,
        index = index,
        revealed = revealed,
        savedCount = cards.size,
        streak = app.settings.streak.value,
        nextDue = next,
        now = now,
        onReveal = { revealed = true },
        onSearch = onSearch,
        onGrade = { grade ->
            val current = card ?: return@ReviewBody
            scope.launch {
                withContext(Dispatchers.IO) { app.users.grade(current, grade) }
                app.settings.noteReview()
                index += 1
                revealed = false
            }
        },
    )
}

@Composable
internal fun ReviewBody(
    card: CardEntity?,
    dueCount: Int,
    index: Int,
    revealed: Boolean,
    savedCount: Int,
    streak: Int,
    nextDue: Long?,
    now: Long,
    onReveal: () -> Unit,
    onSearch: () -> Unit,
    onGrade: (Grade) -> Unit,
) {
    val colors = LocalFlexaColors.current
    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().padding(bottom = FlexaSpace.s16)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.tab_review), style = MaterialTheme.typography.headlineMedium, color = colors.ink, modifier = Modifier.weight(1f))
            if (card != null && dueCount > 0) {
                ProgressRing((index + 1f) / dueCount.toFloat())
                Text(stringResource(R.string.review_progress, index + 1, dueCount), color = colors.secondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = FlexaSpace.s8))
            }
        }
            if (card == null) {
            Column(Modifier.fillMaxWidth().padding(FlexaSpace.s24)) {
                Text(stringResource(R.string.review_empty), color = colors.ink, style = MaterialTheme.typography.headlineMedium)
                Text(
                    stringResource(R.string.review_streak) + "  " + streak + "    " + stringResource(R.string.review_saved) + "  " + savedCount + "    " + stringResource(R.string.review_next) + "  " + (nextDue?.let { formatDue(it, now) } ?: stringResource(R.string.review_next_none)),
                    color = colors.secondary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = FlexaSpace.s12),
                )
                Row(
                    Modifier.padding(top = FlexaSpace.s24).fillMaxWidth().height(48.dp).clip(RoundedCornerShape(FlexaSpace.radius)).background(colors.hero).clickable(onClick = onSearch),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.review_cta), color = colors.onHero, style = MaterialTheme.typography.labelLarge)
                }
            }
            return@Column
        }
        val turn by animateFloatAsState(if (revealed) 180f else 0f, tween(FlexaMotion.flip, easing = FlexaMotion.easing), label = "flip")
        val density = LocalDensity.current
        Box(
            Modifier
                .padding(horizontal = FlexaSpace.s16)
                .fillMaxWidth()
                .height(280.dp)
                .graphicsLayer {
                    rotationY = turn
                    cameraDistance = 12f * density.density
                }
                .clip(RoundedCornerShape(FlexaSpace.radius))
                .background(colors.sunken)
                .clickable(enabled = !revealed, onClick = onReveal),
            contentAlignment = Alignment.Center,
        ) {
            if (turn <= 90f) {
                Column(Modifier.padding(FlexaSpace.s24), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(card.head, style = MaterialTheme.typography.displaySmall, color = colors.ink, textAlign = TextAlign.Center)
                    if (!card.pinyin.isNullOrBlank()) {
                        TonePinyin(card.pinyin, MaterialTheme.typography.titleLarge, Modifier.padding(top = FlexaSpace.s12))
                    }
                    Text(stringResource(R.string.tap_flip), color = colors.tertiary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = FlexaSpace.s24))
                }
            } else {
                Column(
                    Modifier.graphicsLayer { rotationY = 180f }.padding(FlexaSpace.s24),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(card.head, style = MaterialTheme.typography.titleLarge, color = colors.secondary)
                    Text(
                        card.gloss,
                        color = colors.ink,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = FlexaSpace.s12),
                    )
                }
            }
        }
        if (revealed) {
            Row(Modifier.fillMaxWidth().padding(horizontal = FlexaSpace.s8, vertical = FlexaSpace.s16)) {
                GradeButton(stringResource(R.string.grade_again)) { onGrade(Grade.AGAIN) }
                GradeButton(stringResource(R.string.grade_hard)) { onGrade(Grade.HARD) }
                GradeButton(stringResource(R.string.grade_good)) { onGrade(Grade.GOOD) }
                GradeButton(stringResource(R.string.grade_easy)) { onGrade(Grade.EASY) }
            }
        }
    }
}

@Composable
private fun ProgressRing(fraction: Float) {
    val colors = LocalFlexaColors.current
    Canvas(Modifier.size(36.dp)) {
        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        drawArc(colors.sunken, 0f, 360f, false, style = stroke)
        drawArc(colors.accent, -90f, 360f * fraction.coerceIn(0f, 1f), false, style = stroke)
    }
}

@Composable
private fun StreakDots(streak: Int) {
    val colors = LocalFlexaColors.current
    Row(Modifier.padding(top = FlexaSpace.s16), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(7) { i ->
            Box(
                Modifier
                    .size(if (i < streak) 10.dp else 8.dp)
                    .clip(CircleShape)
                    .background(if (i < streak) colors.accent else colors.sunken),
            )
        }
    }
}

@Composable
private fun StatBit(label: String, value: String) {
    val colors = LocalFlexaColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = colors.ink, style = MaterialTheme.typography.headlineMedium)
        Text(label, color = colors.secondary, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.GradeButton(label: String, onClick: () -> Unit) {
    val colors = LocalFlexaColors.current
    Text(
        label,
        color = colors.ink,
        style = MaterialTheme.typography.labelLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.weight(1f).padding(4.dp).clip(RoundedCornerShape(12.dp)).background(colors.card).clickable(onClick = onClick).padding(vertical = FlexaSpace.s12),
    )
}

private fun formatDue(at: Long, now: Long): String {
    val days = ((at - now) / 86_400_000L).toInt().coerceAtLeast(0)
    return if (days <= 0) "0" else days.toString()
}

@Composable
fun ConjugationRoute(verb: String, form: String, onBack: () -> Unit) {
    val colors = LocalFlexaColors.current
    val table = remember(verb) { Conjugator.conjugate(verb) }
    val matched = table?.blocks?.firstOrNull { block -> form.isNotBlank() && block.rows.any { it.bare.equals(form, true) } }
    var mood by remember(verb, form) { mutableStateOf(matched?.mood ?: "ind") }
    Column(Modifier.fillMaxSize().background(colors.bg)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = FlexaSpace.s8), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(FlexaSpace.touch).clip(RoundedCornerShape(FlexaSpace.radius)).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back), tint = colors.ink, modifier = Modifier.size(21.dp))
            }
            Text(verb, style = MaterialTheme.typography.displaySmall, color = colors.ink)
        }
        if (table == null) {
            EmptyText(stringResource(R.string.conj_missing))
            return
        }
        Text(
            stringResource(if (table.auxiliary == "être") R.string.aux_etre else R.string.aux_avoir),
            color = colors.secondary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = FlexaSpace.s16),
        )
        if (table.eitherAuxiliary) {
            Text(stringResource(R.string.aux_either), color = colors.tertiary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s4))
        }
        val moods = listOf(
            "ind" to R.string.mood_ind,
            "cond" to R.string.mood_cond,
            "subj" to R.string.mood_subj,
            "imp" to R.string.mood_imp,
            "part" to R.string.mood_part,
        )
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s12)) {
            moods.forEach { (id, label) ->
                val selected = mood == id
                Text(
                    stringResource(label),
                    color = if (selected) colors.onAccent else colors.ink,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .padding(end = FlexaSpace.s8)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) colors.hero else colors.card)
                        .clickable { mood = id }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
        val blocks = table.blocks.filter { it.mood == mood }
        if (blocks.isEmpty()) return
        val pager = rememberPagerState(pageCount = { blocks.size })
        LaunchedEffect(mood) { pager.scrollToPage(blocks.indexOfFirst { it == matched }.coerceAtLeast(0)) }
        HorizontalPager(state = pager, verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth().weight(1f)) { page ->
            val block = blocks[page]
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp)) {
                ReadingBlock(tenseName(block.mood, block.tense), "${page + 1} / ${blocks.size}") {
                    block.rows.filter { it.display.isNotBlank() }.forEachIndexed { index, row ->
                        val (pronoun, written) = splitForm(row.display)
                        val marked = (form.isNotBlank() && row.bare.equals(form, true)) || formIsIrregular(verb, row.bare)
                        if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
                        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(pronoun, color = colors.secondary, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(0.33f))
                            Text(written, color = if (marked) colors.accent else colors.ink,
                                style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(0.67f))
                        }
                    }
                }
                if (blocks.size > 1) Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) {
                    repeat(blocks.size) { i ->
                        Box(Modifier.padding(horizontal = 3.dp).size(6.dp).clip(CircleShape)
                            .background(if (page == i) colors.accent else colors.hairline))
                    }
                }
            }
        }
    }
}

internal fun splitForm(display: String): Pair<String, String> {
    val trimmed = display.trim()
    val space = trimmed.lastIndexOf(' ')
    if (space <= 0) {
        val tick = trimmed.indexOf('\'')
        if (tick in 1 until trimmed.lastIndex) return trimmed.substring(0, tick + 1) to trimmed.substring(tick + 1)
        return "" to trimmed
    }
    return trimmed.substring(0, space) to trimmed.substring(space + 1)
}

internal fun formIsIrregular(infinitive: String, bare: String): Boolean {
    val stem = infinitive.removePrefix("se ").removePrefix("s'").lowercase().take(3)
    val token = bare.lowercase().substringAfterLast(' ').substringAfterLast('\'')
    if (token.length < 2 || stem.length < 2) return false
    return !token.startsWith(stem.take(2))
}

@Composable
internal fun tenseName(mood: String, tense: String): String {
    val id = when ("$mood.$tense") {
        "ind.pres" -> R.string.ind_pres
        "ind.impf" -> R.string.ind_impf
        "ind.ps" -> R.string.ind_ps
        "ind.fut" -> R.string.ind_fut
        "ind.pc" -> R.string.ind_pc
        "ind.pqp" -> R.string.ind_pqp
        "ind.pa" -> R.string.ind_pa
        "ind.fa" -> R.string.ind_fa
        "cond.pres" -> R.string.cond_pres
        "cond.past" -> R.string.cond_past
        "subj.pres" -> R.string.subj_pres
        "subj.past" -> R.string.subj_past
        "subj.impf" -> R.string.subj_impf
        "subj.pqp" -> R.string.subj_pqp
        "imp.pres" -> R.string.imp_pres
        else -> R.string.participles
    }
    return stringResource(id)
}

@Composable
fun ConjugateLookupRoute(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val colors = LocalFlexaColors.current
    var text by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(colors.bg)) {
        ScreenTitle(stringResource(R.string.conjugation), onBack = onBack)
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            textStyle = MaterialTheme.typography.titleMedium.copy(color = LocalFlexaColors.current.ink),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { if (text.isNotBlank()) onOpen(text.trim()) }),
            modifier = Modifier.padding(FlexaSpace.s16).fillMaxWidth().height(56.dp).raised(16.dp),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize().padding(horizontal = FlexaSpace.s16), contentAlignment = Alignment.CenterStart) {
                    if (text.isEmpty()) Text(stringResource(R.string.conj_prompt), color = colors.tertiary, style = MaterialTheme.typography.bodyLarge)
                    inner()
                }
            },
        )
        Text(
            stringResource(R.string.conj_open),
            color = colors.onAccent,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = FlexaSpace.s16).clip(RoundedCornerShape(14.dp)).background(colors.accent).clickable { if (text.isNotBlank()) onOpen(text.trim()) }.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s12),
        )
        Row(Modifier.padding(FlexaSpace.s16)) {
            listOf("aller", "être", "finir").forEach { sample ->
                Text(
                    sample,
                    color = colors.ink,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(end = FlexaSpace.s8).raised(12.dp).clickable { onOpen(sample) }.padding(horizontal = FlexaSpace.s16, vertical = 10.dp),
                )
            }
        }
    }
}
