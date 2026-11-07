package com.careerassistant.core.data.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class MlKitCvTextRecognizerTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val recognizer = MlKitCvTextRecognizer(context, Dispatchers.IO)

    /** A one-page PDF whose only content is a picture of text, like a scanned CV. */
    private fun scannedPdf(lines: List<String>): File {
        val image = Bitmap.createBitmap(1190, 600, Bitmap.Config.ARGB_8888)
        Canvas(image).apply {
            drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 56f; color = Color.BLACK }
            lines.forEachIndexed { i, line -> drawText(line, 60f, 120f + i * 90f, paint) }
        }
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        page.canvas.drawBitmap(image, null, android.graphics.Rect(0, 0, 595, 300), null)
        document.finishPage(page)
        val file = File(context.cacheDir, "scan-test.pdf")
        file.outputStream().use(document::writeTo)
        document.close()
        image.recycle()
        return file
    }

    @Test
    fun readsTextFromAScannedPage() = runTest {
        val file = scannedPdf(listOf("Deniz Kaya", "Senior Android Developer", "Kotlin Compose"))
        val text = recognizer.recognizePdf(Uri.fromFile(file).toString())
        assertTrue("OCR text: $text", text != null && "Android" in text && "Kotlin" in text)
    }

    @Test
    fun aMissingFileGivesNull() = runTest {
        assertNull(recognizer.recognizePdf(Uri.fromFile(File(context.cacheDir, "missing.pdf")).toString()))
    }
}
