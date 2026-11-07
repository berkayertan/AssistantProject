package com.careerassistant.feature.cv

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.ProfileField
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.ResumeField
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.WorkExperience
import com.careerassistant.core.domain.repository.PdfReadResult
import com.careerassistant.core.domain.usecase.AnalyzeCvUseCase
import com.careerassistant.core.domain.usecase.ImportCvUseCase
import com.careerassistant.core.domain.usecase.ImportSampleCvUseCase
import com.careerassistant.core.domain.usecase.ObserveCvAnalysisUseCase
import com.careerassistant.core.domain.usecase.ObserveResumeUseCase
import com.careerassistant.core.domain.usecase.ObserveResumesUseCase
import com.careerassistant.core.domain.usecase.UpdateResumeUseCase
import com.careerassistant.core.testing.MainDispatcherRule
import com.careerassistant.core.testing.TEST_NOW
import com.careerassistant.core.testing.awaitSettledItem
import com.careerassistant.core.testing.repository.FakeAiRepository
import com.careerassistant.core.testing.repository.FakeCvDocumentReader
import com.careerassistant.core.testing.repository.FakeCvTextRecognizer
import com.careerassistant.core.testing.repository.FakeProfileRepository
import com.careerassistant.core.testing.repository.FakeResumeRepository
import com.careerassistant.core.testing.repository.FakeUserDataRepository
import com.careerassistant.feature.cv.analysis.CvAnalysisAction
import com.careerassistant.feature.cv.analysis.CvAnalysisUiState
import com.careerassistant.feature.cv.analysis.CvAnalysisViewModel
import com.careerassistant.feature.cv.editor.CvEditorAction
import com.careerassistant.feature.cv.editor.CvEditorUiState
import com.careerassistant.feature.cv.editor.CvEditorViewModel
import com.careerassistant.feature.cv.editor.EntrySheet
import com.careerassistant.feature.cv.editor.ListKind
import com.careerassistant.feature.cv.importing.ImportFailure
import com.careerassistant.feature.cv.list.CvListAction
import com.careerassistant.feature.cv.list.CvListUiState
import com.careerassistant.feature.cv.list.CvListViewModel
import com.careerassistant.feature.cv.navigation.ARG_RESUME_ID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.ZoneOffset

class CvViewModelsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val resumes = FakeResumeRepository()
    private val reader = FakeCvDocumentReader()
    private val ocr = FakeCvTextRecognizer()
    private val importCv = ImportCvUseCase(reader, ocr, resumes, Dispatchers.Unconfined)
    private val sampleText = "Ada Lovelace\nada@example.com\n\nSkills\nKotlin, Compose, Room\n" + "Experience ".repeat(30)

    private fun listViewModel() = CvListViewModel(
        ObserveResumesUseCase(resumes),
        importCv,
        ImportSampleCvUseCase(FakeUserDataRepository(sampleCv = sampleText), importCv),
    )

    private fun handle(id: Long) = SavedStateHandle(mapOf(ARG_RESUME_ID to id))

    // ---- List / import ---------------------------------------------------------

    @Test
    fun `importing a PDF opens the new CV and lists it`() = runTest {
        reader.result = PdfReadResult.Text(sampleText, "ada.pdf", 1)
        val viewModel = listViewModel()
        viewModel.uiState.test {
            assertEquals(CvListUiState.Success(emptyList()), awaitSettledItem { it == CvListUiState.Loading })

            viewModel.onAction(CvListAction.ImportPdf("content://ada"))

            val id = resumes.resumes.value.single().id
            assertEquals(id, viewModel.importState.value.importedResumeId)
            assertFalse(viewModel.importState.value.isImporting)
            assertEquals("ada", (awaitItem() as CvListUiState.Success).resumes.single().title)
        }
        viewModel.onAction(CvListAction.ResumeOpened)
        assertNull(viewModel.importState.value.importedResumeId)
    }

    @Test
    fun `a scanned PDF reports that OCR is needed`() {
        reader.result = PdfReadResult.NeedsOcr("scan.pdf", 2)
        val viewModel = listViewModel()

        viewModel.onAction(CvListAction.ImportPdf("content://scan"))

        assertEquals(ImportFailure.NeedsOcr("scan.pdf"), viewModel.importState.value.failure)
        viewModel.onAction(CvListAction.DismissFailure)
        assertNull(viewModel.importState.value.failure)
        assertTrue(resumes.resumes.value.isEmpty())
    }

    @Test
    fun `a storage error during import is reported as unreadable`() {
        reader.result = PdfReadResult.Text(sampleText, "ada.pdf", 1)
        resumes.failWrites = IOException("disk full")
        val viewModel = listViewModel()

        viewModel.onAction(CvListAction.ImportPdf("content://ada"))

        assertEquals(ImportFailure.Unreadable, viewModel.importState.value.failure)
    }

    @Test
    fun `the sample CV can be imported without a file`() {
        val viewModel = listViewModel()
        viewModel.onAction(CvListAction.ImportSample)
        assertEquals("Ada Lovelace", resumes.resumes.value.single().content.fullName)
    }

    // ---- Editor ----------------------------------------------------------------

    private suspend fun storedResume(): Long = resumes.createResume(
        title = "CV",
        sourceFileName = "cv.pdf",
        rawText = sampleText,
        content = ResumeContent(fullName = "Ada", skills = listOf(Skill(name = "Kotlin")), languages = listOf("English")),
    )

    private fun editor(id: Long) = CvEditorViewModel(handle(id), ObserveResumeUseCase(resumes), UpdateResumeUseCase(resumes))

    private val CvEditorViewModel.editing get() = uiState.value as CvEditorUiState.Editing

    @Test
    fun `entries are edited in memory and saved together`() = runTest {
        val id = storedResume()
        val viewModel = editor(id)

        viewModel.onAction(CvEditorAction.OpenExperience(null))
        viewModel.onAction(CvEditorAction.SaveSheet)
        val sheet = viewModel.editing.sheet as EntrySheet.ExperienceEntry
        assertEquals(mapOf(ProfileField.Title to FieldError.Required, ProfileField.Company to FieldError.Required), sheet.errors)

        viewModel.onAction(CvEditorAction.UpdateSheet(sheet.copy(value = WorkExperience(title = "Dev", company = "Acme"))))
        viewModel.onAction(CvEditorAction.SaveSheet)
        viewModel.onAction(CvEditorAction.OpenListItem(ListKind.Certifications))
        viewModel.onAction(CvEditorAction.UpdateSheet(EntrySheet.ListEntry(ListKind.Certifications, " AAD ")))
        viewModel.onAction(CvEditorAction.SaveSheet)
        viewModel.onAction(CvEditorAction.RemoveListItem(ListKind.Languages, 0))

        // Nothing is stored until the CV is saved.
        assertTrue(resumes.resumes.value.single().content.experiences.isEmpty())

        viewModel.onAction(CvEditorAction.Save)

        assertEquals(CvEditorUiState.Finished, viewModel.uiState.value)
        val saved = resumes.resumes.value.single().content
        assertEquals(listOf("Dev"), saved.experiences.map { it.title })
        assertEquals(listOf("AAD"), saved.certifications)
        assertTrue(saved.languages.isEmpty())
    }

    @Test
    fun `duplicate skills and a blank title are rejected`() = runTest {
        val viewModel = editor(storedResume())

        viewModel.onAction(CvEditorAction.OpenSkill)
        viewModel.onAction(CvEditorAction.UpdateSheet(EntrySheet.SkillEntry(Skill(name = "kotlin"))))
        viewModel.onAction(CvEditorAction.SaveSheet)
        assertEquals(mapOf(ProfileField.SkillName to FieldError.Duplicate), viewModel.editing.sheet!!.errors)
        viewModel.onAction(CvEditorAction.DismissSheet)

        viewModel.onAction(CvEditorAction.UpdateTitle(" "))
        viewModel.onAction(CvEditorAction.Save)
        assertEquals(mapOf(ResumeField.Title to FieldError.Required), viewModel.editing.errors)
    }

    @Test
    fun `leaving with unsaved changes asks first`() = runTest {
        val viewModel = editor(storedResume())
        viewModel.onAction(CvEditorAction.UpdateTitle("Changed"))
        viewModel.onAction(CvEditorAction.Close)
        assertTrue(viewModel.editing.confirmDiscard)

        viewModel.onAction(CvEditorAction.ConfirmDiscard)
        assertEquals(CvEditorUiState.Finished, viewModel.uiState.value)
        assertEquals("CV", resumes.resumes.value.single().title)
    }

    @Test
    fun `existing entries can be deleted from their sheet`() = runTest {
        val id = resumes.createResume("CV", null, "", ResumeContent(experiences = listOf(WorkExperience(title = "A", company = "B"))))
        val viewModel = editor(id)
        viewModel.onAction(CvEditorAction.OpenExperience(0))
        viewModel.onAction(CvEditorAction.DeleteSheetEntry)
        assertTrue(viewModel.editing.content.experiences.isEmpty())
        assertNull(viewModel.editing.sheet)
    }

    // ---- Analysis --------------------------------------------------------------

    private val ai = FakeAiRepository()

    private fun analysis(id: Long) = CvAnalysisViewModel(
        handle(id),
        ObserveResumeUseCase(resumes),
        ObserveCvAnalysisUseCase(resumes),
        AnalyzeCvUseCase(resumes, FakeProfileRepository(), ai, Clock.fixed(TEST_NOW, ZoneOffset.UTC), Dispatchers.Unconfined),
    )

    @Test
    fun `opening the check for an unchecked CV runs it once`() = runTest {
        val id = storedResume()
        val viewModel = analysis(id)
        viewModel.uiState.test {
            val ready = awaitSettledItem { it !is CvAnalysisUiState.Ready } as CvAnalysisUiState.Ready
            assertEquals(5, ready.analysis.categoryScores.size)
            assertTrue(ready.analysis.scoreOf(CvScoreCategory.AtsCompatibility)!! < 100)
        }
        assertEquals(1, resumes.analyses.value.size)

        // A second visit shows the stored result instead of re-running.
        analysis(id).uiState.test { awaitSettledItem { it !is CvAnalysisUiState.Ready } }
        assertEquals(1, resumes.analyses.value.size)
    }

    @Test
    fun `rerun stores a new analysis and failures keep the old one`() = runTest {
        val id = storedResume()
        val viewModel = analysis(id)
        viewModel.uiState.test {
            awaitSettledItem { it !is CvAnalysisUiState.Ready }
            viewModel.onAction(CvAnalysisAction.Rerun)
            assertEquals(2, resumes.analyses.value.size)

            resumes.failWrites = IOException("disk full")
            viewModel.onAction(CvAnalysisAction.Rerun)
            val state = awaitSettledItem { !(it is CvAnalysisUiState.Ready && it.rerunFailed) } as CvAnalysisUiState.Ready
            assertTrue(state.rerunFailed)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the AI review is shown, and an AI outage falls back with a notice until it recovers`() = runTest {
        val id = storedResume()
        val viewModel = analysis(id)
        viewModel.uiState.test {
            val first = awaitSettledItem { it !is CvAnalysisUiState.Ready } as CvAnalysisUiState.Ready
            assertEquals(AnalysisSource.DemoAi, first.analysis.source)
            assertNull(first.aiError)

            ai.failWith = AiError.Network
            viewModel.onAction(CvAnalysisAction.Rerun)
            val fallback = awaitSettledItem { !(it is CvAnalysisUiState.Ready && it.aiError != null) } as CvAnalysisUiState.Ready
            assertEquals(AnalysisSource.OnDevice, fallback.analysis.source)
            assertEquals(AiError.Network, fallback.aiError)

            ai.failWith = null
            viewModel.onAction(CvAnalysisAction.Rerun)
            val recovered = awaitSettledItem { !(it is CvAnalysisUiState.Ready && it.analysis.source.isAi && !it.isRerunning) }
                as CvAnalysisUiState.Ready
            assertNull(recovered.aiError)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a missing CV shows not found`() = runTest {
        analysis(404).uiState.test {
            assertEquals(CvAnalysisUiState.NotFound, awaitSettledItem { it == CvAnalysisUiState.Loading })
        }
    }
}
