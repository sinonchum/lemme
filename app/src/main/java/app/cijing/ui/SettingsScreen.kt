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
import androidx.compose.material3.Switch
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
        Section(stringResource(R.string.appearance))
        ChoiceRow(
            options = listOf("system" to R.string.theme_system, "light" to R.string.theme_light, "dark" to R.string.theme_dark),
            selected = app.settings.theme.value,
            onSelect = app.settings::setTheme,
        )
        ToggleRow(stringResource(R.string.dynamic_color), stringResource(R.string.dynamic_color_hint), app.settings.dynamic.value, app.settings::setDynamic)
        Section(stringResource(R.string.language))
        ChoiceRow(
            options = listOf("zh" to R.string.lang_zh, "en" to R.string.lang_en),
            selected = app.settings.lang.value,
            onSelect = { value ->
                app.settings.setLang(value)
                activity.recreate()
            },
        )
        Section(stringResource(R.string.lookup))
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
private fun ChoiceRow(options: List<Pair<String, Int>>, selected: String, onSelect: (String) -> Unit) {
    val colors = LocalFlexaColors.current
    Row(Modifier.fillMaxWidth().padding(horizontal = FlexaSpace.s8)) {
        options.forEach { (value, label) ->
            val on = value == selected
            Text(
                stringResource(label),
                color = if (on) colors.accent else colors.ink,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clickable { onSelect(value) }.padding(horizontal = FlexaSpace.s8, vertical = FlexaSpace.s12),
            )
        }
    }
}

@Composable
private fun ToggleRow(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalFlexaColors.current
    Row(Modifier.fillMaxWidth().padding(horizontal = FlexaSpace.s16, vertical = FlexaSpace.s8), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.ink, style = MaterialTheme.typography.bodyLarge)
            Text(hint, color = colors.secondary, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onChange)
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
