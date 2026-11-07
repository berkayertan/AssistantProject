package com.careerassistant.feature.cv.paste

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.designsystem.component.CareerTextField
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.PrimaryButton
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.usecase.CvImportResult
import com.careerassistant.core.domain.usecase.ImportCvUseCase
import com.careerassistant.core.ui.sentences
import com.careerassistant.feature.cv.R
import com.careerassistant.feature.cv.importing.ImportFailure
import com.careerassistant.feature.cv.importing.ImportFailureDialog
import com.careerassistant.feature.cv.importing.toFailure
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CvPasteUiState(
    val text: String = "",
    val isImporting: Boolean = false,
    val failure: ImportFailure? = null,
    val importedResumeId: Long? = null,
)

/** Fallback for scanned PDFs and other formats: the user pastes their CV text. */
@HiltViewModel
class CvPasteViewModel @Inject constructor(
    private val importCv: ImportCvUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CvPasteUiState())
    val uiState: StateFlow<CvPasteUiState> = _uiState.asStateFlow()

    fun onTextChange(text: String) = _uiState.update { it.copy(text = text) }

    fun onDismissFailure() = _uiState.update { it.copy(failure = null) }

    fun onImport() {
        val state = _uiState.value
        if (state.isImporting) return
        _uiState.update { it.copy(isImporting = true) }
        viewModelScope.launch {
            val result = importCv.fromText(state.text)
            _uiState.update {
                it.copy(
                    isImporting = false,
                    failure = result.toFailure(),
                    importedResumeId = (result as? CvImportResult.Imported)?.resumeId,
                )
            }
        }
    }
}

@Composable
fun CvPasteScreen(
    onNavigateBack: () -> Unit,
    onImported: (Long) -> Unit,
    viewModel: CvPasteViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.importedResumeId) { state.importedResumeId?.let(onImported) }

    Scaffold(
        topBar = { CareerTopAppBar(title = stringResource(R.string.feature_cv_paste_title), onNavigateBack = onNavigateBack) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Text(
                    text = stringResource(R.string.feature_cv_paste_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CareerTextField(
                    value = state.text,
                    onValueChange = viewModel::onTextChange,
                    label = stringResource(R.string.feature_cv_paste_label),
                    placeholder = stringResource(R.string.feature_cv_paste_placeholder),
                    supportingText = state.text.trim().length.let { pluralStringResource(R.plurals.feature_cv_paste_count, it, it) },
                    singleLine = false,
                    minLines = 12,
                    keyboardOptions = sentences(),
                    modifier = Modifier.testTag(CvPasteTestTags.TEXT),
                )
                PrimaryButton(
                    text = stringResource(R.string.feature_cv_paste_import),
                    onClick = viewModel::onImport,
                    loading = state.isImporting,
                    enabled = state.text.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(CvPasteTestTags.IMPORT),
                )
            }
        }
    }
    state.failure?.let { ImportFailureDialog(failure = it, onDismiss = viewModel::onDismissFailure, onPasteInstead = null) }
}

object CvPasteTestTags {
    const val TEXT = "cv-paste:text"
    const val IMPORT = "cv-paste:import"
}
