package com.example.starwarsgarage.data.remote.api

import com.example.starwarsgarage.data.remote.StarshipDetails
import retrofit2.http.GET
import retrofit2.http.Path

interface StarshipVehicleDetailsApi {
    @GET("{collection}/{id}")
    suspend fun getStarshipVehicleDetails(
        @Path("collection") collection: String,
        @Path("id") id: Int
    ): StarshipDetails
}
