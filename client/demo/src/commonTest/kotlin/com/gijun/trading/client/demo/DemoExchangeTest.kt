package com.gijun.trading.client.demo

import com.gijun.trading.client.contract.HoldRejectReason
import com.gijun.trading.client.contract.OrderStatus
import com.gijun.trading.client.contract.Side
import com.gijun.trading.client.core.api.ApiException
import com.gijun.trading.client.core.model.PlaceOrderRequest
import com.gijun.trading.client.core.model.isActive
import com.gijun.trading.client.demo.DemoExchange
import com.gijun.trading.client.demo.DemoListings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DemoExchangeTest {
    private val startAt = 1_795_000_000_000L
    private val symbol = "MOON"

    private fun exchange(): DemoExchange = DemoExchange(seed = 7, startAt = startAt)

    private fun DemoExchange.reservedCashOfActiveBuys(): Long =
        orders().filter { it.status.isActive && it.side == Side.BUY }.sumOf { it.price * it.remainingQuantity }

    private fun DemoExchange.reservedQuantityOfActiveSells(symbol: String): Long =
        orders().filter { it.status.isActive && it.side == Side.SELL && it.symbol == symbol }.sumOf { it.remainingQuantity }

    @Test
    fun 시작하면_시드_현금과_종목마다_시작_주식이_있다() {
        val account = exchange().account()

        assertEquals(DemoExchange.GRANT_CASH, account.account.availableCash)
        assertEquals(0, account.account.reservedCash)
        assertEquals(DemoListings.ALL.size, account.holdings.size)
        account.holdings.forEach { holding ->
            val listing = DemoListings.ALL.first { it.symbol == holding.symbol }
            assertEquals(DemoExchange.GRANT_QUANTITY, holding.availableQuantity)
            assertEquals(listing.referencePrice * DemoExchange.GRANT_QUANTITY, holding.costBasis)
            assertEquals(listing.referencePrice, holding.averagePrice)
        }
    }

    @Test
    fun 같은_seed면_같은_시세가_나온다() {
        val first = exchange()
        val second = exchange()
        repeat(20) {
            first.tick(startAt + it * 1_000L)
            second.tick(startAt + it * 1_000L)
        }

        assertEquals(first.stocks(), second.stocks())
        assertEquals(first.candles(symbol), second.candles(symbol))
    }

    @Test
    fun 가격은_언제나_호가_단위의_배수이고_0보다_크다() {
        val exchange = exchange()
        repeat(200) { exchange.tick(startAt + it * 1_000L) }

        exchange.stocks().forEach { stock ->
            assertTrue(stock.quote.lastPrice > 0)
            assertEquals(0, stock.quote.lastPrice % stock.listing.tickSize)
            assertTrue(stock.quote.dayLow <= stock.quote.lastPrice && stock.quote.lastPrice <= stock.quote.dayHigh)
        }
    }

    @Test
    fun 호가보다_낮은_매수는_호가창에_남고_주문_금액만큼_현금이_묶인다() {
        val exchange = exchange()
        val bestBid = exchange.orderBook(symbol).bids.first().price
        val price = bestBid - 100 * 5

        val order = exchange.placeOrder(PlaceOrderRequest(symbol, Side.BUY, price, 10), startAt)

        assertEquals(OrderStatus.OPEN, order.status)
        assertEquals(price * 10, exchange.account().account.reservedCash)
        assertEquals(DemoExchange.GRANT_CASH - price * 10, exchange.account().account.availableCash)
        assertEquals(10, exchange.orderBook(symbol).bids.first { it.price == price }.ownQuantity)
    }

    @Test
    fun 매도_호가를_넘는_매수는_호가의_가격으로_체결되고_차액을_돌려받는다() {
        val exchange = exchange()
        val asks = exchange.orderBook(symbol).asks
        val best = asks.first()
        val limit = best.price + 100 * 3
        val quantity = minOf(best.quantity, 5)

        val order = exchange.placeOrder(PlaceOrderRequest(symbol, Side.BUY, limit, quantity), startAt)

        assertEquals(OrderStatus.FILLED, order.status)
        val account = exchange.account()
        assertEquals(0, account.account.reservedCash)
        assertEquals(DemoExchange.GRANT_CASH - best.price * quantity, account.account.availableCash)
        val holding = account.holdings.first { it.symbol == symbol }
        assertEquals(DemoExchange.GRANT_QUANTITY + quantity, holding.quantity)
        assertEquals(72_300 * DemoExchange.GRANT_QUANTITY + best.price * quantity, holding.costBasis)
    }

    @Test
    fun 매수_호가_이하의_매도는_체결되고_원가는_비례로_빠진다() {
        val exchange = exchange()
        val best = exchange.orderBook(symbol).bids.first()
        val quantity = minOf(best.quantity, 4)

        val order = exchange.placeOrder(PlaceOrderRequest(symbol, Side.SELL, best.price, quantity), startAt)

        assertEquals(OrderStatus.FILLED, order.status)
        val account = exchange.account()
        assertEquals(DemoExchange.GRANT_CASH + best.price * quantity, account.account.availableCash)
        val holding = account.holdings.first { it.symbol == symbol }
        assertEquals(DemoExchange.GRANT_QUANTITY - quantity, holding.quantity)
        assertEquals(0, holding.reservedQuantity)
        assertEquals(72_300 * (DemoExchange.GRANT_QUANTITY - quantity), holding.costBasis)
    }

    @Test
    fun 전부_팔면_원가가_정확히_0이_되고_보유_목록에서_빠진다() {
        val exchange = exchange()
        val order = exchange.placeOrder(PlaceOrderRequest(symbol, Side.SELL, 100, DemoExchange.GRANT_QUANTITY), startAt)
        var now = startAt
        while (exchange.orders().first { it.orderId == order.orderId }.status.isActive) {
            now += 1_000L
            exchange.tick(now)
        }

        assertEquals(OrderStatus.FILLED, exchange.orders().first { it.orderId == order.orderId }.status)
        assertTrue(exchange.account().holdings.none { it.symbol == symbol })
    }

    @Test
    fun 잔고를_넘는_매수와_보유를_넘는_매도는_거절되고_아무것도_묶이지_않는다() {
        val exchange = exchange()

        val buy = exchange.placeOrder(PlaceOrderRequest("DKBI", Side.BUY, 312_000, 1_000), startAt)
        val sell = exchange.placeOrder(PlaceOrderRequest(symbol, Side.SELL, 72_300, DemoExchange.GRANT_QUANTITY + 1), startAt)

        assertEquals(OrderStatus.REJECTED, buy.status)
        assertEquals(HoldRejectReason.INSUFFICIENT_CASH.name, buy.rejectReason)
        assertEquals(OrderStatus.REJECTED, sell.status)
        assertEquals(HoldRejectReason.INSUFFICIENT_QUANTITY.name, sell.rejectReason)
        assertEquals(DemoExchange.GRANT_CASH, exchange.account().account.availableCash)
        assertEquals(0, exchange.account().account.reservedCash)
    }

    @Test
    fun 호가_단위가_아닌_가격과_0_이하_수량은_주문이_만들어지지_않는다() {
        val exchange = exchange()

        assertFailsWith<ApiException> { exchange.placeOrder(PlaceOrderRequest(symbol, Side.BUY, 72_350, 1), startAt) }
        assertFailsWith<ApiException> { exchange.placeOrder(PlaceOrderRequest(symbol, Side.BUY, 72_300, 0), startAt) }
        assertFailsWith<ApiException> { exchange.placeOrder(PlaceOrderRequest("NONE", Side.BUY, 100, 1), startAt) }
        assertEquals(0, exchange.orders().size)
    }

    @Test
    fun 취소하면_남은_수량만큼_풀리고_끝난_주문은_다시_취소할_수_없다() {
        val exchange = exchange()
        val price = exchange.orderBook(symbol).bids.last().price - 100 * 20
        val order = exchange.placeOrder(PlaceOrderRequest(symbol, Side.BUY, price, 10), startAt)

        val cancelled = exchange.cancelOrder(order.orderId, startAt + 1)

        assertEquals(OrderStatus.CANCELLED, cancelled.status)
        assertEquals(10, cancelled.cancelledQuantity)
        assertEquals(0, cancelled.remainingQuantity)
        assertEquals(DemoExchange.GRANT_CASH, exchange.account().account.availableCash)
        assertEquals(0, exchange.account().account.reservedCash)
        assertFailsWith<ApiException> { exchange.cancelOrder(order.orderId, startAt + 2) }
    }

    @Test
    fun 주문과_시세가_섞여도_묶인_현금과_수량은_미체결_주문의_합과_같다() {
        val exchange = exchange()
        var now = startAt
        repeat(60) { round ->
            now += 1_000L
            exchange.tick(now)
            val stock = exchange.stock(symbol)
            val tick = stock.listing.tickSize
            val side = if (round % 2 == 0) Side.BUY else Side.SELL
            val offset = (round % 5 - 2) * tick
            val price = (stock.quote.lastPrice + offset).coerceAtLeast(tick)
            exchange.placeOrder(PlaceOrderRequest(symbol, side, price, 1L + round % 7), now)
            if (round % 6 == 5) {
                exchange.orders().firstOrNull { it.status.isActive }?.let { exchange.cancelOrder(it.orderId, now) }
            }

            val account = exchange.account()
            assertTrue(account.account.availableCash >= 0)
            assertEquals(exchange.reservedCashOfActiveBuys(), account.account.reservedCash)
            val holding = account.holdings.firstOrNull { it.symbol == symbol }
            assertEquals(exchange.reservedQuantityOfActiveSells(symbol), holding?.reservedQuantity ?: 0)
            exchange.orders().forEach { order ->
                assertEquals(order.quantity, order.filledQuantity + order.cancelledQuantity + order.remainingQuantity)
                assertTrue(order.remainingQuantity >= 0)
            }
        }
    }

    @Test
    fun 현금의_합은_원장의_현금_증감의_합과_같다() {
        val exchange = exchange()
        var now = startAt
        repeat(40) { round ->
            now += 1_000L
            exchange.tick(now)
            val stock = exchange.stock(symbol)
            val side = if (round % 3 == 0) Side.SELL else Side.BUY
            exchange.placeOrder(PlaceOrderRequest(symbol, side, stock.quote.lastPrice, 2), now)
        }

        val account = exchange.account().account
        assertEquals(exchange.ledger().sumOf { it.cashDelta }, account.totalCash)
    }
}
