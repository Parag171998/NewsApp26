package com.example.newsapp26

import app.cash.turbine.test
import com.example.newsapp26.data.repo.NewsRepository
import com.example.newsapp26.domain.model.NewsCard
import com.example.newsapp26.domain.model.PagedResult
import com.example.newsapp26.domain.model.Section
import com.example.newsapp26.ui.feed.FeedEvent
import com.example.newsapp26.ui.feed.FeedViewModel
import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: NewsRepository = mockk()
    private lateinit var crashlytics: FirebaseCrashlytics

    @Before
    fun setup() {
        mockkStatic(FirebaseCrashlytics::class)
        crashlytics = mockk(relaxed = true)
        every { FirebaseCrashlytics.getInstance() } returns crashlytics
        coEvery { repository.getSections(any()) } returns listOf(
            Section("ransomware_activity", "Ransomware Activity"),
        )
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun search_keepsOnlyLatestQueryResults() = runTest {
        coEvery {
            repository.getNews(any(), any(), any(), eq("alpha"))
        } coAnswers {
            delay(300)
            page("alpha")
        }
        coEvery {
            repository.getNews(any(), any(), any(), eq("beta"))
        } coAnswers {
            delay(50)
            page("beta")
        }
        coEvery {
            repository.getNews(any(), any(), any(), isNull())
        } returns page("initial")

        val vm = FeedViewModel(repository)
        advanceUntilIdle()

        vm.state.test {
            skipItems(1)
            vm.onEvent(FeedEvent.QueryChanged("alpha"))
            advanceTimeBy(400)
            vm.onEvent(FeedEvent.QueryChanged("beta"))
            advanceTimeBy(400)
            advanceUntilIdle()

            var latest = awaitItem()
            while (latest.items.firstOrNull()?.title != "beta") {
                latest = awaitItem()
            }
            assertEquals("beta", latest.items.first().title)
            assertEquals("beta", latest.query)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun page(label: String) = PagedResult(
        items = listOf(
            NewsCard(
                activityKey = label,
                title = label,
                atAGlance = label,
                publishedTs = "2026-10-23T00:00:00Z",
                sectionLabel = "Ransomware Activity",
                readTimeMinutes = 1,
            ),
        ),
        count = 1,
        limit = 20,
        offset = 0,
        hasNext = false,
        hasPrevious = false,
    )
}
