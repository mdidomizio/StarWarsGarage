package com.example.starwarsgarage.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.starwarsgarage.domain.model.GarageError
import com.example.starwarsgarage.domain.model.Starship
import com.example.starwarsgarage.domain.repository.StarshipOfTheDayRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShowstopperState<T>(
    val item: T? = null,
    val isLoading: Boolean = false,
    val error: GarageError? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val starshipOfTheDayRepository: StarshipOfTheDayRepository
) : ViewModel() {
    private val _starshipState = MutableStateFlow(ShowstopperState<Starship>(isLoading = true))
    val starshipState: StateFlow<ShowstopperState<Starship>> = _starshipState.asStateFlow()

    private var loading: Job? = null

    /** Called by the screen each time it becomes visible, because the day may have changed. */
    fun loadStarshipOfTheDay() {
        if (loading?.isActive == true) return
        loading = viewModelScope.launch {
            // A starship that is already visible stays there while the day is checked.
            _starshipState.update { it.copy(isLoading = it.item == null, error = null) }
            _starshipState.value = starshipOfTheDayRepository.getStarshipOfTheDay().fold(
                onSuccess = { ShowstopperState(item = it) },
                onFailure = { ShowstopperState(error = it as? GarageError ?: GarageError.Unknown(it)) }
            )
        }
    }

    fun clearStarshipError() = _starshipState.update { it.copy(error = null) }
}
