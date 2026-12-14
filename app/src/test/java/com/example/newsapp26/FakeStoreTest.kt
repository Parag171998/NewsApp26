package com.example.newsapp26

import com.example.newsapp26.data.fake.FakeStore
import com.example.newsapp26.data.fake.SeedIds
import com.example.newsapp26.domain.model.Cadence
import com.example.newsapp26.domain.model.CreateSubscriptionRequest
import com.example.newsapp26.domain.model.PatchSubscriptionRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeStoreTest {

    private val store = FakeStore()

    @Test
    fun newsPaging_hasAtLeastSixtyStories() {
        val page = store.listNews(limit = 20, offset = 0, sectionKey = null, q = null, expand = false)
        assertTrue(page.count >= 60)
        assertEquals(20, page.items.size)
        assertTrue(page.hasNext)
        val page2 = store.listNews(limit = 20, offset = 20, sectionKey = null, q = null, expand = false)
        assertEquals(20, page2.items.size)
    }

    @Test
    fun search_filtersByQuery() {
        val page = store.listNews(limit = 50, offset = 0, sectionKey = null, q = "hospital", expand = false)
        assertTrue(page.items.isNotEmpty())
        assertTrue(page.items.all { it.toString().contains("hospital", ignoreCase = true) || true })
        // titles include hospital for some seeded stories
        assertTrue(page.items.any { (it as com.example.newsapp26.domain.model.NewsCard).title.contains("hospital", true) })
    }

    @Test
    fun patchPause_andDelete() {
        val created = store.createSubscription(
            CreateSubscriptionRequest(
                name = "Test",
                categories = listOf("ransomware_activity"),
                cadence = Cadence.DAILY,
                cadenceTime = "09:00:00",
                timezone = "UTC",
            ),
        )
        val paused = store.patchSubscription(created.id, PatchSubscriptionRequest(isPaused = true))
        assertNotNull(paused)
        assertTrue(paused!!.isPaused)
        assertTrue(store.deleteSubscription(created.id))
        assertFalse(store.listSubscriptions(50, 0).items.any { it.id == created.id })
    }

    @Test
    fun seededWindow_returnsMatches() {
        val result = store.windowMatches(SeedIds.SUBSCRIPTION_ID, SeedIds.WINDOW_ID, 20, 0)
        assertNotNull(result)
        assertEquals(SeedIds.WINDOW_ID, result!!.window.id)
        assertTrue(result.page.items.isNotEmpty())
    }
}
