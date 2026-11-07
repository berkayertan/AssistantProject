package com.careerassistant.core.domain.repository

/** Reads text from scanned pages (OCR), on the device. */
interface CvTextRecognizer {
    /** The recognised text of the PDF at [uri], or null if it couldn't be read. */
    suspend fun recognizePdf(uri: String): String?
}

/** Reads the text of a CV document the user picked. */
interface CvDocumentReader {
    /** [uri] is the content URI returned by the system file picker. */
    suspend fun readPdf(uri: String): PdfReadResult
}

sealed interface PdfReadResult {
    data class Text(val text: String, val fileName: String?, val pageCount: Int) : PdfReadResult

    /**
     * The PDF has pages but (almost) no selectable text, which usually means it is a
     * scan or a photo. Reading it would need OCR.
     */
    data class NeedsOcr(val fileName: String?, val pageCount: Int) : PdfReadResult

    data object PasswordProtected : PdfReadResult

    data class TooLarge(val maxMegabytes: Int) : PdfReadResult

    /** Not a PDF, damaged, or the file could not be opened. */
    data object Unreadable : PdfReadResult
}
