package app.cijing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import app.cijing.AppContainer
import app.cijing.R
import app.cijing.data.CardEntity
import app.cijing.dict.Conjugator
import app.cijing.dict.Grade
import androidx.compose.ui.unit.dp
import app.cijing.ui.theme.FlexaSpace
import app.cijing.ui.theme.LocalFlexaColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WordbookRoute(app: AppContainer, nav: NavHostController) {
    val cards by app.users.cards().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    WordbookBody(
        cards = cards,
        onOpen = { openEntry(nav, it) },
        onRemove = { key -> scope.launch(Dispatchers.IO) { app.users.remove(key) } },
        onSearch = { nav.openTab(Tabs.HOME) },
    )
}

@Composable
internal fun WordbookBody(
    cards: List<CardEntity>,
    onOpen: (Long) -> Unit,
    onRemove: (String) -> Unit,
    onSearch: () -> Unit,
) {
    val colors = LocalFlexaColors.current
    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.tab_book),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink,
            modifier = Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s16),
        )
        if (cards.isEmpty()) {
            Text(
                stringResource(R.string.book_empty),
                color = colors.secondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = FlexaSpace.s16),
            )
            Text(
                stringResource(R.string.review_cta),
                color = colors.accent,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(FlexaSpace.s16).clickable(onClick = onSearch),
            )
        } else {
            Text(
                androidx.compose.ui.res.pluralStringResource(R.plurals.book_count, cards.size, cards.size),
                color = colors.secondary,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s4),
            )
            LazyColumn {
                items(cards, key = { it.key }) { card ->
                    CardFrame(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s4)
                            .clickable { onOpen(card.entryId) },
                    ) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(card.head, style = MaterialTheme.typography.titleLarge, color = colors.ink, modifier = Modifier.weight(1f))
                            LangChipRow(card.src)
                        }
                        if (!card.pinyin.isNullOrBlank()) {
                            TonePinyin(
                                card.pinyin,
                                MaterialTheme.typography.bodyMedium,
                                Modifier.padding(top = FlexaSpace.s4),
                            )
                        }
                        Text(
                            card.gloss.lineSequence().firstOrNull().orEmpty(),
                            color = colors.ink,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = FlexaSpace.s8),
                        )
                        Text(
                            stringResource(R.string.remove),
                            color = colors.secondary,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(top = FlexaSpace.s8).clickable { onRemove(card.key) },
                        )
                    }
                }
            }
        }
    }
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = FlexaSpace.s24)) {
        Text(
            stringResource(R.string.tab_review),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink,
            modifier = Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s16),
        )
        if (card == null) {
            Text(
                stringResource(R.string.review_empty),
                color = colors.ink,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = FlexaSpace.s16),
            )
            CardFrame(Modifier.padding(FlexaSpace.s16).fillMaxWidth()) {
                Column {
                    StatLine(stringResource(R.string.review_streak), streak.toString())
                    StatLine(stringResource(R.string.review_saved), savedCount.toString())
                    StatLine(
                        stringResource(R.string.review_next),
                        nextDue?.let { formatDue(it, now) } ?: stringResource(R.string.review_next_none),
                    )
                }
            }
            Text(
                stringResource(R.string.review_cta),
                color = colors.onAccent,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .padding(horizontal = FlexaSpace.s16)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .background(colors.accent)
                    .clickable(onClick = onSearch)
                    .padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s12),
            )
            return@Column
        }
        Text(
            stringResource(R.string.review_progress, index + 1, dueCount),
            color = colors.secondary,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = FlexaSpace.s16),
        )
        CardFrame(Modifier.padding(FlexaSpace.s16).fillMaxWidth()) {
            Column {
                Text(card.head, style = MaterialTheme.typography.displaySmall, color = colors.ink)
                if (!card.pinyin.isNullOrBlank()) {
                    TonePinyin(card.pinyin, MaterialTheme.typography.titleMedium, Modifier.padding(top = FlexaSpace.s8))
                }
                if (!revealed) {
                    Text(
                        stringResource(R.string.reveal),
                        color = colors.accent,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = FlexaSpace.s16).clickable(onClick = onReveal),
                    )
                } else {
                    Text(
                        card.gloss,
                        color = colors.ink,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = FlexaSpace.s16),
                    )
                }
            }
        }
        if (revealed) {
            Row(Modifier.fillMaxWidth().padding(horizontal = FlexaSpace.s8)) {
                GradeButton(stringResource(R.string.grade_again)) { onGrade(Grade.AGAIN) }
                GradeButton(stringResource(R.string.grade_hard)) { onGrade(Grade.HARD) }
                GradeButton(stringResource(R.string.grade_good)) { onGrade(Grade.GOOD) }
                GradeButton(stringResource(R.string.grade_easy)) { onGrade(Grade.EASY) }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    val colors = LocalFlexaColors.current
    Row(Modifier.fillMaxWidth().padding(vertical = FlexaSpace.s8), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(label, color = colors.secondary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, color = colors.ink, style = MaterialTheme.typography.titleMedium)
    }
}

private fun formatDue(at: Long, now: Long): String {
    val days = ((at - now) / 86_400_000L).toInt().coerceAtLeast(0)
    return if (days <= 0) "0" else days.toString()
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.GradeButton(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = LocalFlexaColors.current.ink,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.weight(1f).clickable(onClick = onClick).padding(vertical = FlexaSpace.s12),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

@Composable
fun ConjugationRoute(verb: String, form: String, onBack: () -> Unit) {
    val colors = LocalFlexaColors.current
    val table = remember(verb) { Conjugator.conjugate(verb) }
    var mood by remember(verb) { mutableStateOf("ind") }
    Column(Modifier.fillMaxSize()) {
        ScreenTitle(verb, onBack = onBack)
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
            Text(
                stringResource(R.string.aux_either),
                color = colors.tertiary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s4),
            )
        }
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = FlexaSpace.s8, vertical = FlexaSpace.s8),
        ) {
            listOf(
                "ind" to R.string.mood_ind,
                "cond" to R.string.mood_cond,
                "subj" to R.string.mood_subj,
                "imp" to R.string.mood_imp,
                "part" to R.string.mood_part,
            ).forEach { (id, label) ->
                val selected = mood == id
                Column(
                    Modifier.clickable { mood = id }.padding(horizontal = FlexaSpace.s8),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(label), color = if (selected) colors.accent else colors.secondary, style = MaterialTheme.typography.labelLarge)
                    Box(
                        Modifier
                            .padding(top = FlexaSpace.s4)
                            .height(2.dp)
                            .width(20.dp)
                            .background(if (selected) colors.accent else colors.bg),
                    )
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            val blocks = table.blocks.filter { it.mood == mood }
            blocks.forEach { block ->
                Text(
                    tenseName(block.mood, block.tense),
                    color = colors.secondary,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s8),
                )
                Column(
                    Modifier
                        .padding(horizontal = FlexaSpace.s16)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, colors.hairline, RoundedCornerShape(12.dp)),
                ) {
                    block.rows.filter { it.display.isNotBlank() }.forEach { row ->
                        val hit = form.isNotBlank() && row.bare.equals(form, ignoreCase = true)
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s8),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .padding(end = FlexaSpace.s12)
                                    .width(3.dp)
                                    .height(16.dp)
                                    .background(if (hit) colors.accent else colors.hairline),
                            )
                            Text(
                                row.display,
                                color = if (hit) colors.accent else colors.ink,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun tenseName(mood: String, tense: String): String {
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

