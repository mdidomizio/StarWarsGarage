package com.example.starwarsgarage.ui

import android.app.Application
import com.example.starwarsgarage.FakeStarshipRepository
import com.example.starwarsgarage.MainDispatcherRule
import com.example.starwarsgarage.data.local.ShowstopperDataStoreManager
import com.example.starwarsgarage.starship
import com.example.starwarsgarage.ui.viewmodel.HomeViewModel
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

// Uses the real DataStore, so each test first saves today's starship.
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class HomeViewModelTest {

    private val executor = starship("2", "Executor")
    private val starships = FakeStarshipRepository(starship("1", "Millennium Falcon"), executor)
    private val store = ShowstopperDataStoreManager(RuntimeEnvironment.getApplication())

    @get:Rule
    val mainDispatcher = MainDispatcherRule(UnconfinedTestDispatcher())

    @Before
    fun saveTodaysStarship() = runBlocking { store.saveDailyStarship("2") }

    @Test
    fun `starship saved today is shown again`() = runBlocking {
        val state = HomeViewModel(starships, store).loaded()

        assertEquals(executor, state.item)
        assertNull(state.errorMessage)
    }

    @Test
    fun `error can be dismissed or retried`() = runBlocking {
        starships.failure = IOException("offline")
        val viewModel = HomeViewModel(starships, store)
        assertNotNull(viewModel.loaded().errorMessage)

        viewModel.clearStarshipError()
        assertNull(viewModel.starshipState.value.errorMessage)

        starships.failure = null
        viewModel.retryStarship()
        assertEquals(executor, viewModel.loaded().item)
    }

    private suspend fun HomeViewModel.loaded() =
        withTimeout(5_000) { starshipState.first { !it.isLoading } }
}
