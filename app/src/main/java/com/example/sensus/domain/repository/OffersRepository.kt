package com.example.sensus.domain.repository

import com.example.sensus.common.AppError
import com.example.sensus.common.Result
import com.example.sensus.domain.model.CreateOfferInput
import com.example.sensus.domain.model.NEARBY_MAX_PAGE_SIZE
import com.example.sensus.domain.model.NearbyOffersQuery
import com.example.sensus.domain.model.OfferLifecycleStatus
import com.example.sensus.domain.model.PagedOffers
import com.example.sensus.domain.model.ProductOffer
import com.example.sensus.domain.model.RepublishOfferInput
import com.example.sensus.domain.model.UpdateOfferInput
import com.example.sensus.domain.model.UploadedMedia
import com.example.sensus.domain.model.UserLocation

private const val NEARBY_MAP_MAX_PAGES = 5

interface NearbyOffersReader {
    suspend fun fetchNearbyOffersPage(query: NearbyOffersQuery): Result<PagedOffers> = Result.Failure(AppError.Network())
}

interface OffersRepository : NearbyOffersReader {
    suspend fun republishOffer(input: RepublishOfferInput): Result<ProductOffer>

    fun getOffers(): List<ProductOffer>
    suspend fun readCachedOffers(): List<ProductOffer> = getOffers()
    fun addOffer(offer: ProductOffer)

    /** Returns all nearby pages up to [NEARBY_MAP_MAX_PAGES] or the offline catalog for map consumers. */
    suspend fun fetchNearbyOffers(latitude: Double, longitude: Double, radiusKm: Double? = null, category: String? = null): Result<List<ProductOffer>> {
        val collected = linkedMapOf<String, ProductOffer>()
        var page: Int? = 1
        while (page != null && page <= NEARBY_MAP_MAX_PAGES) {
            val currentPage = page
            val query = NearbyOffersQuery(UserLocation(latitude, longitude), radiusKm, category, page = currentPage, pageSize = NEARBY_MAX_PAGE_SIZE)
            val result = fetchNearbyOffersPage(query)
            if (result !is Result.Success) {
                return Result.Success(collected.values.toList().ifEmpty { readCachedOffers() })
            }
            result.data.items.forEach { collected[it.id] = it }
            page = result.data.nextPage?.takeIf { it > currentPage }
        }
        return Result.Success(collected.values.toList())
    }

    /** Consulta las ofertas propias del comerciante en `GET /api/v1/merchants/my-offers` (Spec 037). */
    suspend fun fetchMerchantOffers(status: String? = null): Result<List<ProductOffer>> = Result.Failure(AppError.Network())

    /** Actualiza el stock o estado de una oferta del comerciante (`PUT /api/v1/offers/{id}`). */
    suspend fun updateOfferStock(offer: ProductOffer, newStock: Int): Result<ProductOffer> = Result.Success(offer.copy(unitsLeft = newStock))

    /** Edita los campos de una oferta existente (`PUT /api/v1/offers/{id}`, FT-16 / Spec 035). */
    suspend fun updateOffer(input: UpdateOfferInput): Result<ProductOffer> = Result.Failure(com.example.sensus.common.AppError.Generic("No implementado"))

    /** Cambia el ciclo de vida de una oferta (`PUT /api/v1/offers/{id}/status`, FT-16 / Spec 036). */
    suspend fun changeOfferStatus(offerId: String, newStatus: OfferLifecycleStatus): Result<ProductOffer> =
        Result.Failure(com.example.sensus.common.AppError.Generic("No implementado"))

    /** Publica en `POST /api/v1/offers` y guarda en cache local al recibir 201 (FT-15, RF-15-05). */
    suspend fun createOffer(input: CreateOfferInput, media: UploadedMedia?): Result<ProductOffer>
}
