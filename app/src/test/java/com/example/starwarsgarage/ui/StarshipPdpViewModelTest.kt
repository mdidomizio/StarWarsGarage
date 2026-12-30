package com.example.starwarsgarage.ui

import androidx.lifecycle.SavedStateHandle
import com.example.starwarsgarage.FakeFavoritesRepository
import com.example.starwarsgarage.FakeStarshipRepository
import com.example.starwarsgarage.MainDispatcherRule
import com.example.starwarsgarage.starship
import com.example.starwarsgarage.ui.viewmodel.StarshipPdpUiState
import com.example.starwarsgarage.ui.viewmodel.StarshipPdpViewModel
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StarshipPdpViewModelTest {

    private val falcon = starship("1", "Millennium Falcon")
    private val starships = FakeStarshipRepository(falcon)
    private val favorites = FakeFavoritesRepository()

    @get:Rule
    val mainDispatcher = MainDispatcherRule(UnconfinedTestDispatcher())

    @Test
    fun `details follow the favorite state`() {
        val viewModel = viewModel()
        assertEquals(StarshipPdpUiState.Success(falcon, isFavorite = false), viewModel.uiState.value)

        viewModel.onFavoriteToggled()

        assertEquals(StarshipPdpUiState.Success(falcon, isFavorite = true), viewModel.uiState.value)
        assertEquals(setOf("1"), favorites.ids.value)
    }

    @Test
    fun `technical data is added when it arrives`() {
        val viewModel = viewModel()
        viewModel.onFavoriteToggled()
        assertEquals(StarshipPdpUiState.Success(falcon, isFavorite = true), viewModel.uiState.value)

        val detailed = starship("1", "Millennium Falcon", model = "YT-1300")
        starships.withTechnicalData.complete(detailed)

        assertEquals(StarshipPdpUiState.Success(detailed, isFavorite = true), viewModel.uiState.value)
    }

    @Test
    fun `error can be retried`() {
        starships.failure = IOException("offline")
        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value is StarshipPdpUiState.Error)

        starships.failure = null
        viewModel.retry()
        viewModel.retry()

        assertEquals(StarshipPdpUiState.Success(falcon, isFavorite = false), viewModel.uiState.value)
        assertEquals(1, favorites.ids.subscriptionCount.value)
    }

    private fun viewModel() =
        StarshipPdpViewModel(SavedStateHandle(mapOf("starshipId" to "1")), starships, favorites)
}
