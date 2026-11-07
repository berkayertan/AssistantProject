package com.careerassistant.core.data.ai

import com.careerassistant.core.data.demo.DemoContent
import com.careerassistant.core.domain.cv.CvChecker
import com.careerassistant.core.domain.cv.CvTextParser
import com.careerassistant.core.domain.model.CvReviewRequest
import com.careerassistant.core.domain.model.JobMatchRequest
import com.careerassistant.core.domain.model.Resume
import java.time.Instant

internal object AiTestData {
    val now: Instant = Instant.parse("2026-11-05T10:00:00Z")

    /** The bundled sample CV, parsed the way an import would. */
    val resume = Resume(
        id = 1,
        title = "Sample CV",
        sourceFileName = null,
        rawText = DemoContent.sampleCvText,
        content = CvTextParser.parse(DemoContent.sampleCvText).content,
        isPrimary = true,
        createdAt = now,
        updatedAt = now,
    )

    const val ROLE = "Senior Android Engineer"

    val cvReviewRequest = CvReviewRequest(resume, ROLE, DemoContent.profile, CvChecker.analyze(resume, ROLE, now))

    val jobMatchRequest = JobMatchRequest(resume, DemoContent.sampleJobPosting, DemoContent.profile)
}
