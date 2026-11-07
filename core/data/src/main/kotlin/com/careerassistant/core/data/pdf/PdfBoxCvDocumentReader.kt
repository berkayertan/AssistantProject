package com.careerassistant.core.data.pdf

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.careerassistant.core.common.dispatchers.AppDispatcher
import com.careerassistant.core.common.dispatchers.Dispatcher
import com.careerassistant.core.domain.repository.CvDocumentReader
import com.careerassistant.core.domain.repository.PdfReadResult
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import javax.inject.Inject

/**
 * Extracts text from a PDF the user picked with the system file picker, using
 * PdfBox-Android. Runs entirely on the device: the file never leaves the phone.
 */
internal class PdfBoxCvDocumentReader @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:Dispatcher(AppDispatcher.IO) private val ioDispatcher: CoroutineDispatcher,
) : CvDocumentReader {

    override suspend fun readPdf(uri: String): PdfReadResult = withContext(ioDispatcher) {
        val parsed = uri.toUri()
        val (fileName, size) = metadata(parsed)
        if (size != null && size > MAX_BYTES) return@withContext PdfReadResult.TooLarge(MAX_MEGABYTES)
        try {
            val bytes = context.contentResolver.openInputStream(parsed)?.use { it.readAtMost(MAX_BYTES + 1) }
                ?: return@withContext PdfReadResult.Unreadable
            when {
                bytes.size > MAX_BYTES -> PdfReadResult.TooLarge(MAX_MEGABYTES)
                !bytes.startsWithPdfHeader() -> PdfReadResult.Unreadable
                else -> extract(bytes, fileName)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: InvalidPasswordException) {
            PdfReadResult.PasswordProtected
        } catch (e: Exception) {
            // Damaged files, unsupported features, revoked URI permissions...
            PdfReadResult.Unreadable
        } catch (e: LinkageError) {
            // Certificate-encrypted PDFs need BouncyCastle's PKIX module, which is left out.
            PdfReadResult.Unreadable
        }
    }

    private fun extract(bytes: ByteArray, fileName: String?): PdfReadResult {
        ensureInitialized()
        return PDDocument.load(bytes).use { document ->
            val pages = document.numberOfPages
            val text = PDFTextStripper().getText(document)
            val letters = text.count(Char::isLetterOrDigit)
            // Scanned pages contain images, not text. A real CV page has hundreds of
            // characters, so a near-empty result means OCR would be needed.
            if (pages == 0 || letters < MIN_CHARACTERS_PER_PAGE * pages) {
                PdfReadResult.NeedsOcr(fileName, pages)
            } else {
                PdfReadResult.Text(text, fileName, pages)
            }
        }
    }

    private fun metadata(uri: Uri): Pair<String?, Long?> = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null to null
                val name = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let(cursor::getString)
                val size = cursor.getColumnIndex(OpenableColumns.SIZE)
                    .takeIf { it >= 0 && !cursor.isNull(it) }
                    ?.let(cursor::getLong)
                name to size
            } ?: (null to null)
    } catch (e: Exception) {
        // Some providers don't support the query; the size check then happens while reading.
        null to null
    }

    private fun ensureInitialized() {
        if (!initialized) {
            synchronized(Companion) {
                if (!initialized) {
                    PDFBoxResourceLoader.init(context)
                    initialized = true
                }
            }
        }
    }

    private fun InputStream.readAtMost(limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        while (out.size() < limit) {
            val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (read < 0) break
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun ByteArray.startsWithPdfHeader(): Boolean {
        // "%PDF-" may be preceded by a few bytes of junk, which readers tolerate.
        val head = String(this, 0, minOf(size, HEADER_SEARCH_BYTES), Charsets.ISO_8859_1)
        return "%PDF-" in head
    }

    companion object {
        const val MAX_MEGABYTES = 10
        private const val MAX_BYTES = MAX_MEGABYTES * 1024 * 1024
        private const val MIN_CHARACTERS_PER_PAGE = 40
        private const val BUFFER_SIZE = 64 * 1024
        private const val HEADER_SEARCH_BYTES = 1024

        @Volatile
        private var initialized = false
    }
}
