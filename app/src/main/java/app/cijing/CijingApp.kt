package app.cijing

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateOf
import app.cijing.data.Dictionary
import app.cijing.data.UserRepository
import app.cijing.dict.VerbIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CijingApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.start()
    }
}

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("cijing", Context.MODE_PRIVATE)
    val lang = mutableStateOf(prefs.getString(KEY_LANG, "zh") ?: "zh")
    val theme = mutableStateOf(prefs.getString(KEY_THEME, "system") ?: "system")
    val dynamic = mutableStateOf(prefs.getBoolean(KEY_DYNAMIC, false))
    val clipboard = mutableStateOf(prefs.getBoolean(KEY_CLIP, false))

    fun setLang(value: String) = edit { putString(KEY_LANG, value) }.also { lang.value = value }
    fun setTheme(value: String) = edit { putString(KEY_THEME, value) }.also { theme.value = value }
    fun setDynamic(value: Boolean) = edit { putBoolean(KEY_DYNAMIC, value) }.also { dynamic.value = value }
    fun setClipboard(value: Boolean) = edit { putBoolean(KEY_CLIP, value) }.also { clipboard.value = value }

    private fun edit(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(block).apply()
    }

    companion object {
        const val KEY_LANG = "lang"
        const val KEY_THEME = "theme"
        const val KEY_DYNAMIC = "dynamic"
        const val KEY_CLIP = "clip"
    }
}

class AppContainer(context: Context) {
    val appContext = context.applicationContext
    val settings = SettingsStore(appContext)
    val dictionary = mutableStateOf<Dictionary?>(null)
    val verbs = MutableStateFlow<VerbIndex?>(null)
    val ready = mutableStateOf(false)
    val error = mutableStateOf<String?>(null)
    val pending = MutableStateFlow<String?>(null)
    lateinit var users: UserRepository
        private set
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun start() {
        scope.launch {
            try {
                val dict = Dictionary.open(appContext)
                val userStore = UserRepository.open(appContext)
                withContext(Dispatchers.Main) {
                    users = userStore
                    dictionary.value = dict
                    ready.value = true
                }
                val words = appContext.assets.open("verbs.txt").bufferedReader().use { it.readLines() }
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                verbs.value = VerbIndex.build(words)
            } catch (error: Throwable) {
                withContext(Dispatchers.Main) {
                    this@AppContainer.error.value = error.message ?: error.javaClass.simpleName
                }
            }
        }
    }
}
