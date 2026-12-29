package com.example.starwarsgarage.domain.repository

import com.example.starwarsgarage.domain.model.Starship

interface StarshipOfTheDayRepository {
    suspend fun getStarshipOfTheDay(): Result<Starship>
}
