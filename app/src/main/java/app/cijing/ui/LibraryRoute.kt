package app.cijing.ui

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.cijing.data.Library
import app.cijing.ui.theme.LocalFlexaColors
import kotlinx.coroutines.*

@Composable
fun LibraryRoute(library: Library, back: () -> Unit) {
    val colors = LocalFlexaColors.current
    val scope = rememberCoroutineScope()
    val resolver = LocalContext.current.contentResolver
    val revision by library.revision.collectAsState()
    val books by produceState(emptyList<Library.Book>(), revision) { value = withContext(Dispatchers.IO) { library.books() } }
    var pair by rememberSaveable { mutableIntStateOf(2) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var remove by remember { mutableStateOf<Library.Book?>(null) }
    fun perform(result: String, action: () -> Unit) {
        busy = true
        message = ""
        scope.launch {
            try {
                withContext(Dispatchers.IO) { action() }
                message = result
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { message = "操作失败，请检查文件格式、大小和可用空间。" }
            finally { busy = false }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val lang = pair
            perform("导入成功，已加入查词范围。") {
                val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null,null,null)?.use {
                    if (it.moveToFirst()) it.getString(0) else null
                } ?: "个人词典"
                requireNotNull(resolver.openInputStream(uri)).use { library.install(name,lang,it) }
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("我的词典",onBack=back)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("导入到",color=colors.ink,style=MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                for ((id,label) in listOf(2 to "中法",1 to "中英")) {
                    FilterChip(pair==id, {pair=id}, {Text(label)}, enabled=!busy)
                }
            }
            Text("融合模式会搜索两组已启用的词典。只导入你有权使用的文件，数据仅保存在本机。",color=colors.secondary)
            OutlinedButton({ picker.launch(arrayOf("*/*")) },Modifier.fillMaxWidth(),enabled=!busy) { Text("选择词典文件") }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (message.isNotBlank()) Text(message,color=colors.accent)
            Text("TSV · UTF-8，每行词头和释义用制表符分隔，无表头，最多 32 MB。\nStarDict · ZIP 内含同名 .ifo、.idx、.dict 或 .dict.dz，限 32 位纯文本 m 格式，最多 128 MB。",color=colors.secondary,style=MaterialTheme.typography.bodySmall)
            HorizontalDivider()
            Text("已导入 · ${books.size}",color=colors.ink,style=MaterialTheme.typography.titleMedium)
            for (book in books) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(book.name,color=colors.ink)
                        Text((if(book.lang==1) "中英" else "中法")+" · ${book.count} 条",color=colors.secondary)
                    }
                    ClearSwitch(book.enabled,{ on -> perform("") { library.enable(book.id,on) } },enabled=!busy)
                    TextButton({ remove=book },enabled=!busy) { Text("移除") }
                }
            }
        }
    }
    remove?.let { book ->
        AlertDialog(onDismissRequest={remove=null},title={Text("移除 ${book.name}？")},text={Text("只移除应用内的副本，原文件不受影响。")},
            confirmButton={ TextButton({ remove=null; perform("已移除") { library.remove(book.id) } }) { Text("移除") } },
            dismissButton={ TextButton({remove=null}) { Text("取消") } })
    }
}
