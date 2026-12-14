package com.example.newsapp26

import app.cash.turbine.test
import com.example.newsapp26.data.repo.SubscriptionRepository
import com.example.newsapp26.domain.model.Cadence
import com.example.newsapp26.domain.model.NewsSubscription
import com.example.newsapp26.domain.model.PagedResult
import com.example.newsapp26.domain.model.PatchSubscriptionRequest
import com.example.newsapp26.ui.subs.SubscriptionsListEvent
import com.example.newsapp26.ui.subs.SubscriptionsListViewModel
import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SubscriptionsPauseTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: SubscriptionRepository = mockk()
    private lateinit var crashlytics: FirebaseCrashlytics

    private val sample = NewsSubscription(
        id = "sub-1",
        name = "Alert",
        categories = listOf("incidents_and_breaches"),
        actors = emptyList(),
        ransomwareFamilies = emptyList(),
        products = emptyList(),
        tools = emptyList(),
        techniques = emptyList(),
        vendors = emptyList(),
        targetSectors = emptyList(),
        targetCountries = emptyList(),
        cadence = Cadence.REALTIME,
        cadenceMinute = null,
        cadenceTime = null,
        cadenceDayOfWeek = null,
        cadenceDayOfMonth = null,
        cadenceMonth = null,
        timezone = "UTC",
        nextFireAt = "2026-10-23T18:00:00Z",
        isPaused = false,
        createdAt = "2026-10-23T12:00:00Z",
        updatedAt = "2026-10-23T12:00:00Z",
    )

    @Before
    fun setup() {
        mockkStatic(FirebaseCrashlytics::class)
        crashlytics = mockk(relaxed = true)
        every { FirebaseCrashlytics.getInstance() } returns crashlytics
        coEvery { repository.list(any(), any()) } returns PagedResult(
            items = listOf(sample),
            count = 1,
            limit = 50,
            offset = 0,
            hasNext = false,
            hasPrevious = false,
        )
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun rapidPauseToggles_endOnLatestDesiredState() = runTest {
        coEvery { repository.patch(eq("sub-1"), any()) } coAnswers {
            delay(100)
            val req = secondArg<PatchSubscriptionRequest>()
            sample.copy(isPaused = req.isPaused == true)
        }

        val vm = SubscriptionsListViewModel(repository)
        advanceUntilIdle()

        vm.onEvent(SubscriptionsListEvent.PauseToggled("sub-1", paused = true))
        vm.onEvent(SubscriptionsListEvent.PauseToggled("sub-1", paused = false))
        vm.onEvent(SubscriptionsListEvent.PauseToggled("sub-1", paused = true))
        advanceUntilIdle()

        vm.state.test {
            val state = awaitItem()
            assertTrue(state.items.first().isPaused)
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(atLeast = 1) {
            repository.patch("sub-1", match { it.isPaused == true })
        }
    }

    @Test
    fun pauseFailure_rollsBackWhenStillDesired() = runTest {
        coEvery { repository.patch(eq("sub-1"), any()) } throws IllegalStateException("boom")

        val vm = SubscriptionsListViewModel(repository)
        advanceUntilIdle()

        vm.onEvent(SubscriptionsListEvent.PauseToggled("sub-1", paused = true))
        advanceUntilIdle()

        assertFalse(vm.state.value.items.first().isPaused)
        assertEquals(false, vm.state.value.items.first().isPaused)
    }
}
