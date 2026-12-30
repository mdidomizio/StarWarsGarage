package com.example.starwarsgarage

import androidx.paging.PagingData
import com.example.starwarsgarage.domain.model.Starship
import com.example.starwarsgarage.domain.repository.FavoritesRepository
import com.example.starwarsgarage.domain.repository.StarshipOfTheDayRepository
import com.example.starwarsgarage.domain.repository.StarshipRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** Holds [ships]; set [failure] to make every read fail, or [findByIdFailure] for lookups by ID only. */
class FakeStarshipRepository(vararg val ships: Starship) : StarshipRepository {
    var failure: Exception? = null
    var findByIdFailure: Exception? = null
    var sync = CompletableDeferred(Result.success(Unit))
    val withTechnicalData = CompletableDeferred<Starship>()
    val queries = mutableListOf<String>()
    var randomPicks = 0

    override fun getStarshipsStream(query: String): Flow<PagingData<Starship>> {
        queries += query
        return flowOf(PagingData.from(ships.filter { it.name.orEmpty().contains(query, ignoreCase = true) }))
    }

    override suspend fun syncCatalog() = sync.await()

    override fun getStarshipDetailsById(id: String): Flow<Starship> = flow {
        failure?.let { throw it }
        emit(ships.first { it.id == id })
        emit(withTechnicalData.await())
    }

    override fun getStarshipsByIds(ids: Set<String>): Flow<List<Starship>> = flow {
        (failure ?: findByIdFailure)?.let { throw it }
        emit(ships.filter { it.id in ids })
    }

    /** Takes the ships in turn, so that tests can tell the picks apart. */
    override suspend fun getRandomStarship(): Result<Starship> =
        runCatching { failure?.let { throw it }; ships[randomPicks++ % ships.size] }
}

class FakeStarshipOfTheDayRepository(var result: Result<Starship>) : StarshipOfTheDayRepository {
    var calls = 0

    override suspend fun getStarshipOfTheDay(): Result<Starship> {
        calls++
        return result
    }
}

class FakeFavoritesRepository(vararg ids: String) : FavoritesRepository {
    val ids = MutableStateFlow(ids.toSet())

    override fun getFavoritesStarshipIds(): Flow<Set<String>> = ids

    override suspend fun toggleFavorite(starshipId: String) =
        ids.update { if (starshipId in it) it - starshipId else it + starshipId }
}

fun starship(id: String, name: String, model: String? = null) = Starship(
    id = id, name = name, model = model, description = "About $name", manufacturer = null,
    costInCredits = null, length = null, maxAtmospheringSpeed = null, crew = null, passengers = null,
    cargoCapacity = null, consumables = null, hyperdriveRating = null, mglt = null,
    starshipClass = null, pilots = null, films = null, url = null, isPdpLoaded = model != null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(private val dispatcher: TestDispatcher) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
