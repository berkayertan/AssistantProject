package com.careerassistant.core.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.Log
import com.careerassistant.core.common.dispatchers.AppDispatcher
import com.careerassistant.core.common.dispatchers.Dispatcher
import com.careerassistant.core.domain.repository.CvTextRecognizer
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.min

/**
 * OCR for scanned CVs: each page is rendered with the platform's PdfRenderer and read by
 * ML Kit's on-device text recognizer (Latin script). The model is provided by Google Play
 * services, which downloads it once (requested at install time through the manifest); until it
 * is available, OCR reports no text. Recognition runs on the device; nothing is uploaded.
 */
internal class MlKitCvTextRecognizer @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:Dispatcher(AppDispatcher.IO) private val ioDispatcher: CoroutineDispatcher,
) : CvTextRecognizer {

    override suspend fun recognizePdf(uri: String): String? = withContext(ioDispatcher) {
        try {
            context.contentResolver.openFileDescriptor(Uri.parse(uri), "r")?.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    try {
                        val pages = mutableListOf<String>()
                        for (index in 0 until min(renderer.pageCount, MAX_PAGES)) {
                            // `use` is inline, so the suspending OCR call is allowed inside it.
                            renderer.openPage(index).use { page ->
                                // Page sizes are in points (1/72 inch); 2x gives ~144 dpi, enough for body text.
                                val bitmap = Bitmap.createBitmap(page.width * SCALE, page.height * SCALE, Bitmap.Config.ARGB_8888)
                                try {
                                    bitmap.eraseColor(Color.WHITE)
                                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    pages += recognizer.process(InputImage.fromBitmap(bitmap, 0)).await().text
                                } finally {
                                    bitmap.recycle()
                                }
                            }
                        }
                        pages.joinToString("\n\n")
                    } finally {
                        recognizer.close()
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            failed(e)
        } catch (e: SecurityException) {
            failed(e)
        } catch (e: MlKitException) {
            // Most often UNAVAILABLE: Play services hasn't downloaded the model yet.
            failed(e)
        } catch (e: RuntimeException) {
            // ML Kit and PdfRenderer report unusable input this way.
            failed(e)
        }
    }

    /** Logs why OCR gave up (never the CV's content) and reports "no text". */
    private fun failed(e: Exception): String? {
        Log.w(TAG, "Text recognition failed", e)
        return null
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { continuation.resume(it) }
        addOnFailureListener { continuation.resumeWithException(it) }
        addOnCanceledListener { continuation.cancel() }
    }

    private companion object {
        const val TAG = "CvTextRecognizer"
        const val SCALE = 2

        /** CVs are rarely longer; this also bounds the time OCR takes. */
        const val MAX_PAGES = 5
    }
}
