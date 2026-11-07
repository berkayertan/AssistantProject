package com.careerassistant.feature.applications

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.repository.ApplicationRepository
import com.careerassistant.core.domain.usecase.ObserveApplicationTrackerUseCase
import com.careerassistant.core.testing.MainDispatcherRule
import com.careerassistant.core.testing.TEST_NOW
import com.careerassistant.core.testing.TEST_TODAY
import com.careerassistant.core.testing.awaitSettledItem
import com.careerassistant.core.testing.repository.FakeApplicationRepository
import com.careerassistant.core.testing.testApplication
import com.careerassistant.feature.applications.list.ApplicationsAction
import com.careerassistant.feature.applications.list.ApplicationsUiState
import com.careerassistant.feature.applications.list.ApplicationsViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.ZoneOffset

class ApplicationsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = Clock.fixed(TEST_NOW, ZoneOffset.UTC)
    private val repository = FakeApplicationRepository(
        listOf(
            testApplication(1, company = "Northwind", status = ApplicationStatus.Applied),
            testApplication(2, company = "Fintory", status = ApplicationStatus.Interview, interviewDate = TEST_TODAY.plusDays(3)),
            testApplication(3, company = "Orbitly", status = ApplicationStatus.Rejected),
        ),
    )

    private fun viewModel(repo: ApplicationRepository = repository) =
        ApplicationsViewModel(ObserveApplicationTrackerUseCase(repo, clock), clock)

    @Test
    fun `shows all applications with stats and the next interview`() = runTest {
        viewModel().uiState.test {
            val state = awaitSuccess()
            assertEquals(3, state.applications.size)
            assertEquals(3, state.stats.total)
            assertEquals(2L, state.nextInterview?.id)
            assertEquals(TEST_TODAY, state.today)
        }
    }

    @Test
    fun `status filter and search narrow the list but not the stats`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitSuccess()

            viewModel.onAction(ApplicationsAction.StatusSelected(ApplicationStatus.Rejected))
            assertEquals(listOf("Orbitly"), awaitSuccess().companies())

            viewModel.onAction(ApplicationsAction.StatusSelected(null))
            viewModel.onAction(ApplicationsAction.QueryChanged("fin"))
            val searched = awaitSettledItem { (it as? ApplicationsUiState.Success)?.applications?.size != 1 } as ApplicationsUiState.Success
            assertEquals(listOf("Fintory"), searched.companies())
            assertEquals(3, searched.stats.total)

            viewModel.onAction(ApplicationsAction.ClearFilters)
            assertEquals(3, awaitSuccess().applications.size)
        }
        assertFalse(viewModel.filter.value.isActive)
    }

    @Test
    fun `query is exposed synchronously for the search field`() {
        val viewModel = viewModel()
        viewModel.onAction(ApplicationsAction.QueryChanged("north"))
        assertEquals("north", viewModel.filter.value.query)
    }

    @Test
    fun `new applications appear without reloading`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            assertEquals(3, awaitSuccess().applications.size)
            repository.saveApplication(null, testApplication(0, company = "Acme").details)
            assertEquals("Acme", awaitSuccess().applications.first().details.company)
        }
    }

    @Test
    fun `storage failure shows the error state and retry recovers`() = runTest {
        var fail = true
        val flaky = mockk<ApplicationRepository> {
            every { observeApplications() } answers {
                flow {
                    if (fail) throw IOException("disk") else emit(listOf(testApplication(1)))
                }
            }
        }
        val viewModel = viewModel(flaky)
        viewModel.uiState.test {
            assertEquals(ApplicationsUiState.Error, awaitSettledItem { it == ApplicationsUiState.Loading })
            fail = false
            viewModel.onAction(ApplicationsAction.Retry)
            assertEquals(1, awaitSuccess().applications.size)
        }
    }

    private suspend fun ReceiveTurbine<ApplicationsUiState>.awaitSuccess(): ApplicationsUiState.Success =
        awaitSettledItem { it == ApplicationsUiState.Loading } as ApplicationsUiState.Success

    private fun ApplicationsUiState.Success.companies() = applications.map { it.details.company }
}
