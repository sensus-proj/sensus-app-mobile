package com.example.sensus.data.remote.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

@Serializable
data class SavedOfferToggleDto(
    val offerId: String,
    val saved: Boolean
)

interface SavedOffersApiService {
    @GET("api/v1/users/saved-offers")
    suspend fun getSavedOffers(): Response<List<String>>

    @POST("api/v1/users/saved-offers/{offerId}")
    suspend fun toggleSavedOffer(@Path("offerId") offerId: String): Response<SavedOfferToggleDto>
}
