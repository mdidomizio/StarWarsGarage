package com.example.starwarsgarage.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.starwarsgarage.FakeStarshipRepository
import com.example.starwarsgarage.data.local.DailyStarship
import com.example.starwarsgarage.data.local.ShowstopperDataStoreManager
import com.example.starwarsgarage.data.repository.StarshipOfTheDayRepositoryImpl
import com.example.starwarsgarage.domain.model.GarageError
import com.example.starwarsgarage.starship
import java.util.Calendar
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StarshipOfTheDayRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val store by lazy {
        ShowstopperDataStoreManager(
            PreferenceDataStoreFactory.create { folder.root.resolve("daily.preferences_pb") }
        )
    }
    private val starships = FakeStarshipRepository(starship("1", "Millennium Falcon"), starship("2", "Executor"))
    private var now = at(day = 10, hour = 9)
    private val repository by lazy { StarshipOfTheDayRepositoryImpl(starships, store) { now } }

    @Test
    fun `first open chooses exactly one starship`() = runBlocking {
        val shown = List(2) { async { today() } }.awaitAll()

        assertEquals(listOf("1", "1"), shown)
        assertEquals(1, starships.randomPicks)
    }

    @Test
    fun `starship stays until midnight and then changes`() = runBlocking {
        assertEquals("1", today())

        now = at(day = 10, hour = 23)
        assertEquals("1", today())

        now = at(day = 11, hour = 0)
        assertEquals("2", today())
    }

    @Test
    fun `failure on the same day keeps the choice`() = runBlocking {
        assertEquals("1", today())

        // A random pick would still work here, but must not be used.
        starships.findByIdFailure = GarageError.NoConnection()
        assertTrue(repository.getStarshipOfTheDay().exceptionOrNull() is GarageError.NoConnection)

        starships.findByIdFailure = null
        assertEquals("1", today())
        assertEquals(1, starships.randomPicks)
    }

    @Test
    fun `nothing is saved when the first load fails`() = runBlocking {
        starships.failure = GarageError.NoConnection()

        assertTrue(repository.getStarshipOfTheDay().isFailure)

        assertNull(store.getDailyStarship())
    }

    @Test
    fun `starship that left the catalog is replaced`() = runBlocking {
        store.saveDailyStarship(DailyStarship(day = at(day = 10, hour = 0), id = "gone"))

        assertEquals("1", today())
    }

    private suspend fun today() = repository.getStarshipOfTheDay().getOrThrow().id

    private fun at(day: Int, hour: Int): Long = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.DECEMBER, day, hour, 0)
    }.timeInMillis
}
