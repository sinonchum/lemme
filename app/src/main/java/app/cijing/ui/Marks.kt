package app.cijing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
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
fun Modifier.raised(radius: Dp = 20.dp): Modifier {
    val colors = LocalFlexaColors.current
    val shape = RoundedCornerShape(radius)
    return this
        .shadow(
            elevation = if (colors.dark) 8.dp else 14.dp,
            shape = shape,
            ambientColor = Color(0x330E1824),
            spotColor = Color(0x240E1824),
        )
        .clip(shape)
        .background(colors.card)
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
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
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
            Text(syllable, color = colors.tone(Pinyin.toneNumber(syllable)), style = style, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun CardFrame(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.raised().padding(FlexaSpace.s16)) { content() }
}

fun highlightHead(text: String, head: String, accent: Color): AnnotatedString {
    val needle = head.trim()
    if (needle.isEmpty()) return AnnotatedString(text)
    val lower = text.lowercase()
    val key = needle.lowercase()
    return buildAnnotatedString {
        var index = 0
        while (index < text.length) {
            val at = lower.indexOf(key, index)
            if (at < 0) {
                append(text.substring(index))
                break
            }
            append(text.substring(index, at))
            withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold)) {
                append(text.substring(at, at + needle.length))
            }
            index = at + needle.length
        }
    }
}

/** Overlapping geometry used in empty states. No pictograms. */
@Composable
fun EmptyMark(glyph: String) {
    val colors = LocalFlexaColors.current
    Box(Modifier.size(188.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(132.dp)
                .offset(x = (-18).dp, y = 6.dp)
                .clip(CircleShape)
                .background(colors.hero),
        )
        Box(
            Modifier
                .size(64.dp)
                .offset(x = 46.dp, y = (-34).dp)
                .clip(CircleShape)
                .background(colors.accent),
        )
        Box(
            Modifier
                .size(width = 92.dp, height = 22.dp)
                .offset(y = 46.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(colors.card),
        )
        Text(
            glyph,
            color = colors.onHero,
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.offset(x = (-16).dp, y = 2.dp),
        )
    }
}
