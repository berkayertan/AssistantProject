package com.careerassistant.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.careerassistant.core.designsystem.theme.CareerTheme
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.CvFinding
import com.careerassistant.core.domain.model.FindingCode
import com.careerassistant.core.domain.model.FindingSeverity

/** User-facing title of a finding, with its subject or number filled in. */
@Composable
fun findingTitle(finding: CvFinding): String {
    val subject = finding.subject?.takeIf { it.isNotBlank() } ?: stringResource(R.string.core_ui_cv_untitled_entry)
    val value = finding.value ?: 0
    return when (finding.code) {
        FindingCode.MissingName -> stringResource(R.string.core_ui_cv_finding_missing_name)
        FindingCode.MissingEmail -> stringResource(R.string.core_ui_cv_finding_missing_email)
        FindingCode.MissingPhone -> stringResource(R.string.core_ui_cv_finding_missing_phone)
        FindingCode.MissingExperience -> stringResource(R.string.core_ui_cv_finding_missing_experience)
        FindingCode.MissingEducation -> stringResource(R.string.core_ui_cv_finding_missing_education)
        FindingCode.MissingSkills -> stringResource(R.string.core_ui_cv_finding_missing_skills)
        FindingCode.TooShort -> pluralStringResource(R.plurals.core_ui_cv_finding_too_short, value, value)
        FindingCode.TooLong -> pluralStringResource(R.plurals.core_ui_cv_finding_too_long, value, value)
        FindingCode.MissingSummary -> stringResource(R.string.core_ui_cv_finding_missing_summary)
        FindingCode.LongSummary -> pluralStringResource(R.plurals.core_ui_cv_finding_long_summary, value, value)
        FindingCode.MissingDates -> stringResource(R.string.core_ui_cv_finding_missing_dates, subject)
        FindingCode.DenseDescription -> stringResource(R.string.core_ui_cv_finding_dense, subject)
        FindingCode.LowKeywordCoverage -> stringResource(R.string.core_ui_cv_finding_low_keywords, value)
        FindingCode.ShortDescription -> stringResource(R.string.core_ui_cv_finding_short_description, subject)
        FindingCode.NoMetrics -> stringResource(R.string.core_ui_cv_finding_no_metrics, subject)
        FindingCode.WeakOpening -> stringResource(R.string.core_ui_cv_finding_weak_opening, subject)
        FindingCode.FewSkills ->
            if (value == 0) {
                stringResource(R.string.core_ui_cv_finding_no_skills)
            } else {
                pluralStringResource(R.plurals.core_ui_cv_finding_few_skills, value, value)
            }
        FindingCode.SkillsNotForRole -> stringResource(R.string.core_ui_cv_finding_skills_not_for_role)
        FindingCode.Custom -> finding.subject.orEmpty()
    }
}

/** How to fix a finding; null for free-text findings that carry their own wording. */
@Composable
fun findingAdvice(finding: CvFinding): String? = when (finding.code) {
    FindingCode.MissingName -> stringResource(R.string.core_ui_cv_advice_missing_name)
    FindingCode.MissingEmail -> stringResource(R.string.core_ui_cv_advice_missing_email)
    FindingCode.MissingPhone -> stringResource(R.string.core_ui_cv_advice_missing_phone)
    FindingCode.MissingExperience -> stringResource(R.string.core_ui_cv_advice_missing_experience)
    FindingCode.MissingEducation -> stringResource(R.string.core_ui_cv_advice_missing_education)
    FindingCode.MissingSkills -> stringResource(R.string.core_ui_cv_advice_missing_skills)
    FindingCode.TooShort -> stringResource(R.string.core_ui_cv_advice_too_short)
    FindingCode.TooLong -> stringResource(R.string.core_ui_cv_advice_too_long)
    FindingCode.MissingSummary -> stringResource(R.string.core_ui_cv_advice_missing_summary)
    FindingCode.LongSummary -> stringResource(R.string.core_ui_cv_advice_long_summary)
    FindingCode.MissingDates -> stringResource(R.string.core_ui_cv_advice_missing_dates)
    FindingCode.DenseDescription -> stringResource(R.string.core_ui_cv_advice_dense)
    FindingCode.LowKeywordCoverage -> stringResource(R.string.core_ui_cv_advice_low_keywords)
    FindingCode.ShortDescription -> stringResource(R.string.core_ui_cv_advice_short_description)
    FindingCode.NoMetrics -> stringResource(R.string.core_ui_cv_advice_no_metrics)
    FindingCode.WeakOpening -> stringResource(R.string.core_ui_cv_advice_weak_opening)
    FindingCode.FewSkills -> stringResource(R.string.core_ui_cv_advice_few_skills)
    FindingCode.SkillsNotForRole -> stringResource(R.string.core_ui_cv_advice_skills_not_for_role)
    FindingCode.Custom -> null
}

val FindingSeverity.color: Color
    @Composable
    @ReadOnlyComposable
    get() = when (this) {
        FindingSeverity.High -> MaterialTheme.colorScheme.error
        FindingSeverity.Medium -> CareerTheme.extendedColors.warning
        FindingSeverity.Low -> CareerTheme.extendedColors.info
    }

val FindingSeverity.labelRes: Int
    get() = when (this) {
        FindingSeverity.High -> R.string.core_ui_cv_severity_high
        FindingSeverity.Medium -> R.string.core_ui_cv_severity_medium
        FindingSeverity.Low -> R.string.core_ui_cv_severity_low
    }

val AnalysisSource.labelRes: Int
    get() = when (this) {
        AnalysisSource.OnDevice -> R.string.core_ui_analysis_source_on_device
        AnalysisSource.Ai -> R.string.core_ui_analysis_source_ai
        AnalysisSource.DemoAi -> R.string.core_ui_analysis_source_demo_ai
    }
