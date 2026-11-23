package com.gijun.trading.client.core.api

import com.gijun.trading.client.contract.ApiErrorCode
import com.gijun.trading.client.core.model.AccountSummary
import com.gijun.trading.client.core.model.Candle
import com.gijun.trading.client.core.model.LedgerEntry
import com.gijun.trading.client.core.model.Order
import com.gijun.trading.client.core.model.OrderBook
import com.gijun.trading.client.core.model.PlaceOrderRequest
import com.gijun.trading.client.core.model.StockSummary
import com.gijun.trading.client.core.model.Trade

class ApiException(
    val code: String,
    override val message: String,
) : RuntimeException(message) {
    constructor(code: ApiErrorCode, message: String) : this(code.name, message)

    val errorCode: ApiErrorCode? get() = ApiErrorCode.of(code)
}

interface TradingApi {
    suspend fun stocks(): List<StockSummary>

    suspend fun stock(symbol: String): StockSummary

    suspend fun orderBook(symbol: String): OrderBook

    suspend fun candles(symbol: String): List<Candle>

    suspend fun trades(symbol: String): List<Trade>

    suspend fun account(): AccountSummary

    suspend fun ledger(): List<LedgerEntry>

    suspend fun orders(): List<Order>

    suspend fun placeOrder(request: PlaceOrderRequest): Order

    suspend fun cancelOrder(orderId: String): Order
}
