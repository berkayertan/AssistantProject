package com.careerassistant.core.ui.pdf

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Returns a function that asks the user where to save a PDF (system file picker, so no
 * storage permission) and writes [content] there off the main thread. [onDone] gets
 * whether it worked; nothing happens if the user cancels the picker.
 */
@Composable
fun rememberPdfExport(content: () -> PdfContent, onDone: (success: Boolean) -> Unit): (fileName: String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentContent by rememberUpdatedState(content)
    val currentOnDone by rememberUpdatedState(onDone)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PDF_MIME_TYPE)) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val document = currentContent()
        scope.launch {
            val success = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { PdfWriter.write(document, it) } != null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    false
                }
            }
            currentOnDone(success)
        }
    }
    return { fileName -> launcher.launch(fileName.toSafeFileName() + ".pdf") }
}

private fun String.toSafeFileName() = replace(Regex("[\\\\/:*?\"<>|]"), " ").trim().ifBlank { "document" }

private const val PDF_MIME_TYPE = "application/pdf"
