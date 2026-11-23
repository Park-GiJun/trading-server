package com.gijun.trading.contracts

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.contracts.vo.UserId

object EventIds {
    private const val USER_REGISTERED = "user-registered:"
    private const val LISTING_LISTED = "listing-listed:"
    private const val ORDER_PLACED = "order-placed:"
    private const val HOLD_PLACED = "hold-placed:"
    private const val HOLD_REJECTED = "hold-rejected:"
    private const val ORDER_SUBMITTED = "order-submitted:"
    private const val CANCEL_REQUESTED = "cancel-requested:"
    private const val TRADE_EXECUTED = "trade-executed:"
    private const val ORDER_CANCELLED = "order-cancelled:"
    private const val BOOK_CHANGED = "book-changed:"

    fun userRegistered(userId: UserId): String = USER_REGISTERED + userId.value

    fun listingListed(symbol: Symbol): String = LISTING_LISTED + symbol.value

    fun orderPlaced(orderId: OrderId): String = ORDER_PLACED + orderId.value

    fun holdPlaced(orderId: OrderId): String = HOLD_PLACED + orderId.value

    fun holdRejected(orderId: OrderId): String = HOLD_REJECTED + orderId.value

    fun orderSubmitted(orderId: OrderId): String = ORDER_SUBMITTED + orderId.value

    fun cancelRequested(orderId: OrderId): String = CANCEL_REQUESTED + orderId.value

    fun tradeExecuted(tradeId: TradeId): String = TRADE_EXECUTED + tradeId.value

    fun orderCancelled(orderId: OrderId): String = ORDER_CANCELLED + orderId.value

    fun bookChanged(
        symbol: Symbol,
        sequence: EngineSequence,
    ): String = BOOK_CHANGED + symbol.value + "-" + sequence.value
}
