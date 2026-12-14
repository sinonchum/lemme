package app.cijing.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import app.cijing.AppContainer
import app.cijing.R
import app.cijing.ui.theme.FlexaSpace
import app.cijing.ui.theme.LocalFlexaColors

@Composable
fun SettingsRoute(app: AppContainer, nav: NavHostController) {
    val colors = LocalFlexaColors.current
    val activity = requireNotNull(androidx.activity.compose.LocalActivity.current)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle(stringResource(R.string.settings), onBack = { nav.popBackStack() })
        Text("我的词典    ›", color = colors.accent, style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth().clickable { nav.navigate("library") }.padding(FlexaSpace.s16))
        Hairline()
        ChoiceRow(title = stringResource(R.string.appearance),
            options = listOf("system" to R.string.theme_system, "light" to R.string.theme_light, "dark" to R.string.theme_dark),
            selected = app.settings.theme.value,
            onSelect = app.settings::setTheme,
        )
        ToggleRow(stringResource(R.string.dynamic_color), stringResource(R.string.dynamic_color_hint), app.settings.dynamic.value, app.settings::setDynamic)
        ChoiceRow(title = stringResource(R.string.language),
            options = listOf("zh" to R.string.lang_zh, "en" to R.string.lang_en),
            selected = app.settings.lang.value,
            onSelect = { value ->
                app.settings.setLang(value)
                activity.recreate()
            },
        )
        Text(stringResource(R.string.voice_data) + "    ›", color = colors.accent,
            modifier = Modifier.fillMaxWidth().clickable { voices(activity) }.padding(FlexaSpace.s16))
        Section(stringResource(R.string.lookup))
        var enabled by remember { mutableStateOf(activity.online()) }
        ToggleRow(stringResource(R.string.online_title), stringResource(R.string.online_hint), enabled) {
            enabled = it
            activity.lookupPrefs().edit().putBoolean("online", it).apply()
        }
        ToggleRow(stringResource(R.string.clipboard_lookup), stringResource(R.string.clipboard_hint), app.settings.clipboard.value, app.settings::setClipboard)
        Text(
            stringResource(R.string.ocr_note),
            color = colors.secondary,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s8),
        )
        Hairline()
        Text(
            stringResource(R.string.about_flexa),
            color = colors.ink,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s16),
        )
        Text(
            stringResource(R.string.licenses),
            color = colors.ink,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.fillMaxWidth().clickable { nav.navigate("licenses") }.padding(FlexaSpace.s16),
        )
        Hairline()
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        color = LocalFlexaColors.current.secondary,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s12),
    )
}

@Composable
private fun ChoiceRow(title: String, options: List<Pair<String, Int>>, selected: String, onSelect: (String) -> Unit) {
    val colors = LocalFlexaColors.current
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable { expanded = true }.padding(FlexaSpace.s16), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), color = colors.ink, style = MaterialTheme.typography.bodyLarge)
        Box {
            val current = options.firstOrNull { it.first == selected } ?: options.first()
            Text(stringResource(current.second) + "   ▾", color = colors.ink, style = MaterialTheme.typography.titleMedium)
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = colors.card) {
                options.forEach { (value, label) ->
                    DropdownMenuItem(text = { Text(stringResource(label), color = colors.ink) },
                        trailingIcon = { if (value == current.first) Text("✓", color = colors.ink) },
                        onClick = { expanded = false; if (value != selected) onSelect(value) })
                }
            }
        }
    }
    Hairline()
}

@Composable
private fun ToggleRow(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalFlexaColors.current
    Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s12), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.ink, style = MaterialTheme.typography.bodyLarge)
            Text(hint, color = colors.secondary, style = MaterialTheme.typography.bodySmall)
        }
        ClearSwitch(checked, null)
    }
}

@Composable
fun LicensesRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val notice = remember {
        context.assets.open("NOTICE.txt").bufferedReader().use { it.readText() }
    }
    Column(Modifier.fillMaxSize()) {
        ScreenTitle(stringResource(R.string.licenses), onBack = onBack)
        Text(
            notice,
            color = LocalFlexaColors.current.ink,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(FlexaSpace.s16),
        )
    }
}
