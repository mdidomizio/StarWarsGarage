package com.example.starwarsgarage.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.starwarsgarage.domain.model.GarageError
import com.example.starwarsgarage.domain.model.Starship
import com.example.starwarsgarage.domain.repository.FavoritesRepository
import com.example.starwarsgarage.domain.repository.StarshipRepository
import com.example.starwarsgarage.navigation.AppDestinations.STARSHIP_ID_KEY
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface StarshipPdpUiState {
    data object Loading : StarshipPdpUiState
    data class Success(
        val starship: Starship,
        val isFavorite: Boolean = false
    ) : StarshipPdpUiState

    data class Error(val error: GarageError) : StarshipPdpUiState
}

@HiltViewModel
class StarshipPdpViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: StarshipRepository,
    private val favoritesRepository: FavoritesRepository
) : ViewModel() {
    private val starshipId: String = savedStateHandle.get<String>(STARSHIP_ID_KEY)!!
    private val attempt = MutableStateFlow(0)

    // Each attempt replaces the previous one, so only one favorites collector is ever active.
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<StarshipPdpUiState> = attempt
        .flatMapLatest { loadStarship() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, StarshipPdpUiState.Loading)

    private fun loadStarship(): Flow<StarshipPdpUiState> = flow {
        emit(StarshipPdpUiState.Loading)
        emitAll(combine(
            repository.getStarshipDetailsById(starshipId),
            favoritesRepository.getFavoritesStarshipIds()
        ) { starship, favoriteIds ->
            StarshipPdpUiState.Success(starship, isFavorite = starshipId in favoriteIds)
        })
    }.catch { emit(StarshipPdpUiState.Error(it as? GarageError ?: GarageError.Unknown(it))) }

    fun retry() = attempt.update { it + 1 }

    fun onFavoriteToggled() {
        viewModelScope.launch { favoritesRepository.toggleFavorite(starshipId) }
    }
}
