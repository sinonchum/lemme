package app.cijing.ui

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.cijing.R
import app.cijing.speech.Speaker
import app.cijing.ui.theme.LocalFlexaColors
import java.util.Locale
import kotlinx.coroutines.*

internal fun voices(context: Context) {
    for (action in listOf(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA, "com.android.settings.TTS_SETTINGS", android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) {
        if (runCatching { context.startActivity(Intent(action)) }.isSuccess) return
    }
    android.widget.Toast.makeText(context, R.string.voice_missing, android.widget.Toast.LENGTH_LONG).show()
}

internal fun phonetics(context: Context, head: String, locale: Locale): String {
    val file = when (locale) { Locale.UK -> "en_UK"; Locale.US -> "en_US"; else -> "fr_FR" }
    val key = head.lowercase(Locale.ROOT)
    val words = key.split(' ')
    val parts = mutableMapOf<String, String>()
    context.assets.open("ipa/$file.txt").bufferedReader().useLines { lines ->
        for (line in lines) {
            val name = line.substringBefore('\t')
            if (name == key) return line.substringAfter('\t')
            if (name in words) parts[name] = line.substringAfter('\t').substringBefore(',')
        }
    }
    return if (words.size in 2..6 && words.all { it in parts })
        words.joinToString("  ") { parts.getValue(it) } else ""
}

@Composable
internal fun Pronunciation(head: String, english: Boolean, original: String, speaker: Speaker) {
    val c = LocalFlexaColors.current
    val context = LocalContext.current
    var missing by remember(head) { mutableStateOf("") }
    val locales = if (english) listOf(Locale.UK, Locale.US) else listOf(Locale.FRANCE)
    val ipa by produceState<Map<Locale, String>>(emptyMap(), head, english) {
        value = withContext(Dispatchers.IO) { locales.associateWith { phonetics(context, head, it) } }
    }
    if (english && original.isNotBlank() && ipa.isNotEmpty() && ipa.values.any { it.isBlank() })
        Text(original, color = c.secondary)
    for (locale in locales) {
        val label = stringResource(when (locale) { Locale.UK -> R.string.uk_voice; Locale.US -> R.string.us_voice; else -> R.string.fr_voice })
        val text = if (!english && original.isNotBlank()) original else ipa[locale].orEmpty()
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClickLabel = label) {
            speaker.speak(head, locale) { missing = label }
        }, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = c.accent)
            Icon(painterResource(R.drawable.ic_speaker), null, Modifier.padding(horizontal = 10.dp).size(22.dp), tint = c.accent)
            Text(text, color = c.secondary, modifier = Modifier.weight(1f))
        }
    }
    if (missing.isNotEmpty()) AlertDialog(onDismissRequest = { missing = "" },
        title = { Text(missing) }, text = { Text(stringResource(R.string.voice_help)) },
        confirmButton = { TextButton({ missing = ""; voices(context) }) { Text(stringResource(R.string.voice_data)) } },
        dismissButton = { TextButton({ missing = "" }) { Text(stringResource(android.R.string.cancel)) } })
}
