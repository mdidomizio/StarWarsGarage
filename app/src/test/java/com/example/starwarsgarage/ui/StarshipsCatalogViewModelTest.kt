package com.example.starwarsgarage.ui

import androidx.paging.PagingData
import com.example.starwarsgarage.domain.model.Starship
import com.example.starwarsgarage.domain.repository.FavoritesRepository
import com.example.starwarsgarage.domain.repository.StarshipRepository
import com.example.starwarsgarage.ui.viewmodel.CatalogSyncState
import com.example.starwarsgarage.ui.viewmodel.StarshipsCatalogViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StarshipsCatalogViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val starships = FakeStarshipRepository()
    private val favorites = object : FavoritesRepository {
        override fun getFavoritesStarshipIds(): Flow<Set<String>> = flowOf(emptySet())
        override suspend fun toggleFavorite(starshipId: String) = Unit
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `failed sync can be retried`() = runTest(dispatcher) {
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

    private class FakeStarshipRepository : StarshipRepository {
        var sync = CompletableDeferred<Result<Unit>>()
        val queries = mutableListOf<String>()

        override fun getStarshipsStream(query: String): Flow<PagingData<Starship>> {
            queries += query
            return flowOf(PagingData.empty())
        }

        override suspend fun syncCatalog() = sync.await()
        override suspend fun getStarshipDetailsById(id: String): Result<Starship> = TODO()
        override fun getStarshipsByIds(ids: Set<String>): Flow<List<Starship>> = TODO()
        override suspend fun getRandomStarship(): Result<Starship?> = TODO()
    }
}
