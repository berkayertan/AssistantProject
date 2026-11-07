package com.careerassistant.core.domain.usecase

import app.cash.turbine.test
import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.ApplicationField
import com.careerassistant.core.domain.model.ApplicationFilter
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.testing.TEST_NOW
import com.careerassistant.core.testing.TEST_TODAY
import com.careerassistant.core.testing.repository.FakeApplicationRepository
import com.careerassistant.core.testing.testApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.ZoneOffset

class ApplicationUseCasesTest {

    private val clock = Clock.fixed(TEST_NOW, ZoneOffset.UTC)
    private val repository = FakeApplicationRepository()

    @Test
    fun `save rejects missing fields without storing`() = runTest {
        val result = SaveApplicationUseCase(repository)(id = null, details = ApplicationDetails(company = " "))

        assertEquals(
            SaveApplicationResult.Invalid(
                mapOf(ApplicationField.Company to FieldError.Required, ApplicationField.Position to FieldError.Required),
            ),
            result,
        )
        assertTrue(repository.applications.value.isEmpty())
    }

    @Test
    fun `save stores trimmed values and returns the id`() = runTest {
        val result = SaveApplicationUseCase(repository)(
            id = null,
            details = ApplicationDetails(company = " Acme ", position = " Android Lead ", notes = " call back "),
        )

        val saved = repository.applications.value.single()
        assertEquals(SaveApplicationResult.Saved(saved.id), result)
        assertEquals(ApplicationDetails(company = "Acme", position = "Android Lead", notes = "call back"), saved.details)
    }

    @Test
    fun `tracker re-filters when the filter changes while stats cover everything`() = runTest {
        repository.applications.value = listOf(
            testApplication(1, company = "Northwind", status = ApplicationStatus.Applied),
            testApplication(2, company = "Fintory", status = ApplicationStatus.Interview, interviewDate = TEST_TODAY.plusDays(2)),
        )
        val filter = MutableStateFlow(ApplicationFilter())

        ObserveApplicationTrackerUseCase(repository, clock)(filter).test {
            val all = awaitItem()
            assertEquals(2, all.filtered.size)
            assertEquals(2L, all.nextInterview?.id)
            assertTrue(all.hasAnyApplications)

            filter.value = ApplicationFilter(status = ApplicationStatus.Interview)
            val interviews = awaitItem()
            assertEquals(listOf(2L), interviews.filtered.map { it.id })
            assertEquals(2, interviews.stats.total)

            filter.value = ApplicationFilter(query = "nothing matches")
            val none = awaitItem()
            assertTrue(none.filtered.isEmpty())
            assertTrue(none.hasAnyApplications)
        }
    }

    @Test
    fun `tracker reports when nothing is tracked`() = runTest {
        ObserveApplicationTrackerUseCase(repository, clock)(MutableStateFlow(ApplicationFilter())).test {
            assertFalse(awaitItem().hasAnyApplications)
        }
    }
}
