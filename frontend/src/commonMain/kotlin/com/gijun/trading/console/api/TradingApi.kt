package com.gijun.trading.console.api

import com.gijun.trading.console.model.AccountSummary
import com.gijun.trading.console.model.Candle
import com.gijun.trading.console.model.LedgerEntry
import com.gijun.trading.console.model.Order
import com.gijun.trading.console.model.OrderBook
import com.gijun.trading.console.model.PlaceOrderRequest
import com.gijun.trading.console.model.StockSummary
import com.gijun.trading.console.model.Trade

class ApiException(
    val code: String,
    override val message: String,
) : RuntimeException(message)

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
