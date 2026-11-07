package com.careerassistant.feature.cv.importing

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.careerassistant.core.designsystem.component.ConfirmationDialog
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.domain.usecase.CvImportResult
import com.careerassistant.feature.cv.R
import com.careerassistant.core.designsystem.R as DesignR

/** Why an import did not produce a CV. */
sealed interface ImportFailure {
    data class NeedsOcr(val fileName: String?) : ImportFailure
    data object PasswordProtected : ImportFailure
    data class TooLarge(val maxMegabytes: Int) : ImportFailure
    data object Unreadable : ImportFailure
    data class TooLittleText(val minCharacters: Int) : ImportFailure
}

internal fun CvImportResult.toFailure(): ImportFailure? = when (this) {
    is CvImportResult.Imported -> null
    is CvImportResult.NeedsOcr -> ImportFailure.NeedsOcr(fileName)
    CvImportResult.PasswordProtected -> ImportFailure.PasswordProtected
    is CvImportResult.TooLarge -> ImportFailure.TooLarge(maxMegabytes)
    CvImportResult.Unreadable -> ImportFailure.Unreadable
    is CvImportResult.TooLittleText -> ImportFailure.TooLittleText(minCharacters)
}

/**
 * Explains a failed import. Where pasting the text is a sensible way out (scans and
 * unreadable files), [onPasteInstead] is offered as the main action.
 */
@Composable
internal fun ImportFailureDialog(
    failure: ImportFailure,
    onDismiss: () -> Unit,
    onPasteInstead: (() -> Unit)?,
) {
    val (title, message) = when (failure) {
        is ImportFailure.NeedsOcr -> stringResource(R.string.feature_cv_ocr_title) to stringResource(
            R.string.feature_cv_ocr_message,
            failure.fileName?.let { "\"$it\"" } ?: stringResource(R.string.feature_cv_ocr_this_file),
        )
        ImportFailure.PasswordProtected ->
            stringResource(R.string.feature_cv_password_title) to stringResource(R.string.feature_cv_password_message)
        is ImportFailure.TooLarge ->
            stringResource(R.string.feature_cv_too_large_title) to
                stringResource(R.string.feature_cv_too_large_message, failure.maxMegabytes)
        ImportFailure.Unreadable ->
            stringResource(R.string.feature_cv_unreadable_title) to stringResource(R.string.feature_cv_unreadable_message)
        is ImportFailure.TooLittleText ->
            stringResource(R.string.feature_cv_too_little_text_title) to
                pluralStringResource(R.plurals.feature_cv_too_little_text_message, failure.minCharacters, failure.minCharacters)
    }
    val pasteAction = onPasteInstead?.takeIf { failure is ImportFailure.NeedsOcr || failure == ImportFailure.Unreadable }
    ConfirmationDialog(
        title = title,
        message = message,
        confirmLabel = if (pasteAction != null) {
            stringResource(R.string.feature_cv_paste_text)
        } else {
            stringResource(DesignR.string.core_designsystem_ok)
        },
        onConfirm = pasteAction ?: onDismiss,
        onDismiss = onDismiss,
        icon = CareerIcons.Warning,
    )
}
