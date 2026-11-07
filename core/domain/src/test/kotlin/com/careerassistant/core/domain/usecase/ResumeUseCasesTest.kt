package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.CvSection
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.FindingCode
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.ResumeField
import com.careerassistant.core.domain.model.SaveResult
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
import com.careerassistant.core.domain.repository.PdfReadResult
import com.careerassistant.core.testing.TEST_NOW
import com.careerassistant.core.testing.repository.FakeAiRepository
import com.careerassistant.core.testing.repository.FakeCvDocumentReader
import com.careerassistant.core.testing.repository.FakeCvTextRecognizer
import com.careerassistant.core.testing.repository.FakeProfileRepository
import com.careerassistant.core.testing.repository.FakeResumeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.ZoneOffset

class ResumeUseCasesTest {

    private val resumes = FakeResumeRepository()
    private val reader = FakeCvDocumentReader()
    private val ocr = FakeCvTextRecognizer()
    private val importCv = ImportCvUseCase(reader, ocr, resumes, Dispatchers.Unconfined)

    private val cvText = """
        Ada Lovelace
        ada@example.com | +44 20 7946 0958

        Experience
        Android Engineer | Analytical Engines Ltd
        Jan 2020 - Present
        • Built the first program for the Analytical Engine, used by 3 teams.

        Skills
        Kotlin, Jetpack Compose, Room
    """.trimIndent()

    @Test
    fun `importing a text PDF stores the parsed CV named after the file`() = runTest {
        reader.result = PdfReadResult.Text(cvText, fileName = "ada-cv.pdf", pageCount = 1)

        val result = importCv.fromPdf("content://cv") as CvImportResult.Imported

        val stored = resumes.resumes.value.single()
        assertEquals(result.resumeId, stored.id)
        assertEquals("ada-cv", stored.title)
        assertEquals("ada-cv.pdf", stored.sourceFileName)
        assertEquals("Ada Lovelace", stored.content.fullName)
        assertEquals(cvText, stored.rawText)
        // The first CV becomes the primary one.
        assertTrue(stored.isPrimary)
        // No summary or education heading in this CV: the user is told to review them.
        assertEquals(setOf(CvSection.Summary, CvSection.Education), result.missingSections)
        assertEquals(listOf("content://cv"), reader.requestedUris)
    }

    @Test
    fun `unreadable PDFs are reported without storing anything`() = runTest {
        reader.result = PdfReadResult.NeedsOcr(fileName = "scan.pdf", pageCount = 2)
        assertEquals(CvImportResult.NeedsOcr("scan.pdf"), importCv.fromPdf("content://scan"))

        reader.result = PdfReadResult.PasswordProtected
        assertEquals(CvImportResult.PasswordProtected, importCv.fromPdf("content://locked"))

        reader.result = PdfReadResult.TooLarge(10)
        assertEquals(CvImportResult.TooLarge(10), importCv.fromPdf("content://big"))

        assertTrue(resumes.resumes.value.isEmpty())
    }

    @Test
    fun `pasted text must be long enough and is titled after the name`() = runTest {
        assertEquals(CvImportResult.TooLittleText(ImportCvUseCase.MIN_TEXT_LENGTH), importCv.fromText("Ada Lovelace"))

        importCv.fromText(cvText)
        val stored = resumes.resumes.value.single()
        assertEquals("Ada Lovelace CV", stored.title)
        assertNull(stored.sourceFileName)
    }

    @Test
    fun `update validates the title and email and trims values`() = runTest {
        val id = resumes.createResume("CV", null, "", ResumeContent())
        val update = UpdateResumeUseCase(resumes)

        assertEquals(
            SaveResult.Invalid(mapOf(ResumeField.Title to FieldError.Required, ResumeField.Email to FieldError.InvalidEmail)),
            update(id, " ", ResumeContent(email = "nope")),
        )

        update(id, " Android CV ", ResumeContent(fullName = " Ada ", skills = listOf(Skill(name = " Kotlin "), Skill(name = " ")), languages = listOf(" English ", "")))
        val stored = resumes.resumes.value.single()
        assertEquals("Android CV", stored.title)
        assertEquals("Ada", stored.content.fullName)
        assertEquals(listOf("Kotlin"), stored.content.skills.map { it.name })
        assertEquals(listOf("English"), stored.content.languages)
    }

    private val ai = FakeAiRepository()
    private val clock = Clock.fixed(TEST_NOW, ZoneOffset.UTC)

    @Test
    fun `analysis merges the AI review into the on-device check and stores it`() = runTest {
        val id = resumes.createResume("CV", null, cvText, ResumeContent(experiences = listOf(WorkExperience(title = "Android Engineer"))))
        val profile = FakeProfileRepository(
            UserProfile.Empty.copy(personalInfo = PersonalInfo(headline = "Developer", preferredPositions = listOf("Kotlin Backend Engineer"))),
        )
        val analyze = AnalyzeCvUseCase(resumes, profile, ai, clock, Dispatchers.Unconfined)

        val outcome = analyze(id)!!
        val analysis = outcome.analysis

        assertNull(outcome.aiError)
        assertEquals("Kotlin Backend Engineer", analysis.targetRole)
        assertEquals("Kotlin Backend Engineer", ai.cvRequests.single().targetRole)
        assertEquals(AnalysisSource.DemoAi, analysis.source)
        assertEquals("A solid CV for a Kotlin Backend Engineer role.", analysis.summary)
        assertEquals(listOf("Clear structure"), analysis.strengths)
        assertTrue(analysis.findings.any { it.code == FindingCode.Custom && it.subject == "Name the frameworks you used." })
        // The rule-based findings are kept next to the AI's suggestions.
        assertEquals(ai.cvRequests.single().onDeviceCheck.findings, analysis.findings.filter { it.code != FindingCode.Custom })
        assertEquals(TEST_NOW, analysis.createdAt)
        assertEquals(analysis, resumes.analyses.value.single())
    }

    @Test
    fun `when the AI fails the on-device check is stored and the error reported`() = runTest {
        val id = resumes.createResume("CV", null, cvText, ResumeContent(experiences = listOf(WorkExperience(title = "Android Engineer"))))
        ai.failWith = AiError.Network
        val analyze = AnalyzeCvUseCase(resumes, FakeProfileRepository(), ai, clock, Dispatchers.Unconfined)

        val outcome = analyze(id)!!

        assertEquals(AiError.Network, outcome.aiError)
        assertEquals(AnalysisSource.OnDevice, outcome.analysis.source)
        assertNull(outcome.analysis.summary)
        assertEquals(outcome.analysis, resumes.analyses.value.single())
    }

    @Test
    fun `without a profile role the latest job title is used`() = runTest {
        val id = resumes.createResume("CV", null, cvText, ResumeContent(experiences = listOf(WorkExperience(title = "Android Engineer"))))
        val analyze = AnalyzeCvUseCase(resumes, FakeProfileRepository(), ai, clock, Dispatchers.Unconfined)

        assertEquals("Android Engineer", analyze(id)!!.analysis.targetRole)
        assertNull(analyze(999))
    }

    @Test
    fun `a scanned PDF is read with OCR, and only fails when OCR finds too little`() = runTest {
        reader.result = PdfReadResult.NeedsOcr("scan.pdf", 2)
        ocr.text = cvText
        val imported = importCv.fromPdf("content://scan") as CvImportResult.Imported
        assertTrue(imported.usedOcr)
        assertEquals("scan", resumes.resumes.value.single().title)

        ocr.text = "blurry"
        assertEquals(CvImportResult.NeedsOcr("scan.pdf"), importCv.fromPdf("content://scan"))
    }
}
