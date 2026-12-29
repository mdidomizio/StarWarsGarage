package com.example.starwarsgarage.ui

import com.example.starwarsgarage.FakeStarshipOfTheDayRepository
import com.example.starwarsgarage.MainDispatcherRule
import com.example.starwarsgarage.domain.model.GarageError
import com.example.starwarsgarage.starship
import com.example.starwarsgarage.ui.viewmodel.HomeViewModel
import com.example.starwarsgarage.ui.viewmodel.ShowstopperState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val executor = starship("2", "Executor")
    private val daily = FakeStarshipOfTheDayRepository(Result.success(executor))
    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcher = MainDispatcherRule(dispatcher)

    @Test
    fun `overlapping loads ask for one starship`() = runTest(dispatcher) {
        val viewModel = HomeViewModel(daily)
        assertTrue(viewModel.starshipState.value.isLoading)

        viewModel.loadStarshipOfTheDay()
        viewModel.loadStarshipOfTheDay()
        advanceUntilIdle()

        assertEquals(1, daily.calls)
        assertEquals(ShowstopperState(item = executor), viewModel.starshipState.value)
    }

    @Test
    fun `error can be dismissed or retried`() = runTest(dispatcher) {
        daily.result = Result.failure(GarageError.NoConnection())
        val viewModel = HomeViewModel(daily)
        viewModel.loadStarshipOfTheDay()
        advanceUntilIdle()
        assertTrue(viewModel.starshipState.value.error is GarageError.NoConnection)

        viewModel.clearStarshipError()
        assertNull(viewModel.starshipState.value.error)

        daily.result = Result.success(executor)
        viewModel.loadStarshipOfTheDay()
        advanceUntilIdle()
        assertEquals(executor, viewModel.starshipState.value.item)
    }
}
