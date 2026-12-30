package com.example.starwarsgarage.ui.favourites

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.starwarsgarage.R
import com.example.starwarsgarage.ui.ErrorScreen
import com.example.starwarsgarage.ui.GarageTopBar
import com.example.starwarsgarage.ui.LoadingScreen
import com.example.starwarsgarage.ui.messageRes
import com.example.starwarsgarage.ui.viewmodel.FavoritesUiState
import com.example.starwarsgarage.ui.viewmodel.FavoritesViewModel

@Composable
fun StarshipsFavoritesScreen(
    viewModel: FavoritesViewModel,
    onStarshipClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        GarageTopBar(title = stringResource(id = R.string.favorites_title))

        when (val state = uiState) {
            is FavoritesUiState.Loading -> LoadingScreen()

            is FavoritesUiState.Success ->
                if (state.favoriteStarship.isEmpty()) {
                    EmptyFavoritesMessage()
                } else {
                    FavoritesList(
                        starships = state.favoriteStarship,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onStarshipClick = onStarshipClick
                    )
                }

            is FavoritesUiState.Error -> ErrorScreen(
                message = stringResource(id = state.error.messageRes()),
                onRetry = viewModel::onRetry
            )
        }
    }
}
