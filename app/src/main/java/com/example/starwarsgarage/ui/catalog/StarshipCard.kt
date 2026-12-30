package com.example.starwarsgarage.ui.catalog

import androidx.compose.runtime.Composable
import com.example.starwarsgarage.domain.model.Starship

@Composable
fun StarshipCard(
    starship: Starship,
    isFavorite: Boolean,
    onToggleFavourite: () -> Unit,
    onClick: () -> Unit
) {
    if (starship.hasExtendedDetails) {
        StarshipExtendedCard(starship, isFavorite, onToggleFavourite, onClick)
    } else {
        StarshipBasicCard(starship, isFavorite, onToggleFavourite, onClick)
    }
}
