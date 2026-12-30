package com.example.starwarsgarage.domain.model

/** A record on swapi.info. [collection] is "starships" or "vehicles". */
data class SwapiRecord(val collection: String, val id: Int)

private fun starship(id: Int) = SwapiRecord("starships", id)
private fun vehicle(id: Int) = SwapiRecord("vehicles", id)

// key = name from the basic API, value = record on swapi.info
val STARSHIP_ID_MAP = mapOf(
    "Imperial Star Destroyer" to starship(3),
    "Millennium Falcon" to starship(10),
    "Imperial Shuttle" to starship(22),
    // SWAPI has no Resistance models, so these two show the classic X-wing and Y-wing.
    "Resistance X-Wing" to starship(12),
    "Resistance Y-wing starfighter" to starship(11),
    "Y-wing Starfighter" to starship(11),
    "X-wing Starfighter" to starship(12),
    "Slave I" to starship(21),
    "Executor" to starship(15),
    "A-wing Fighter" to starship(28),
    "B-wing Fighter" to starship(29),
    "Republic Cruiser" to starship(31),
    "Naboo N-1 Starfighter" to starship(39),
    "Naboo Royal Starship" to starship(40),
    "Nebulon-B Frigate" to starship(23),
    "Mon Calamari Star Cruiser" to starship(27),
    "GR-75 Medium Transport" to starship(17),
    "Tantive IV" to starship(2),
    "Darth Vader's TIE Fighter" to starship(13),
    "TIE Fighter" to vehicle(8),
    "TIE Interceptor" to vehicle(26),
    "Trade Federation Battleship" to starship(32)
)
