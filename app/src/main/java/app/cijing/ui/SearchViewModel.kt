package app.cijing.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.cijing.AppContainer
import app.cijing.data.Hit
import app.cijing.data.LangFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.snapshotFlow

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SearchViewModel(private val app: AppContainer) : ViewModel() {
    var query by mutableStateOf("")
    var filter by mutableStateOf(LangFilter.entries.firstOrNull { it.name == app.settings.scopeName } ?: LangFilter.ALL)
        private set
    fun selectPair(value: LangFilter) {
        filter = value
        app.settings.scopeName = value.name
    }
    var completed by mutableStateOf<Pair<String, LangFilter>?>(null)
    var loading by mutableStateOf(false)
    var failed by mutableStateOf(false)
    var results by mutableStateOf<List<Hit>>(emptyList())
    var history by mutableStateOf<List<String>>(emptyList())
    var clipboardText by mutableStateOf<String?>(null)
    private var lastSuggested: String? = null

    init {
        viewModelScope.launch {
            snapshotFlow { app.ready.value }.filter { it }.first()
            app.users.history().collect { rows -> history = rows.map { it.query } }
        }
        viewModelScope.launch {
            combine(snapshotFlow { Triple(query, filter, app.dictionary.value) }, app.verbs, snapshotFlow { app.dictionary.value }.filter { it != null }.flatMapLatest { it!!.library!!.revision }) { request, verbs, _ ->
                request to verbs
            }.collectLatest { (request, verbs) ->
                val (text, pair, dict) = request
                completed = null
                results = emptyList()
                failed = false
                loading = text.isNotBlank()
                if (!loading || dict == null) return@collectLatest
                delay(85)
                try {
                    val rows = withContext(Dispatchers.IO) { dict.search(text, pair, verbs) }
                    if (text == query && pair == filter) { results = rows; completed = text to pair }
                } catch (e: android.database.sqlite.SQLiteException) {
                    failed = true
                } finally {
                    loading = false
                }
            }
        }
    }

    fun submit() {
        val text = query.trim()
        if (text.isEmpty() || !app.ready.value) return
        viewModelScope.launch { app.users.remember(text) }
    }

    fun suggestClipboard(context: Context) {
        if (!app.settings.clipboard.value) return
        val text = readClipboard(context) ?: return
        if (text == lastSuggested || text == query) return
        lastSuggested = text
        clipboardText = text
    }

    fun acceptClipboard() {
        val text = clipboardText ?: return
        query = text
        clipboardText = null
        submit()
    }
}

fun readClipboard(context: Context): String? = try {
    val clip = context.getSystemService(ClipboardManager::class.java)
    val text = clip?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
    text?.takeIf { it.length in 1..80 && it.lines().size <= 2 }
} catch (_: Throwable) {
    null
}

class SearchModelFactory(private val app: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = SearchViewModel(app) as T
}
