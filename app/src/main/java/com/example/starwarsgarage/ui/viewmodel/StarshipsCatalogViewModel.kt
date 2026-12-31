package com.example.starwarsgarage.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import androidx.paging.map
import com.example.starwarsgarage.domain.model.Starship
import com.example.starwarsgarage.domain.repository.FavoritesRepository
import com.example.starwarsgarage.domain.repository.StarshipRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class CatalogSyncState { Syncing, Synced, Failed }

/** [query] is the search that found the starship, so that the screen knows when new results arrive. */
data class CatalogItem(val starship: Starship, val query: String)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class StarshipsCatalogViewModel @Inject constructor(
    private val starshipRepository: StarshipRepository,
    private val favoritesRepository: FavoritesRepository
): ViewModel() {

    data class CatalogUiState(
        val favoriteIds: Set<String> = emptySet()
    )
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery
    val starships = _searchQuery
        .debounce(300)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            starshipRepository.getStarshipsStream(query)
                .map { starships -> starships.map { CatalogItem(it, query) } }
        }
        .cachedIn(viewModelScope)

    private val _syncState = MutableStateFlow(CatalogSyncState.Syncing)
    val syncState: StateFlow<CatalogSyncState> = _syncState

    val uiState: StateFlow<CatalogUiState> =
        favoritesRepository.getFavoritesStarshipIds()
            .catch { exception ->
                emit(emptySet())
            }
            .map { ids -> CatalogUiState(favoriteIds = ids) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CatalogUiState()
            )

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _syncState.value = CatalogSyncState.Syncing
            _syncState.value =
                if (starshipRepository.syncCatalog().isSuccess) CatalogSyncState.Synced
                else CatalogSyncState.Failed
        }
    }

    fun onFavoriteToggled(starship: Starship) {
        viewModelScope.launch {
            favoritesRepository.toggleFavorite(starship.id)
        }
    }

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
    }
}