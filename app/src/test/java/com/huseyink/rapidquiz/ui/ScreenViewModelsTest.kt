@file:OptIn(ExperimentalCoroutinesApi::class)

package com.huseyink.rapidquiz.ui

import com.huseyink.rapidquiz.Network
import com.huseyink.rapidquiz.data.ApiError
import com.huseyink.rapidquiz.data.ConfigDto
import com.huseyink.rapidquiz.data.EntryDto
import com.huseyink.rapidquiz.data.FinishDto
import com.huseyink.rapidquiz.data.LeaderboardDto
import com.huseyink.rapidquiz.data.QuizRepository
import com.huseyink.rapidquiz.testing.FakeApiService
import com.huseyink.rapidquiz.testing.MainDispatcherRule
import com.huseyink.rapidquiz.testing.sampleCategories
import com.huseyink.rapidquiz.ui.categories.CategoriesViewModel
import com.huseyink.rapidquiz.ui.components.LoadState
import com.huseyink.rapidquiz.ui.leaderboard.LeaderboardTab
import com.huseyink.rapidquiz.ui.leaderboard.LeaderboardViewModel
import com.huseyink.rapidquiz.ui.navigation.VersionCheckViewModel
import com.huseyink.rapidquiz.util.VersionStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class CategoriesViewModelTest {

    @get:Rule val main = MainDispatcherRule()
    private val api = FakeApiService()
    private val repository = QuizRepository(api, Network.json)

    @Test
    fun loadsCategoriesInServerOrder() = runTest(main.dispatcher) {
        api.onCategories = { sampleCategories }
        val vm = CategoriesViewModel(repository)
        assertEquals(LoadState.Loading, vm.state.value)

        advanceUntilIdle()

        assertEquals(LoadState.Content(sampleCategories), vm.state.value)
    }

    @Test
    fun networkError_thenRetrySucceeds() = runTest(main.dispatcher) {
        api.onCategories = { throw IOException("offline") }
        val vm = CategoriesViewModel(repository)
        advanceUntilIdle()

        val error = vm.state.value as LoadState.Error
        assertEquals(ApiError.NETWORK_ERROR, error.error.code)

        api.onCategories = { sampleCategories }
        vm.load()
        assertEquals(LoadState.Loading, vm.state.value)
        advanceUntilIdle()
        assertEquals(LoadState.Content(sampleCategories), vm.state.value)
    }
}

class LeaderboardViewModelTest {

    @get:Rule val main = MainDispatcherRule()
    private val api = FakeApiService()
    private val repository = QuizRepository(api, Network.json)

    private val row = EntryDto(1, "Mert", 2780, 19, "2026-11-05T18:21:09Z")

    @Test
    fun allTab_byDefault_loadsCategoryAll_andTabs() = runTest(main.dispatcher) {
        api.onCategories = { sampleCategories }
        api.onLeaderboard = { LeaderboardDto(category = null, leaderboard = listOf(row)) }

        val vm = LeaderboardViewModel(repository, initialCategory = null)
        advanceUntilIdle()

        assertEquals(listOf("all"), api.leaderboardCalls)
        assertEquals(LoadState.Content(listOf(row)), vm.state.value.list)
        assertEquals(listOf(LeaderboardTab("yazilim", "Yazılım"), LeaderboardTab("fizik", "Fizik")), vm.state.value.categoryTabs)
    }

    @Test
    fun initialCategory_isSelectedAndRequested() = runTest(main.dispatcher) {
        api.onCategories = { sampleCategories }
        api.onLeaderboard = { LeaderboardDto(category = it, leaderboard = emptyList()) }

        val vm = LeaderboardViewModel(repository, initialCategory = "fizik")
        advanceUntilIdle()

        assertEquals("fizik", vm.state.value.selectedSlug)
        assertEquals(listOf("fizik"), api.leaderboardCalls)
        assertEquals(LoadState.Content(emptyList<EntryDto>()), vm.state.value.list)
    }

    @Test
    fun selectingTab_loadsThatCategory_andAllMapsBack() = runTest(main.dispatcher) {
        api.onCategories = { sampleCategories }
        api.onLeaderboard = { LeaderboardDto(category = it, leaderboard = listOf(row)) }
        val vm = LeaderboardViewModel(repository, initialCategory = null)
        advanceUntilIdle()

        vm.select("yazilim")
        advanceUntilIdle()
        vm.select("yazilim") // same tab again: no request
        vm.select(null)
        advanceUntilIdle()

        assertEquals(listOf("all", "yazilim", "all"), api.leaderboardCalls)
        assertEquals(null, vm.state.value.selectedSlug)
    }

    @Test
    fun fastTabSwitch_showsOnlyLastTab() = runTest(main.dispatcher) {
        api.onCategories = { sampleCategories }
        val slow = CompletableDeferred<LeaderboardDto>()
        api.onLeaderboard = { if (it == "yazilim") slow.await() else LeaderboardDto(it, leaderboard = emptyList()) }
        val vm = LeaderboardViewModel(repository, initialCategory = null)
        advanceUntilIdle()

        vm.select("yazilim")
        advanceUntilIdle() // "yazilim" request hangs
        vm.select("fizik")
        advanceUntilIdle()
        slow.complete(LeaderboardDto("yazilim", leaderboard = listOf(row)))
        advanceUntilIdle()

        assertEquals("fizik", vm.state.value.selectedSlug)
        assertEquals(LoadState.Content(emptyList<EntryDto>()), vm.state.value.list)
    }

    @Test
    fun error_thenRetry_reloadsTabsAndList() = runTest(main.dispatcher) {
        api.onCategories = { throw IOException("offline") }
        api.onLeaderboard = { throw IOException("offline") }
        val vm = LeaderboardViewModel(repository, initialCategory = null)
        advanceUntilIdle()

        assertTrue(vm.state.value.list is LoadState.Error)
        assertTrue(vm.state.value.categoryTabs.isEmpty())

        api.onCategories = { sampleCategories }
        api.onLeaderboard = { LeaderboardDto(null, leaderboard = listOf(row)) }
        vm.retry()
        advanceUntilIdle()

        assertEquals(2, vm.state.value.categoryTabs.size)
        assertEquals(LoadState.Content(listOf(row)), vm.state.value.list)
    }

    @Test
    fun refresh_keepsListVisibleWhileLoading() = runTest(main.dispatcher) {
        api.onCategories = { sampleCategories }
        api.onLeaderboard = { LeaderboardDto(null, leaderboard = listOf(row)) }
        val vm = LeaderboardViewModel(repository, initialCategory = null)
        advanceUntilIdle()

        val gate = CompletableDeferred<Unit>()
        api.onLeaderboard = { gate.await(); LeaderboardDto(null, leaderboard = emptyList()) }
        vm.refresh()
        advanceUntilIdle()

        assertTrue(vm.state.value.refreshing)
        assertEquals(LoadState.Content(listOf(row)), vm.state.value.list)

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(false, vm.state.value.refreshing)
        assertEquals(LoadState.Content(emptyList<EntryDto>()), vm.state.value.list)
    }

    // ---- Opened right after saving a score (mine = true) ----

    private val me = EntryDto(4, "Ayşe", 2410, 17, "2026-12-03T15:07:41.551002Z", isYou = true)
    private val mine = FinishDto(
        rank = 4, inTop10 = true, totalScore = 2410, playerName = "Ayşe", category = "fizik",
        leaderboard = listOf(row, me),
    )

    @Test
    fun mine_usesFinishLeaderboard_withoutRequest() = runTest(main.dispatcher) {
        api.onCategories = { sampleCategories }

        val vm = LeaderboardViewModel(repository, initialCategory = "fizik", mine = mine)
        advanceUntilIdle()

        assertEquals("fizik", vm.state.value.selectedSlug)
        assertEquals(mine, vm.state.value.mine)
        assertEquals(LoadState.Content(listOf(row, me)), vm.state.value.list)
        assertTrue(api.leaderboardCalls.isEmpty())
    }

    @Test
    fun mine_otherTab_usesRequest_andMarksYourRowAgain() = runTest(main.dispatcher) {
        api.onCategories = { sampleCategories }
        val other = EntryDto(5, "Ayşe", 2410, 17, "2026-11-01T10:00:00Z") // same name+score, another game
        api.onLeaderboard = { LeaderboardDto(null, leaderboard = listOf(row, me.copy(rank = 2, isYou = false), other)) }
        val vm = LeaderboardViewModel(repository, initialCategory = "fizik", mine = mine)
        advanceUntilIdle()

        vm.select(null)
        advanceUntilIdle()

        assertEquals(listOf("all"), api.leaderboardCalls)
        val list = (vm.state.value.list as LoadState.Content).data
        assertEquals(listOf(false, true, false), list.map { it.isYou })
    }
}

class VersionCheckViewModelTest {

    @get:Rule val main = MainDispatcherRule()
    private val api = FakeApiService()
    private val repository = QuizRepository(api, Network.json)

    @Test
    fun belowMinimum_requiresUpdate() = runTest(main.dispatcher) {
        api.onConfig = { ConfigDto("1.1.0", "1.2.0", 20, 5000, 500) }
        val vm = VersionCheckViewModel(repository, installedVersion = "1.0.0")
        advanceUntilIdle()
        assertEquals(VersionStatus.UpdateRequired, vm.status.value)
    }

    @Test
    fun belowLatest_noticeShownOnce() = runTest(main.dispatcher) {
        api.onConfig = { ConfigDto("1.0.0", "1.2.0", 20, 5000, 500) }
        val vm = VersionCheckViewModel(repository, installedVersion = "1.0.0")
        advanceUntilIdle()
        assertEquals(VersionStatus.UpdateAvailable, vm.status.value)

        vm.availableNoticeShown()
        assertEquals(VersionStatus.UpToDate, vm.status.value)
    }

    @Test
    fun configFailure_isIgnored() = runTest(main.dispatcher) {
        api.onConfig = { throw IOException("offline") }
        val vm = VersionCheckViewModel(repository, installedVersion = "1.0.0")
        advanceUntilIdle()
        assertEquals(VersionStatus.UpToDate, vm.status.value)
    }
}
