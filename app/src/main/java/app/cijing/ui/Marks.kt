package app.cijing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import app.cijing.dict.Pinyin
import app.cijing.ui.theme.FlexaSpace
import app.cijing.ui.theme.LocalFlexaColors

fun languageCodes(src: Int): List<String> = when (src) {
    1 -> listOf("zh", "en")
    2 -> listOf("zh", "fr")
    3 -> listOf("en", "fr")
    else -> listOf("fr", "en")
}

@Composable
fun LangChip(code: String) {
    val colors = LocalFlexaColors.current
    val color = colors.language(code)
    val label = when (code) {
        "zh" -> "中"
        "fr" -> "FR"
        else -> "EN"
    }
    Text(
        label,
        color = color,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
fun LangChipRow(src: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        languageCodes(src).forEachIndexed { index, code ->
            if (index > 0) Spacer(Modifier.width(FlexaSpace.s4))
            LangChip(code)
        }
    }
}

@Composable
fun TonePinyin(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    val colors = LocalFlexaColors.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        text.split(Regex("\\s+")).filter { it.isNotEmpty() }.forEachIndexed { index, syllable ->
            if (index > 0) Spacer(Modifier.width(FlexaSpace.s4))
            Text(syllable, color = colors.tone(Pinyin.toneNumber(syllable)), style = style)
        }
    }
}


@Composable
fun CardFrame(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = LocalFlexaColors.current
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, colors.hairline, RoundedCornerShape(12.dp))
            .background(colors.bg)
            .padding(FlexaSpace.s16),
    ) { content() }
}
