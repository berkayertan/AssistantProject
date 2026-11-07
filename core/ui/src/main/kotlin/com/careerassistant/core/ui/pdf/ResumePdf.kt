package com.careerassistant.core.ui.pdf

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.careerassistant.core.designsystem.util.formatMonthYear
import com.careerassistant.core.domain.model.Resume
import com.careerassistant.core.ui.R
import java.time.LocalDate

/** Section titles of an exported CV, in the app's language. */
class ResumePdfLabels(
    val summary: String,
    val experience: String,
    val education: String,
    val skills: String,
    val projects: String,
    val certifications: String,
    val languages: String,
    val present: String,
)

@Composable
fun resumePdfLabels() = ResumePdfLabels(
    summary = stringResource(R.string.core_ui_pdf_summary),
    experience = stringResource(R.string.core_ui_pdf_experience),
    education = stringResource(R.string.core_ui_pdf_education),
    skills = stringResource(R.string.core_ui_pdf_skills),
    projects = stringResource(R.string.core_ui_pdf_projects),
    certifications = stringResource(R.string.core_ui_pdf_certifications),
    languages = stringResource(R.string.core_ui_pdf_languages),
    present = stringResource(R.string.core_ui_pdf_present),
)

/** A clean, single-column, ATS-friendly CV built from the (edited) structured fields. */
fun resumePdfContent(resume: Resume, labels: ResumePdfLabels): PdfContent {
    val c = resume.content
    return PdfContent(
        buildList {
            add(PdfContent.Block.Title(c.fullName.ifBlank { resume.title }))
            listOf(c.email, c.phone).filter { it.isNotBlank() }.takeIf { it.isNotEmpty() }?.let {
                add(PdfContent.Block.Subtitle(it.joinToString("  ·  ")))
            }
            if (c.summary.isNotBlank()) {
                add(PdfContent.Block.Heading(labels.summary))
                add(PdfContent.Block.Paragraph(c.summary))
            }
            if (c.experiences.isNotEmpty()) {
                add(PdfContent.Block.Heading(labels.experience))
                c.experiences.forEach { job ->
                    add(PdfContent.Block.Strong(listOf(job.title, job.company).filter { it.isNotBlank() }.joinToString(" · ")))
                    period(job.startDate, job.endDate, job.isCurrent, labels.present, job.location)?.let { add(PdfContent.Block.Note(it)) }
                    job.description.lines().map { it.trim().trimStart('-', '•', '*').trim() }.filter { it.isNotEmpty() }
                        .forEach { add(PdfContent.Block.Bullet(it)) }
                }
            }
            if (c.education.isNotEmpty()) {
                add(PdfContent.Block.Heading(labels.education))
                c.education.forEach { edu ->
                    add(PdfContent.Block.Strong(listOf(edu.degree, edu.fieldOfStudy).filter { it.isNotBlank() }.joinToString(", ").ifBlank { edu.institution }))
                    val details = listOfNotNull(
                        edu.institution.takeIf { it.isNotBlank() && (edu.degree.isNotBlank() || edu.fieldOfStudy.isNotBlank()) },
                        period(edu.startDate, edu.endDate, false, labels.present, ""),
                    )
                    if (details.isNotEmpty()) add(PdfContent.Block.Note(details.joinToString("  ·  ")))
                }
            }
            if (c.skills.isNotEmpty()) {
                add(PdfContent.Block.Heading(labels.skills))
                add(PdfContent.Block.Paragraph(c.skills.joinToString(", ") { it.name }))
            }
            listOf(labels.projects to c.projects, labels.certifications to c.certifications).forEach { (title, items) ->
                if (items.isNotEmpty()) {
                    add(PdfContent.Block.Heading(title))
                    items.forEach { add(PdfContent.Block.Bullet(it)) }
                }
            }
            if (c.languages.isNotEmpty()) {
                add(PdfContent.Block.Heading(labels.languages))
                add(PdfContent.Block.Paragraph(c.languages.joinToString(", ")))
            }
        },
    )
}

/** A cover letter: paragraphs separated by blank lines. */
fun letterPdfContent(text: String): PdfContent = PdfContent(
    text.trim().split(Regex("\\n\\s*\\n")).map { PdfContent.Block.Paragraph(it.trim()) },
)

private fun period(start: LocalDate?, end: LocalDate?, current: Boolean, present: String, location: String): String? {
    val dates = when {
        start == null && end == null -> null
        start == null -> formatMonthYear(end!!)
        else -> "${formatMonthYear(start)} – ${if (current || end == null) present else formatMonthYear(end)}"
    }
    return listOfNotNull(dates, location.takeIf { it.isNotBlank() }).joinToString("  ·  ").ifBlank { null }
}
