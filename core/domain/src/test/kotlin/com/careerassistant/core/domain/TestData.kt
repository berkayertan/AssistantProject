package com.careerassistant.core.domain

import com.careerassistant.core.domain.model.UserSummary
import java.time.Instant

internal val NOW: Instant = Instant.parse("2026-11-05T10:00:00Z")

internal val testUser = UserSummary("Deniz Kaya", "Android Developer", "Istanbul", 60)
