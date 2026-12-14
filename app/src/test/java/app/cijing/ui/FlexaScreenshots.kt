package app.cijing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cijing.data.CardEntity
import app.cijing.data.Entry
import app.cijing.data.Hit
import app.cijing.data.LangFilter
import app.cijing.ui.theme.FlexaTheme
import app.cijing.ui.theme.LocalFlexaColors
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "zh-rCN-w360dp-h800dp-xxhdpi", application = android.app.Application::class)
class FlexaScreenshots {
    @Test fun home() = shot("home-search", Tabs.HOME) {
        HomeScreen(
            query = "",
            onQuery = {},
            filter = LangFilter.ALL,
            onFilter = {},
            results = emptyList(),
            history = listOf("时间", "bonjour"),
            clipboard = null,
            onSubmit = {},
            onClipboard = {},
            onDismissClipboard = {},
            onHistory = {},
            onWord = {},
            onOcr = {},
            onSettings = {},
        )
    }

    @Test fun results() = shot("results-china", Tabs.HOME) {
        HomeScreen(
            query = "中国",
            onQuery = {},
            filter = LangFilter.ALL,
            onFilter = {},
            results = listOf(chinaHit),
            history = emptyList(),
            clipboard = null,
            onSubmit = {},
            onClipboard = {},
            onDismissClipboard = {},
            onHistory = {},
            onWord = {},
            onOcr = {},
            onSettings = {},
        )
    }

    @Test fun entryChina() = shot("entry-china", tab = null) {
        DetailBody(china, listOf("中国很大。" to "China is very large."), saved = true, verbs = emptyList(), onBack = {}, onToggle = {}, onVerb = {}, onTheme = {})
    }

    @Test fun entryChinaDark() = shot("entry-china-dark", tab = null, dark = true) {
        DetailBody(china, listOf("中国很大。" to "China is very large."), saved = false, verbs = emptyList(), onBack = {}, onToggle = {}, onVerb = {}, onTheme = {})
    }

    @Test fun conjugationAller() = shot("conjugation-aller", tab = null) {
        ConjugationRoute(verb = "aller", form = "allons", onBack = {})
    }

    @Test fun wordbook() = shot("wordbook", Tabs.BOOK) {
        WordbookBody(cards = listOf(chinaCard), onOpen = {}, onRemove = {}, onSearch = {})
    }

    @Test fun reviewEmpty() = shot("review-empty", Tabs.REVIEW) {
        ReviewBody(
            card = null,
            dueCount = 0,
            index = 0,
            revealed = false,
            savedCount = 12,
            streak = 4,
            nextDue = 1_700_000_000_000L + 2 * 86_400_000L,
            now = 1_700_000_000_000L,
            onReveal = {},
            onSearch = {},
            onGrade = {},
        )
    }

    @Test fun reviewCard() = shot("review-card", Tabs.REVIEW) {
        ReviewBody(
            card = chinaCard,
            dueCount = 3,
            index = 0,
            revealed = false,
            savedCount = 12,
            streak = 4,
            nextDue = null,
            now = 1_700_000_000_000L,
            onReveal = {},
            onSearch = {},
            onGrade = {},
        )
    }

    private fun shot(name: String, tab: String?, dark: Boolean = false, content: @Composable () -> Unit) {
        val file = File(SHOTS, "$name.png")
        file.parentFile?.mkdirs()
        captureRoboImage(file) {
            FlexaTheme(dark = dark) {
                val colors = LocalFlexaColors.current
                Column(Modifier.fillMaxSize().background(colors.bg)) {
                    Box(Modifier.weight(1f)) { content() }
                    if (tab != null) FlexaBottomBar(tab) {}
                }
            }
        }
    }

    private companion object {
        val SHOTS: File = File("/tmp/flexa-shots")
        val china = Entry(1, 1, "中国", "中國", "zhōng guó", "China\nMiddle Kingdom", "zhongguo")
        val chinaHit = Hit.Word(china, score = 100, traditionalFirst = false)
        val chinaCard = CardEntity("1:1", 1, 1, "中国", "中國", "zhōng guó", "China\nMiddle Kingdom", 0, 2.5, 1, 2, 0, 0)
    }
}
