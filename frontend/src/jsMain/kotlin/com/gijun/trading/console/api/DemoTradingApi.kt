package com.gijun.trading.console.api

import com.gijun.trading.console.demo.DemoExchange
import com.gijun.trading.console.model.AccountSummary
import com.gijun.trading.console.model.Candle
import com.gijun.trading.console.model.LedgerEntry
import com.gijun.trading.console.model.Order
import com.gijun.trading.console.model.OrderBook
import com.gijun.trading.console.model.PlaceOrderRequest
import com.gijun.trading.console.model.StockSummary
import com.gijun.trading.console.model.Trade
import kotlinx.coroutines.delay
import kotlin.js.Date

class DemoTradingApi(
    private val exchange: DemoExchange,
    private val onChanged: () -> Unit,
) : TradingApi {
    override suspend fun stocks(): List<StockSummary> = read { exchange.stocks() }

    override suspend fun stock(symbol: String): StockSummary = read { exchange.stock(symbol) }

    override suspend fun orderBook(symbol: String): OrderBook = read { exchange.orderBook(symbol) }

    override suspend fun candles(symbol: String): List<Candle> = read { exchange.candles(symbol) }

    override suspend fun trades(symbol: String): List<Trade> = read { exchange.trades(symbol) }

    override suspend fun account(): AccountSummary = read { exchange.account() }

    override suspend fun ledger(): List<LedgerEntry> = read { exchange.ledger() }

    override suspend fun orders(): List<Order> = read { exchange.orders() }

    override suspend fun placeOrder(request: PlaceOrderRequest): Order = write { exchange.placeOrder(request, now()) }

    override suspend fun cancelOrder(orderId: String): Order = write { exchange.cancelOrder(orderId, now()) }

    private suspend fun <T> read(block: () -> T): T {
        delay(READ_LATENCY_MILLIS)
        return block()
    }

    private suspend fun <T> write(block: () -> T): T {
        delay(WRITE_LATENCY_MILLIS)
        val result = block()
        onChanged()
        return result
    }

    private fun now(): Long = Date.now().toLong()

    private companion object {
        const val READ_LATENCY_MILLIS = 40L
        const val WRITE_LATENCY_MILLIS = 250L
    }
}
