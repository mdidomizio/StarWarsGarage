package com.example.starwarsgarage.ui.pdp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.starwarsgarage.R
import com.example.starwarsgarage.domain.model.Starship
import com.example.starwarsgarage.ui.ErrorScreen
import com.example.starwarsgarage.ui.GarageImage
import com.example.starwarsgarage.ui.GarageTopBar
import com.example.starwarsgarage.ui.LoadingScreen
import com.example.starwarsgarage.ui.messageRes
import com.example.starwarsgarage.ui.viewmodel.StarshipPdpUiState
import com.example.starwarsgarage.ui.viewmodel.StarshipPdpViewModel
import com.example.starwarsgarage.ui.catalog.FavoriteIconButton

@Composable
fun StarshipPdpScreen(
    viewModel: StarshipPdpViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        val success = uiState as? StarshipPdpUiState.Success
        GarageTopBar(
            title = success?.starship?.name.orEmpty(),
            onBack = onBack,
            actions = {
                if (success != null) {
                    FavoriteIconButton(
                        isFavorite = success.isFavorite,
                        onToggleFavourite = viewModel::onFavoriteToggled
                    )
                }
            }
        )

        when (val state = uiState) {
            is StarshipPdpUiState.Loading -> LoadingScreen()

            is StarshipPdpUiState.Error -> ErrorScreen(
                message = stringResource(id = state.error.messageRes()),
                onRetry = viewModel::retry
            )

            is StarshipPdpUiState.Success -> StarshipDetails(state.starship)
        }
    }
}

@Composable
private fun StarshipDetails(starship: Starship) {
    LazyColumn(
        modifier = Modifier.padding(16.dp)
    ) {
        item {
            GarageImage(
                name = starship.name,
                imageUrl = starship.image,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }

        item {
            StarshipExpandableDescriptionBlock(
                label = stringResource(id = R.string.description_label),
                value = starship.description
            )
        }

        if (starship.isPdpLoaded) {
            val properties = listOf(
                R.string.model_label to starship.model,
                R.string.manufacturer_label to starship.manufacturer,
                R.string.cost_label to starship.costInCredits,
                R.string.length_label to starship.length,
                R.string.max_atmosphering_speed_label to starship.maxAtmospheringSpeed,
                R.string.cargo_capacity_label to starship.cargoCapacity,
                R.string.consumables_label to starship.consumables,
                R.string.hyperdrive_rating_label to starship.hyperdriveRating,
                R.string.mglt_label to starship.mglt,
                R.string.starship_class_label to starship.starshipClass,
            )

            item {
                CrewAndPassengersInfo(
                    crew = starship.crew,
                    passengers = starship.passengers,
                )
            }

            items(properties) { (labelRes, value) ->
                StarshipProperty(
                    label = stringResource(id = labelRes),
                    value = value
                )
            }
        }
    }
}
