package com.careerassistant.feature.dashboard

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.careerassistant.core.domain.model.ApplicationStats
import com.careerassistant.core.domain.model.CvCategoryScore
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.CvScoreSummary
import com.careerassistant.core.domain.model.Dashboard
import com.careerassistant.core.domain.model.InterviewProgress
import com.careerassistant.core.domain.model.UserSummary
import com.careerassistant.core.domain.usecase.ObserveDashboardUseCase
import com.careerassistant.core.testing.MainDispatcherRule
import com.careerassistant.core.testing.awaitSettledItem
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class DashboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = Instant.parse("2026-11-05T08:30:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val observeDashboard = mockk<ObserveDashboardUseCase>()

    private val keywords = CvCategoryScore(CvScoreCategory.Keywords, 61)
    private val dashboard = Dashboard(
        user = UserSummary("Deniz Kaya", "Android Developer", "Istanbul", 72),
        cvScore = CvScoreSummary(
            overallScore = 78,
            categories = listOf(CvCategoryScore(CvScoreCategory.AtsCompatibility, 84), keywords),
            analyzedAt = now - Duration.ofDays(3) - Duration.ofHours(5),
        ),
        primaryResumeId = 1,
        applicationStats = ApplicationStats(emptyMap(), 0),
        interviewProgress = InterviewProgress(0, 0, 5, emptyList()),
        recentMatches = emptyList(),
        recommendations = emptyList(),
        isAiDemoMode = true,
    )

    @Test
    fun `emits loading then success with derived presentation values`() = runTest {
        every { observeDashboard() } returns flowOf(dashboard)
        val viewModel = DashboardViewModel(observeDashboard, clock)
        assertEquals(DashboardUiState.Loading, viewModel.uiState.value)

        viewModel.uiState.test {
            val state = awaitSettled() as DashboardUiState.Success
            assertEquals(Greeting.Morning, state.greeting)
            assertEquals(3L, state.cvAnalyzedDaysAgo)
            assertEquals(keywords, state.cvFocusArea)
            assertEquals(dashboard, state.dashboard)
        }
    }

    @Test
    fun `missing cv score yields no analysis age or focus area`() = runTest {
        every { observeDashboard() } returns flowOf(dashboard.copy(cvScore = null))
        val viewModel = DashboardViewModel(observeDashboard, clock)

        viewModel.uiState.test {
            val state = awaitSettled() as DashboardUiState.Success
            assertNull(state.cvAnalyzedDaysAgo)
            assertNull(state.cvFocusArea)
        }
    }

    @Test
    fun `failure shows error and retry reloads`() = runTest {
        every { observeDashboard() } returnsMany listOf(
            flow { throw IOException("offline") },
            flowOf(dashboard),
        )
        val viewModel = DashboardViewModel(observeDashboard, clock)

        viewModel.uiState.test {
            assertEquals(DashboardUiState.Error, awaitSettled())

            viewModel.onAction(DashboardAction.Retry)

            assertEquals(DashboardUiState.Success::class, awaitSettled()::class)
        }
        verify(exactly = 2) { observeDashboard() }
    }

    private suspend fun ReceiveTurbine<DashboardUiState>.awaitSettled() =
        awaitSettledItem { it == DashboardUiState.Loading }
}
