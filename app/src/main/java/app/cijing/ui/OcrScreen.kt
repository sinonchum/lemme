package app.cijing.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import app.cijing.AppContainer
import app.cijing.R
import androidx.compose.ui.unit.dp
import app.cijing.ui.theme.CijingSpace
import app.cijing.ui.theme.LocalCijingColors
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OcrRoute(app: AppContainer, onBack: () -> Unit, onText: (String) -> Unit) {
    val context = LocalContext.current
    val colors = LocalCijingColors.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var tokens by remember { mutableStateOf<List<String>>(emptyList()) }
    var preview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    val working = stringResource(R.string.ocr_working)
    val failed = stringResource(R.string.ocr_failed)
    val noPlay = stringResource(R.string.ocr_no_play)
    val denied = stringResource(R.string.camera_denied)
    val photo = remember {
        val dir = File(context.cacheDir, "ocr").apply { mkdirs() }
        File(dir, "capture.jpg")
    }
    fun run(uri: Uri) {
        scope.launch {
            message = working
            tokens = emptyList()
            val code = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
            if (code != ConnectionResult.SUCCESS) {
                message = noPlay
                return@launch
            }
            try {
                val text = withContext(Dispatchers.IO) {
                    preview = decodePreview(context, uri)
                    recognize(context, uri)
                }
                val dict = app.dictionary.value
                tokens = if (dict == null || text.isBlank()) emptyList() else withContext(Dispatchers.IO) { dict.segment(text) }
                message = if (tokens.isEmpty()) failed else null
            } catch (_: Throwable) {
                message = failed
            }
        }
    }
    val take = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) run(FileProvider.getUriForFile(context, "${context.packageName}.files", photo))
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) take.launch(FileProvider.getUriForFile(context, "${context.packageName}.files", photo))
        else message = denied
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) run(uri)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle(stringResource(R.string.ocr), onBack = onBack)
        RowActions(
            left = stringResource(R.string.take_photo),
            right = stringResource(R.string.pick_image),
            onLeft = {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                if (granted) take.launch(FileProvider.getUriForFile(context, "${context.packageName}.files", photo))
                else permission.launch(Manifest.permission.CAMERA)
            },
            onRight = { gallery.launch("image/*") },
        )
        Text(
            stringResource(R.string.ocr_tradeoff),
            color = colors.secondary,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = CijingSpace.s16, vertical = CijingSpace.s8),
        )
        preview?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp).padding(horizontal = CijingSpace.s16),
            )
        }
        if (message != null) {
            Text(message.orEmpty(), color = colors.secondary, modifier = Modifier.padding(CijingSpace.s16))
        }
        FlowRow(Modifier.padding(CijingSpace.s16)) {
            tokens.forEach { token ->
                Text(
                    token,
                    color = colors.ink,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.clickable { onText(token) }.padding(horizontal = CijingSpace.s8, vertical = CijingSpace.s8),
                )
            }
        }
    }
}

@Composable
private fun RowActions(left: String, right: String, onLeft: () -> Unit, onRight: () -> Unit) {
    val colors = LocalCijingColors.current
    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(horizontal = CijingSpace.s16)) {
        Text(left, color = colors.accent, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable(onClick = onLeft).padding(end = CijingSpace.s24, top = CijingSpace.s8, bottom = CijingSpace.s8))
        Text(right, color = colors.accent, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable(onClick = onRight).padding(vertical = CijingSpace.s8))
    }
}

private fun decodePreview(context: android.content.Context, uri: Uri): android.graphics.Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / sample > 1200) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}

private suspend fun recognize(context: android.content.Context, uri: Uri): String {
    val image = InputImage.fromFilePath(context, uri)
    val client = TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
    return try {
        client.process(image).await().text
    } finally {
        client.close()
    }
}

private suspend fun <T> com.google.android.gms.tasks.Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
}
