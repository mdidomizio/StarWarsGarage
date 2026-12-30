package com.example.starwarsgarage.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// Data Transfer Object (DTO) design pattern

// BASE_URL_STARSHIP = https://starwars-databank-server.onrender.com/
@JsonClass(generateAdapter = true)
data class StarshipBasic(
    @property:Json(name = "_id") val id: String,
    val name: String,
    val description: String,
    val image: String
)


// BASE_URL_STARSHIP_VEHICLE_DETAILS = https://swapi.info/api/
@JsonClass(generateAdapter = true)
data class StarshipDetails(
    val model: String?,
    val manufacturer: String?,
    @property:Json(name = "cost_in_credits") val costInCredits: String?,
    val length: String?,
    @property:Json(name = "max_atmosphering_speed") val maxAtmospheringSpeed: String?,
    val crew: String?,
    val passengers: String?,
    @property:Json(name = "cargo_capacity") val cargoCapacity: String?,
    val consumables: String?,
    @property:Json(name = "hyperdrive_rating") val hyperdriveRating: String?,
    @property:Json(name = "MGLT") val mglt: String?,
    @property:Json(name = "starship_class") val starshipClass: String?,
    // Records in the "vehicles" collection use this field instead of starship_class.
    @property:Json(name = "vehicle_class") val vehicleClass: String?
)

@JsonClass(generateAdapter = true)
data class StarshipListInfo(
    val next: String?
)

@JsonClass(generateAdapter = true)
data class StarshipResponse(
    val info: StarshipListInfo,
    val data: List<StarshipBasic>
)
