package com.careerassistant.core.data.ai

import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.FindingSeverity

/** Names used for categories in prompts and expected back in answers. */
internal val CvScoreCategory.wireName: String
    get() = when (this) {
        CvScoreCategory.AtsCompatibility -> "ats_compatibility"
        CvScoreCategory.Formatting -> "formatting"
        CvScoreCategory.Keywords -> "keywords"
        CvScoreCategory.ExperiencePresentation -> "experience_presentation"
        CvScoreCategory.SkillsRelevance -> "skills_relevance"
    }

/**
 * Reads a category name the way a model might write it ("ATS compatibility",
 * "experience-presentation", "skills"), or null if it isn't one.
 */
internal fun categoryFromWire(name: String): CvScoreCategory? {
    val key = name.lowercase().filter(Char::isLetter)
    return when {
        key.startsWith("ats") -> CvScoreCategory.AtsCompatibility
        key.startsWith("format") -> CvScoreCategory.Formatting
        key.startsWith("keyword") -> CvScoreCategory.Keywords
        key.startsWith("experience") -> CvScoreCategory.ExperiencePresentation
        key.startsWith("skill") -> CvScoreCategory.SkillsRelevance
        else -> null
    }
}

internal fun severityFromWire(name: String): FindingSeverity = when (name.trim().lowercase()) {
    "high", "critical", "major" -> FindingSeverity.High
    "low", "minor" -> FindingSeverity.Low
    else -> FindingSeverity.Medium
}

internal val FindingSeverity.wireName: String get() = name.lowercase()
