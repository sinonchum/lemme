package app.cijing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
@Config(sdk = [34], qualifiers = "zh-rCN-w411dp-h780dp-xhdpi", application = android.app.Application::class)
class FlexaScreenshots {
    @Test fun homeSearch() = shot("home-search") {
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

    @Test fun entryChina() = shot("entry-china") {
        DetailBody(
            entry = china,
            examples = listOf("中国很大。" to "China is very large."),
            saved = true,
            verbs = emptyList(),
            onBack = {},
            onToggle = {},
            onVerb = {},
        )
    }

    @Test fun entryChinaDark() = shot("entry-china-dark", dark = true) {
        DetailBody(
            entry = china,
            examples = listOf("中国很大。" to "China is very large."),
            saved = false,
            verbs = emptyList(),
            onBack = {},
            onToggle = {},
            onVerb = {},
        )
    }

    @Test fun conjugationAller() = shot("conjugation-aller") {
        ConjugationRoute(verb = "aller", form = "allons", onBack = {})
    }

    @Test fun wordbook() = shot("wordbook") {
        WordbookBody(
            cards = listOf(chinaCard),
            onOpen = {},
            onRemove = {},
            onSearch = {},
        )
    }

    @Test fun reviewEmpty() = shot("review-empty") {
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

    @Test fun reviewCard() = shot("review-card") {
        ReviewBody(
            card = chinaCard,
            dueCount = 3,
            index = 0,
            revealed = true,
            savedCount = 12,
            streak = 4,
            nextDue = null,
            now = 1_700_000_000_000L,
            onReveal = {},
            onSearch = {},
            onGrade = {},
        )
    }

    private fun shot(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        val file = File(SHOTS, "$name.png")
        file.parentFile?.mkdirs()
        captureRoboImage(file) {
            FlexaTheme(dark = dark) {
                val colors = LocalFlexaColors.current
                Box(Modifier.fillMaxSize().background(colors.bg)) { content() }
            }
        }
    }

    private companion object {
        val SHOTS: File = File("/tmp/flexa-shots")
        val china = Entry(
            id = 1,
            src = 1,
            simp = "中国",
            trad = "中國",
            pinyin = "zhōng guó",
            gloss = "China\nMiddle Kingdom",
            plain = "zhongguo",
        )
        val chinaHit = Hit.Word(china, score = 100, traditionalFirst = false)
        val chinaCard = CardEntity(
            key = "1:1",
            entryId = 1,
            src = 1,
            head = "中国",
            trad = "中國",
            pinyin = "zhōng guó",
            gloss = "China\nMiddle Kingdom",
            addedAt = 0,
            ease = 2.5,
            intervalDays = 1,
            reps = 2,
            lapses = 0,
            dueAt = 0,
        )
    }
}
