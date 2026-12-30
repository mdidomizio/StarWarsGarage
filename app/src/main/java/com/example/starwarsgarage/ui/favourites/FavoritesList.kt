package com.example.starwarsgarage.ui.favourites

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.starwarsgarage.domain.model.Starship
import com.example.starwarsgarage.ui.catalog.StarshipCard

@Composable
fun FavoritesList(
    starships: List<Starship>,
    onToggleFavorite: (Starship) -> Unit,
    onStarshipClick: (String) -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(
            items = starships,
            key = { starship -> starship.id }
        ) { starship ->
            StarshipCard(
                starship = starship,
                isFavorite = true,
                onToggleFavourite = { onToggleFavorite(starship) },
                onClick = { onStarshipClick(starship.id) }
            )
        }
    }
}
