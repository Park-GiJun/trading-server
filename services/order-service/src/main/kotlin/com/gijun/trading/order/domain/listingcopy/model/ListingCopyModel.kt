package com.gijun.trading.order.domain.listingcopy.model

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.order.domain.listingcopy.enums.ListingCopyStatus

data class ListingCopyModel(
    val symbol: Symbol,
    val status: ListingCopyStatus,
) {
    fun isTradable(): Boolean = status == ListingCopyStatus.LISTED

    companion object {
        fun listed(symbol: Symbol): ListingCopyModel = ListingCopyModel(symbol = symbol, status = ListingCopyStatus.LISTED)
    }
}
