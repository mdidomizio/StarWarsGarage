package com.example.starwarsgarage.data.repository

import com.example.starwarsgarage.data.Clock
import com.example.starwarsgarage.data.local.DailyStarship
import com.example.starwarsgarage.data.local.ShowstopperDataStoreManager
import com.example.starwarsgarage.data.resultOf
import com.example.starwarsgarage.domain.model.Starship
import com.example.starwarsgarage.domain.repository.StarshipOfTheDayRepository
import com.example.starwarsgarage.domain.repository.StarshipRepository
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class StarshipOfTheDayRepositoryImpl @Inject constructor(
    private val starshipRepository: StarshipRepository,
    private val store: ShowstopperDataStoreManager,
    private val clock: Clock
) : StarshipOfTheDayRepository {

    private val mutex = Mutex()

    override suspend fun getStarshipOfTheDay(): Result<Starship> = mutex.withLock {
        resultOf {
            val today = localDay()
            val savedId = store.getDailyStarship()?.takeIf { it.day == today }?.id
            // Throws when the saved starship cannot be loaded, so that a failure never replaces it.
            // It is only missing here if it no longer exists in the catalog.
            val saved = savedId?.let { starshipRepository.getStarshipsByIds(setOf(it)).first().firstOrNull() }
            saved ?: starshipRepository.getRandomStarship().getOrThrow()
                .also { store.saveDailyStarship(DailyStarship(today, it.id)) }
        }
    }

    // The number of the local date, so that it does not depend on the time zone it was saved in.
    private fun localDay(): Long {
        val now = clock.nowMillis()
        return TimeUnit.MILLISECONDS.toDays(now + TimeZone.getDefault().getOffset(now))
    }
}
