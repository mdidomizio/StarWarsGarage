package com.example.starwarsgarage.domain.repository

import androidx.paging.PagingData
import com.example.starwarsgarage.domain.model.Starship
import kotlinx.coroutines.flow.Flow

interface StarshipRepository {
    fun getStarshipsStream(query: String): Flow<PagingData<Starship>>
    suspend fun syncCatalog(): Result<Unit>
    /** Emits the starship at once, and again with its technical data if that loads. */
    fun getStarshipDetailsById(id: String): Flow<Starship>
    fun getStarshipsByIds(ids: Set<String>): Flow<List<Starship>>
    suspend fun getRandomStarship(): Result<Starship>
}
