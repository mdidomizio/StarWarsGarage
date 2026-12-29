package com.example.starwarsgarage.data.repository

import com.example.starwarsgarage.domain.repository.FavoritesRepository
import com.example.starwarsgarage.data.local.dao.FavoriteStarshipDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FavoritesRepositoryImpl @Inject constructor(
    private val favoriteStarshipDao: FavoriteStarshipDao
): FavoritesRepository {

    override fun getFavoritesStarshipIds(): Flow<Set<String>> {
        return favoriteStarshipDao.getFavoriteIds().map { it.toSet() }
    }

    override suspend fun toggleFavorite(starshipId: String) = favoriteStarshipDao.toggle(starshipId)
}
