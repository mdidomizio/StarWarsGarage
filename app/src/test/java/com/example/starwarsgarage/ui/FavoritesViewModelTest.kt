package com.example.starwarsgarage.ui

import com.example.starwarsgarage.FakeFavoritesRepository
import com.example.starwarsgarage.FakeStarshipRepository
import com.example.starwarsgarage.MainDispatcherRule
import com.example.starwarsgarage.starship
import com.example.starwarsgarage.ui.viewmodel.FavoritesUiState
import com.example.starwarsgarage.ui.viewmodel.FavoritesViewModel
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val falcon = starship("1", "Millennium Falcon")
    private val executor = starship("2", "Executor")
    private val treadable = starship("3", "treadable")
    private val slaveShip = starship("4", "Zygerrian Slave Ship")
    private val starships = FakeStarshipRepository(falcon, executor, treadable, slaveShip)

    @get:Rule
    val mainDispatcher = MainDispatcherRule(dispatcher)

    @Test
    fun `favorites are sorted by name and ignore case`() = runTest(dispatcher) {
        val viewModel = observed(FakeFavoritesRepository("1", "2", "3", "4"))

        assertEquals(
            FavoritesUiState.Success(listOf(executor, falcon, treadable, slaveShip)),
            viewModel.uiState.value
        )
    }

    @Test
    fun `garage without favorites is empty`() = runTest(dispatcher) {
        val viewModel = observed(FakeFavoritesRepository())

        assertEquals(FavoritesUiState.Success(emptyList()), viewModel.uiState.value)
    }

    @Test
    fun `toggled favorite leaves the garage`() = runTest(dispatcher) {
        val viewModel = observed(FakeFavoritesRepository("1", "2"))

        viewModel.toggleFavorite(falcon)

        assertEquals(FavoritesUiState.Success(listOf(executor)), viewModel.uiState.value)
    }

    @Test
    fun `error can be retried`() = runTest(dispatcher) {
        starships.failure = IOException("offline")
        val viewModel = observed(FakeFavoritesRepository("1"))
        assertTrue(viewModel.uiState.value is FavoritesUiState.Error)

        starships.failure = null
        viewModel.onRetry()

        assertEquals(FavoritesUiState.Success(listOf(falcon)), viewModel.uiState.value)
    }

    private fun TestScope.observed(favorites: FakeFavoritesRepository) =
        FavoritesViewModel(favorites, starships).also { viewModel ->
            backgroundScope.launch { viewModel.uiState.collect {} }
        }
}
