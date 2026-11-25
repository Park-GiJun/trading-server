package com.gijun.trading.stock.infrastructure.adapter.inbound.web.listing

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.shared.web.ApiResponse
import com.gijun.trading.stock.application.dto.query.GetListingQuery
import com.gijun.trading.stock.application.port.inbound.GetListingUseCase
import com.gijun.trading.stock.application.port.inbound.GetListingsUseCase
import com.gijun.trading.stock.infrastructure.adapter.inbound.web.listing.dto.ListingResponse
import com.gijun.trading.stock.shared.domain.exception.ListingNotFoundException
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/stocks", version = "1")
class ListingWebAdapter(
    private val getListingsUseCase: GetListingsUseCase,
    private val getListingUseCase: GetListingUseCase,
) {
    @GetMapping
    suspend fun getListings(): ApiResponse<List<ListingResponse>> =
        ApiResponse.ok(getListingsUseCase.getListings().map(ListingResponse::from))

    @GetMapping("/{symbol}")
    suspend fun getListing(
        @PathVariable symbol: String,
    ): ApiResponse<ListingResponse> {
        val result = getListingUseCase.getListing(GetListingQuery(symbolOf(symbol)))
        return ApiResponse.ok(ListingResponse.from(result))
    }

    private fun symbolOf(raw: String): Symbol =
        try {
            Symbol(raw)
        } catch (e: IllegalArgumentException) {
            throw ListingNotFoundException(raw)
        }
}
