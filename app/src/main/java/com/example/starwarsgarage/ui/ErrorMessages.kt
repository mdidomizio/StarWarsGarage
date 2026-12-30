package com.example.starwarsgarage.ui

import androidx.annotation.StringRes
import com.example.starwarsgarage.R
import com.example.starwarsgarage.domain.model.GarageError

@StringRes
fun GarageError.messageRes(): Int = when (this) {
    is GarageError.NoConnection -> R.string.error_no_connection
    is GarageError.NotFound -> R.string.error_starship_not_found
    is GarageError.Unknown -> R.string.error_unknown
}
