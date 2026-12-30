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
import com.example.starwarsgarage.data.resultOf
import com.example.starwarsgarage.domain.model.GarageError
import com.example.starwarsgarage.domain.model.STARSHIP_ID_MAP
import com.example.starwarsgarage.domain.model.Starship
import com.example.starwarsgarage.domain.repository.StarshipRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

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
        resultOf {
            val starships = fetchCatalog()
            check(starships.isNotEmpty()) { "The catalog source returned no starships" }
            database.withTransaction {
                starshipDao.clearAll()
                starshipDao.insertAll(starships)
            }
        }.onFailure { Timber.e(it, "Catalog sync failed") }
    }

    // The API answers a page past the end with page 1 again, so only a null "next" marks the end.
    private suspend fun fetchCatalog(): List<StarshipItemEntity> {
        val starships = mutableListOf<StarshipItemEntity>()
        for (page in 1..MAX_SYNC_PAGES) {
            val response = starshipApi.getStarships(page = page, limit = SYNC_PAGE_SIZE)
            starships += response.data.map { it.toEntity() }
            if (response.info.next == null) return starships
        }
        error("The catalog did not end after $MAX_SYNC_PAGES pages")
    }

    override fun getStarshipDetailsById(id: String): Flow<Starship> = flow {
        val starship = resultOf {
            starshipDao.getByIds(setOf(id)).first().firstOrNull()?.toStarshipBasic() ?: fetchStarship(id)
        }.getOrThrow()
        emit(starship.toStarship(null))
        // Without technical data the page keeps showing the image and description.
        val record = STARSHIP_ID_MAP[starship.name] ?: return@flow
        resultOf { starshipVehicleDetailsApi.getStarshipVehicleDetails(record.collection, record.id) }
            .onFailure { Timber.e(it, "No technical data for ${starship.name}") }
            .onSuccess { emit(starship.toStarship(it)) }
    }

    private suspend fun fetchStarship(id: String): StarshipBasic {
        val response = starshipApi.getStarshipById(id)
        if (!response.isSuccessful) throw HttpException(response)
        return response.body() ?: throw GarageError.NotFound()
    }

    override fun getStarshipsByIds(ids: Set<String>): Flow<List<Starship>> = flow {
        val saved = starshipDao.getByIds(ids)
        val savedCount = saved.first().size
        if (savedCount < ids.size) {
            // A failure only matters when there is nothing to show; it must not look like an empty list.
            syncCatalog().onFailure { if (savedCount == 0) throw it }
        }
        emitAll(saved.map { items -> items.map { it.toStarshipBasic().toStarship(null) } })
    }

    override suspend fun getRandomStarship(): Result<Starship> = resultOf {
        val starship = starshipDao.getRandom() ?: run {
            syncCatalog().getOrThrow()
            starshipDao.getRandom() ?: throw GarageError.NotFound()
        }
        starship.toStarshipBasic().toStarship(null)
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
    starshipClass = details?.starshipClass ?: details?.vehicleClass,
    pilots = details?.pilots,
    films = details?.films,
    url = details?.url,
    isPdpLoaded = details != null
)
