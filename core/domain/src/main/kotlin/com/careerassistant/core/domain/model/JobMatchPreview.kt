package com.careerassistant.core.domain.model

import java.time.Instant

data class JobMatchPreview(
    val id: Long,
    val jobTitle: String,
    val company: String,
    val location: String,
    /** 0-100 alignment between the CV and the job description. */
    val matchScore: Int,
    val analyzedAt: Instant,
)
