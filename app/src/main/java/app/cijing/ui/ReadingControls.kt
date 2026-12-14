package app.cijing.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cijing.ui.theme.LocalFlexaColors

@Composable
internal fun ReadingBlock(title: String, trailing: String = "", content: @Composable ColumnScope.() -> Unit) {
    val c = LocalFlexaColors.current
    val shape = RoundedCornerShape(10.dp)
    Surface(Modifier.fillMaxWidth(), shape = shape, color = c.bg, border = BorderStroke(1.dp, c.hairline)) {
        Column {
            Row(Modifier.fillMaxWidth().background(c.sunken).padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), color = c.ink, style = MaterialTheme.typography.titleMedium)
                if (trailing.isNotEmpty()) Text(trailing, color = c.secondary, style = MaterialTheme.typography.labelLarge)
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), content = content)
        }
    }
}

@Composable
internal fun ClearSwitch(checked: Boolean, onChange: ((Boolean) -> Unit)?, enabled: Boolean = true) {
    val c = LocalFlexaColors.current
    val on = if (c.dark) Color(0xFF9FC4FF) else Color(0xFF174EAC)
    Switch(checked, onCheckedChange = onChange, enabled = enabled, colors = SwitchDefaults.colors(
        checkedThumbColor = c.bg, checkedTrackColor = on, checkedBorderColor = on,
        uncheckedThumbColor = c.secondary, uncheckedTrackColor = c.bg, uncheckedBorderColor = c.secondary))
}
