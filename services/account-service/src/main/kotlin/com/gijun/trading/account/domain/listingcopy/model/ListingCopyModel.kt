package com.gijun.trading.account.domain.listingcopy.model

import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Symbol
import java.time.Instant

data class ListingCopyModel(
    val symbol: Symbol,
    val referencePrice: Price,
    val listedAt: Instant,
)
