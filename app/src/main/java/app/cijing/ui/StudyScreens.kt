package app.cijing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import app.cijing.ui.theme.CijingSpace
import app.cijing.ui.theme.LocalCijingColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WordbookRoute(app: AppContainer, nav: NavHostController) {
    val colors = LocalCijingColors.current
    val cards by app.users.cards().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.tab_book),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink,
            modifier = Modifier.padding(horizontal = CijingSpace.s16, vertical = CijingSpace.s16),
        )
        if (cards.isEmpty()) {
            EmptyText(stringResource(R.string.book_empty))
        } else {
            Text(
                stringResource(R.string.book_count, cards.size),
                color = colors.secondary,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = CijingSpace.s16, vertical = CijingSpace.s4),
            )
            LazyColumn {
                items(cards, key = { it.key }) { card ->
                    Column(
                        Modifier.fillMaxWidth().clickable { openEntry(nav, card.entryId) }.padding(horizontal = CijingSpace.s16, vertical = CijingSpace.s12),
                    ) {
                        Row {
                            Text(card.head, style = MaterialTheme.typography.titleLarge, color = colors.ink, modifier = Modifier.weight(1f))
                            Text(
                                stringResource(R.string.remove),
                                color = colors.secondary,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.clickable { scope.launch(Dispatchers.IO) { app.users.remove(card.key) } },
                            )
                        }
                        if (!card.pinyin.isNullOrBlank()) {
                            Text(card.pinyin, color = colors.secondary, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            card.gloss.lineSequence().firstOrNull().orEmpty(),
                            color = colors.ink,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Hairline()
                }
            }
        }
    }
}

@Composable
fun ReviewRoute(app: AppContainer) {
    val colors = LocalCijingColors.current
    var queue by remember { mutableStateOf<List<CardEntity>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        queue = withContext(Dispatchers.IO) { app.users.due() }
    }
    val card = queue.getOrNull(index)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            stringResource(R.string.tab_review),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink,
            modifier = Modifier.padding(horizontal = CijingSpace.s16, vertical = CijingSpace.s16),
        )
        if (card == null) {
            EmptyText(stringResource(R.string.review_empty))
            return@Column
        }
        Text(
            stringResource(R.string.review_progress, index + 1, queue.size),
            color = colors.secondary,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = CijingSpace.s16),
        )
        Text(
            card.head,
            style = MaterialTheme.typography.displaySmall,
            color = colors.ink,
            modifier = Modifier.padding(horizontal = CijingSpace.s16, vertical = CijingSpace.s24),
        )
        if (!card.pinyin.isNullOrBlank()) {
            Text(card.pinyin, color = colors.secondary, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = CijingSpace.s16))
        }
        if (!revealed) {
            Text(
                stringResource(R.string.reveal),
                color = colors.accent,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(CijingSpace.s16).clickable { revealed = true },
            )
        } else {
            Text(
                card.gloss,
                color = colors.ink,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = CijingSpace.s16, vertical = CijingSpace.s16),
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = CijingSpace.s8, vertical = CijingSpace.s16)) {
                GradeButton(stringResource(R.string.grade_again)) { grade(app, card, Grade.AGAIN, scope) { index++; revealed = false } }
                GradeButton(stringResource(R.string.grade_hard)) { grade(app, card, Grade.HARD, scope) { index++; revealed = false } }
                GradeButton(stringResource(R.string.grade_good)) { grade(app, card, Grade.GOOD, scope) { index++; revealed = false } }
                GradeButton(stringResource(R.string.grade_easy)) { grade(app, card, Grade.EASY, scope) { index++; revealed = false } }
            }
        }
    }
}

private fun grade(
    app: AppContainer,
    card: CardEntity,
    grade: Grade,
    scope: kotlinx.coroutines.CoroutineScope,
    after: () -> Unit,
) {
    scope.launch {
        withContext(Dispatchers.IO) { app.users.grade(card, grade) }
        withContext(Dispatchers.Main) { after() }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.GradeButton(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = LocalCijingColors.current.ink,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.weight(1f).clickable(onClick = onClick).padding(vertical = CijingSpace.s12),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

@Composable
fun ConjugationRoute(verb: String, form: String, onBack: () -> Unit) {
    val colors = LocalCijingColors.current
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
            modifier = Modifier.padding(horizontal = CijingSpace.s16),
        )
        if (table.eitherAuxiliary) {
            Text(
                stringResource(R.string.aux_either),
                color = colors.tertiary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = CijingSpace.s16, vertical = CijingSpace.s4),
            )
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = CijingSpace.s8, vertical = CijingSpace.s8)) {
            listOf(
                "ind" to R.string.mood_ind,
                "cond" to R.string.mood_cond,
                "subj" to R.string.mood_subj,
                "imp" to R.string.mood_imp,
                "part" to R.string.mood_part,
            ).forEach { (id, label) ->
                val selected = mood == id
                Column(Modifier.clickable { mood = id }.padding(horizontal = CijingSpace.s8)) {
                    Text(stringResource(label), color = if (selected) colors.accent else colors.secondary, style = MaterialTheme.typography.labelLarge)
                    androidx.compose.foundation.layout.Box(
                        Modifier
                            .padding(top = CijingSpace.s4)
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(if (selected) colors.accent else colors.bg),
                    )
                }
            }
        }
        Column(Modifier.verticalScroll(rememberScrollState()).weight(1f)) {
            val blocks = table.blocks.filter { it.mood == mood }
            blocks.forEach { block ->
                Text(
                    tenseName(block.mood, block.tense),
                    color = colors.secondary,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = CijingSpace.s16, vertical = CijingSpace.s8),
                )
                block.rows.filter { it.display.isNotBlank() }.forEach { row ->
                    val hit = form.isNotBlank() && row.bare.equals(form, ignoreCase = true)
                    Text(
                        row.display,
                        color = if (hit) colors.accent else colors.ink,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = CijingSpace.s16, vertical = CijingSpace.s4),
                    )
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

