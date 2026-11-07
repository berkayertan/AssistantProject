package com.careerassistant.core.domain.model

import com.careerassistant.core.testing.TEST_NOW
import com.careerassistant.core.testing.TEST_TODAY
import com.careerassistant.core.testing.testApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class ApplicationRulesTest {

    private val northwind = testApplication(1, company = "Northwind Labs", position = "Senior Android Engineer", location = "Berlin")
    private val fintory = testApplication(2, company = "Fintory", position = "Mobile Engineer", notes = "Ask about Android team", status = ApplicationStatus.Interview)

    @Test
    fun `filter matches every search term in any field, ignoring case`() {
        assertTrue(ApplicationFilter(query = "ANDROID berlin").matches(northwind))
        assertFalse(ApplicationFilter(query = "android berlin").matches(fintory))
        // Notes are searched too.
        assertTrue(ApplicationFilter(query = "android team").matches(fintory))
        assertTrue(ApplicationFilter(query = "   ").matches(northwind))
    }

    @Test
    fun `filter by status combines with search`() {
        val interviews = ApplicationFilter(status = ApplicationStatus.Interview)
        assertFalse(interviews.matches(northwind))
        assertTrue(interviews.matches(fintory))
        assertFalse(interviews.copy(query = "northwind").matches(fintory))
        assertFalse(ApplicationFilter().isActive)
        assertTrue(interviews.isActive)
    }

    @Test
    fun `stats count statuses and applications added since Monday`() {
        // TEST_NOW is Thursday 5 Nov 2026; the week started Monday 2 Nov.
        val clock = Clock.fixed(TEST_NOW, ZoneOffset.UTC)
        val monday = Instant.parse("2026-11-02T00:00:00Z")
        val apps = listOf(
            testApplication(1, status = ApplicationStatus.Applied, createdAt = monday),
            testApplication(2, status = ApplicationStatus.Applied, createdAt = monday - Duration.ofSeconds(1)),
            testApplication(3, status = ApplicationStatus.Offer, createdAt = TEST_NOW),
        )
        val stats = ApplicationStats.from(apps, clock)
        assertEquals(3, stats.total)
        assertEquals(2, stats.countOf(ApplicationStatus.Applied))
        assertEquals(2, stats.addedThisWeek)
        assertEquals(2, stats.inProgress)
    }

    @Test
    fun `week boundary uses the clock's time zone`() {
        // 23:30 on Sunday 1 Nov in UTC is already Monday in Istanbul (UTC+3).
        val sundayNightUtc = Instant.parse("2026-11-01T23:30:00Z")
        val app = testApplication(1, createdAt = sundayNightUtc)
        assertEquals(1, ApplicationStats.from(listOf(app), Clock.fixed(TEST_NOW, ZoneId.of("Europe/Istanbul"))).addedThisWeek)
        assertEquals(0, ApplicationStats.from(listOf(app), Clock.fixed(TEST_NOW, ZoneOffset.UTC)).addedThisWeek)
    }

    @Test
    fun `upcoming interviews skip past dates and rejections, soonest first`() {
        val apps = listOf(
            testApplication(1, interviewDate = TEST_TODAY.plusDays(5)),
            testApplication(2, interviewDate = TEST_TODAY.minusDays(1)),
            testApplication(3, interviewDate = TEST_TODAY),
            testApplication(4, interviewDate = TEST_TODAY.plusDays(1), status = ApplicationStatus.Rejected),
            testApplication(5),
        )
        assertEquals(listOf(3L, 1L), apps.upcomingInterviews(TEST_TODAY).map { it.id })
    }

    @Test
    fun `stats totals and in-progress count`() {
        val stats = ApplicationStats(
            countsByStatus = mapOf(
                ApplicationStatus.Interested to 3,
                ApplicationStatus.Applied to 5,
                ApplicationStatus.Assessment to 2,
                ApplicationStatus.Interview to 2,
                ApplicationStatus.Offer to 1,
                ApplicationStatus.Rejected to 3,
            ),
            addedThisWeek = 0,
        )
        assertEquals(16, stats.total)
        // Interested has not been submitted; offers and rejections are decided.
        assertEquals(9, stats.inProgress)
        assertEquals(0, ApplicationStats.Empty.countOf(ApplicationStatus.Offer))
    }
}
