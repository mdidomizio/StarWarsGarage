package com.example.starwarsgarage.domain.model

data class Starship(
    val id: String,
    val name: String?,
    val model: String?,
    val description: String? = null,
    val image: String? = null,
    val manufacturer: String?,
    val costInCredits: String?,
    val length: String?,
    val maxAtmospheringSpeed: String?,
    val crew: String?,
    val passengers: String?,
    val cargoCapacity: String?,
    val consumables: String?,
    val hyperdriveRating: String?,
    val mglt: String?,
    val starshipClass: String?,
    /** Technical data exists for this starship, whether or not it is loaded yet. */
    val hasExtendedDetails: Boolean = false,
    /** The technical data above is loaded. */
    val isPdpLoaded: Boolean = false
)
