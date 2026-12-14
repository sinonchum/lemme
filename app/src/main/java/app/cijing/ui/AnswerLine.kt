package app.cijing.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.cijing.R
import app.cijing.data.Hit
import app.cijing.dict.Conjugator
import app.cijing.ui.theme.LocalFlexaColors

@Composable
internal fun AnswerLine(hit: Hit, input: String, open: (Hit) -> Unit) {
    val colors = LocalFlexaColors.current
    val type = MaterialTheme.typography
    Column(Modifier.fillMaxWidth().clickable { open(hit) }.padding(horizontal = 24.dp, vertical = 14.dp)) {
        when (hit) {
            is Hit.Word -> {
                val e = hit.entry
                val lang = when (e.src) { 1 -> "EN"; 2 -> "FR"; 3 -> "EN → FR"; else -> "FR → EN" }
                val direct = hit.lemma.isNotEmpty()
                val head = if (hit.traditionalFirst) e.trad ?: e.simp else e.simp
                Row {
                    Text(lang, color = colors.accent, style = type.labelLarge, modifier = Modifier.widthIn(min = 40.dp))
                    Text(if (direct) input + (if (!input.equals(hit.lemma,true)) " → ${hit.lemma}" else "") else head,
                        color = colors.ink, style = type.titleLarge)
                }
                Text(if (direct) head else e.gloss.lineSequence().first(), color = colors.ink,
                    style = type.bodyLarge, modifier = Modifier.padding(top = 4.dp))
                if (hit.note.isNotBlank()) Text(hit.note, style = type.bodyMedium, color = colors.secondary)
            }
            is Hit.Verb -> {
                val verb = hit.conj.infinitive
                val table = remember(verb) { Conjugator.conjugate(verb) }
                Text("FR    " + hit.conj.bare + if (verb != hit.conj.bare) " → $verb" else "", style = type.titleLarge, color = colors.ink)
                val meaning = hit.meanings.firstOrNull()
                if (meaning == null) Text(stringResource(R.string.missing_meaning), color = colors.secondary)
                else Text(meaning.simp + "  ›", color = colors.accent, style = type.titleMedium,
                    modifier = Modifier.clickable { open(Hit.Word(meaning, 100, false)) }.padding(vertical = 10.dp))
                for (analysis in hit.analyses.distinctBy { it.mood to it.tense }) {
                    val mood = when (analysis.mood) {
                        "ind" -> R.string.mood_ind
                        "cond" -> R.string.mood_cond
                        "imp" -> R.string.mood_imp
                        "subj" -> R.string.mood_subj
                        "part" -> R.string.mood_part
                        else -> continue
                    }
                    val rows = table?.blocks?.firstOrNull { it.mood == analysis.mood && it.tense == analysis.tense }
                        ?.rows.orEmpty().filter { it.bare.equals(analysis.bare, true) }.joinToString(" / ") { it.display }
                    val tense = tenseName(analysis.mood, analysis.tense)
                    val description = if (analysis.mood in listOf("imp", "part")) tense else stringResource(mood) + " · " + tense
                    Text("$rows  ·  $description",
                        style = type.bodyMedium, color = colors.secondary)
                }
                Text(stringResource(R.string.all_forms) + "  →", color = colors.accent, style = type.labelLarge, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
    HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = colors.sunken)
}
