package com.example.starwarsgarage.ui

import com.example.starwarsgarage.FakeFavoritesRepository
import com.example.starwarsgarage.FakeStarshipRepository
import com.example.starwarsgarage.MainDispatcherRule
import com.example.starwarsgarage.ui.viewmodel.CatalogSyncState
import com.example.starwarsgarage.ui.viewmodel.StarshipsCatalogViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StarshipsCatalogViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val starships = FakeStarshipRepository()
    private val favorites = FakeFavoritesRepository()

    @get:Rule
    val mainDispatcher = MainDispatcherRule(dispatcher)

    @Test
    fun `failed sync can be retried`() = runTest(dispatcher) {
        starships.sync = CompletableDeferred()
        val viewModel = StarshipsCatalogViewModel(starships, favorites)
        runCurrent()
        assertEquals(CatalogSyncState.Syncing, viewModel.syncState.value)

        starships.sync.complete(Result.failure(Exception()))
        runCurrent()
        assertEquals(CatalogSyncState.Failed, viewModel.syncState.value)

        starships.sync = CompletableDeferred(Result.success(Unit))
        viewModel.refresh()
        runCurrent()
        assertEquals(CatalogSyncState.Synced, viewModel.syncState.value)
    }

    @Test
    fun `typing quickly searches once for the last text`() = runTest(dispatcher) {
        val viewModel = StarshipsCatalogViewModel(starships, favorites)
        backgroundScope.launch { viewModel.starships.collect {} }
        advanceTimeBy(301)

        viewModel.onSearchQueryChanged("fal")
        advanceTimeBy(100)
        viewModel.onSearchQueryChanged("falcon")
        advanceTimeBy(301)

        assertEquals(listOf("", "falcon"), starships.queries)
    }
}
