package com.example.starwarsgarage.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import androidx.room.withTransaction
import com.example.starwarsgarage.data.local.StarWarsDatabase
import com.example.starwarsgarage.data.local.entity.StarshipItemEntity
import com.example.starwarsgarage.data.remote.api.StarshipApi
import com.example.starwarsgarage.data.remote.StarshipBasic
import com.example.starwarsgarage.data.remote.StarshipDetails
import com.example.starwarsgarage.data.remote.api.StarshipVehicleDetailsApi
import com.example.starwarsgarage.data.remote.toEntity
import com.example.starwarsgarage.domain.model.Starship
import com.example.starwarsgarage.domain.repository.StarshipRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import com.example.starwarsgarage.domain.model.STARSHIP_ID_MAP

private const val SYNC_PAGE_SIZE = 500
private const val MAX_SYNC_PAGES = 20

@Singleton
class StarshipRepositoryImpl @Inject constructor(
    private val starshipApi: StarshipApi,
    private val starshipVehicleDetailsApi: StarshipVehicleDetailsApi,
    private val database: StarWarsDatabase
) : StarshipRepository {
    private val starshipDao = database.starshipDao()

    private val syncMutex = Mutex()

    override fun getStarshipsStream(query: String): Flow<PagingData<Starship>> =
        Pager(
            config = PagingConfig(pageSize = 20, enablePlaceholders = false),
            pagingSourceFactory = { starshipDao.pagingSource(query) }
        ).flow.map { pagingData ->
            pagingData.map { it.toStarshipBasic().toStarship(null) }
        }

    override suspend fun syncCatalog(): Result<Unit> = syncMutex.withLock {
        try {
            val starships = fetchCatalog()
            check(starships.isNotEmpty()) { "The catalog source returned no starships" }
            database.withTransaction {
                starshipDao.clearAll()
                starshipDao.insertAll(starships)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Catalog sync failed")
            Result.failure(e)
        }
    }

    // The API answers a page past the end with page 1 again, so only a null "next" marks the end.
    private suspend fun fetchCatalog(): List<StarshipItemEntity> {
        val starships = mutableListOf<StarshipItemEntity>()
        for (page in 1..MAX_SYNC_PAGES) {
            val response = starshipApi.getStarships(page = page, limit = SYNC_PAGE_SIZE)
            starships += response.data.map { it.toEntity(page) }
            if (response.info.next == null) return starships
        }
        error("The catalog did not end after $MAX_SYNC_PAGES pages")
    }

    override suspend fun getStarshipDetailsById(id: String): Result<Starship> {
        return try {
            val response = starshipApi.getStarshipById(id)
            if (!response.isSuccessful) throw HttpException(response)
            val baseStarship = response.body() ?: throw NoSuchElementException("Starship not found")

            val vehicleDetailsId = STARSHIP_ID_MAP[baseStarship.name] ?: return Result.success(
                baseStarship.toStarship(null)
            )
            try {
                val vehicleDetails =
                    starshipVehicleDetailsApi.getStarshipVehicleDetailsById(vehicleDetailsId.toString())
                Result.success(baseStarship.toStarship(vehicleDetails))
            } catch (e: Exception) {
                Timber.e(e, "Failed to get vehicle details for starship: ${baseStarship.name}")
                Result.success(baseStarship.toStarship(null))
            }

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getStarshipsByIds(ids: Set<String>): Flow<List<Starship>> =
        flow {
            if (ids.isEmpty()) {
                emit(emptyList())
                return@flow
            }
            val starship = coroutineScope {
                ids.map { id ->
                    async { getStarshipDetailsById(id) }
                }.mapNotNull { deferredResult ->
                    deferredResult.await().getOrNull()
                }
            }
            emit(starship)
        }

    override suspend fun getRandomStarship(): Result<Starship?> {
        return try {
            val randomPage = (1..267).random()
            val response =  starshipApi.getStarships(page = randomPage, limit = 1)
            val starship =  response.data.firstOrNull()?.toStarship(null)
            Result.success(starship)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }
}

private fun StarshipItemEntity.toStarshipBasic() = StarshipBasic(
    id = id,
    name = name,
    description = description,
    image = image
)

private fun StarshipBasic.toStarship(details: StarshipDetails?) = Starship(
    id = id,
    name = name,
    description = description,
    image = image,
    model = details?.model,
    manufacturer = details?.manufacturer,
    costInCredits = details?.costInCredits,
    length = details?.length,
    maxAtmospheringSpeed = details?.maxAtmospheringSpeed,
    crew = details?.crew,
    passengers = details?.passengers,
    cargoCapacity = details?.cargoCapacity,
    consumables = details?.consumables,
    hyperdriveRating = details?.hyperdriveRating,
    mglt = details?.mglt,
    starshipClass = details?.starshipClass,
    pilots = details?.pilots,
    films = details?.films,
    url = details?.url,
    isPdpLoaded = details != null
)
