package com.gijun.trading.console.model

import kotlinx.serialization.Serializable

enum class Side(
    val label: String,
) {
    BUY("매수"),
    SELL("매도"),
}

enum class OrderStatus(
    val label: String,
) {
    PENDING("접수"),
    OPEN("미체결"),
    PARTIALLY_FILLED("일부 체결"),
    FILLED("체결"),
    CANCEL_REQUESTED("취소 요청"),
    CANCELLED("취소"),
    REJECTED("거절"),
    ;

    val isActive: Boolean get() = this == OPEN || this == PARTIALLY_FILLED
}

enum class LedgerType(
    val label: String,
) {
    GRANT("시드 지급"),
    BUY("매수 체결"),
    SELL("매도 체결"),
}

data class Listing(
    val symbol: String,
    val name: String,
    val tickSize: Long,
    val referencePrice: Long,
    val imagePath: String? = null,
)

data class Quote(
    val lastPrice: Long,
    val dayOpen: Long,
    val dayHigh: Long,
    val dayLow: Long,
    val dayVolume: Long,
)

data class StockSummary(
    val listing: Listing,
    val quote: Quote,
) {
    val change: Long get() = quote.lastPrice - listing.referencePrice

    val changeBasisPoints: Long get() = change * BASIS_POINTS / listing.referencePrice

    private companion object {
        const val BASIS_POINTS = 10_000L
    }
}

data class BookLevel(
    val price: Long,
    val quantity: Long,
    val ownQuantity: Long,
)

data class OrderBook(
    val symbol: String,
    val asks: List<BookLevel>,
    val bids: List<BookLevel>,
) {
    val maxQuantity: Long get() = (asks + bids).maxOfOrNull { it.quantity } ?: 0
}

data class Candle(
    val bucketStart: Long,
    val open: Long,
    val high: Long,
    val low: Long,
    val close: Long,
    val volume: Long,
)

data class Trade(
    val tradeId: String,
    val symbol: String,
    val price: Long,
    val quantity: Long,
    val takerSide: Side,
    val executedAt: Long,
)

@Serializable
data class Order(
    val orderId: String,
    val symbol: String,
    val side: Side,
    val price: Long,
    val quantity: Long,
    val filledQuantity: Long,
    val cancelledQuantity: Long,
    val status: OrderStatus,
    val rejectReason: String?,
    val createdAt: Long,
    val updatedAt: Long,
) {
    val remainingQuantity: Long get() = quantity - filledQuantity - cancelledQuantity
}

data class Account(
    val availableCash: Long,
    val reservedCash: Long,
) {
    val totalCash: Long get() = availableCash + reservedCash
}

@Serializable
data class Holding(
    val symbol: String,
    val availableQuantity: Long,
    val reservedQuantity: Long,
    val costBasis: Long,
) {
    val quantity: Long get() = availableQuantity + reservedQuantity

    val averagePrice: Long get() = if (quantity == 0L) 0 else costBasis / quantity
}

data class AccountSummary(
    val account: Account,
    val holdings: List<Holding>,
)

@Serializable
data class LedgerEntry(
    val sequence: Long,
    val type: LedgerType,
    val symbol: String?,
    val cashDelta: Long,
    val quantityDelta: Long,
    val referenceId: String,
    val occurredAt: Long,
)

data class PlaceOrderRequest(
    val symbol: String,
    val side: Side,
    val price: Long,
    val quantity: Long,
)
