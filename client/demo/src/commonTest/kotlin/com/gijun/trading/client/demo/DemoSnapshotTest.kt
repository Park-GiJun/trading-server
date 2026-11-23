package com.gijun.trading.client.demo

import com.gijun.trading.client.contract.OrderStatus
import com.gijun.trading.client.contract.Side
import com.gijun.trading.client.core.model.PlaceOrderRequest
import com.gijun.trading.client.core.model.isActive
import com.gijun.trading.client.demo.DemoExchange
import com.gijun.trading.client.demo.DemoSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DemoSnapshotTest {
    private val seed = 7
    private val startAt = 1_795_000_000_000L
    private val symbol = "MOON"

    private fun traded(): DemoExchange {
        val exchange = DemoExchange(seed, startAt)
        val book = exchange.orderBook(symbol)
        exchange.placeOrder(PlaceOrderRequest(symbol, Side.BUY, book.bids.first().price - 500, 10), startAt + 1)
        exchange.placeOrder(PlaceOrderRequest(symbol, Side.SELL, book.asks.first().price + 500, 20), startAt + 2)
        exchange.placeOrder(PlaceOrderRequest(symbol, Side.BUY, book.asks.first().price, 3), startAt + 3)
        return exchange
    }

    private fun restore(snapshot: DemoSnapshot?): DemoExchange = DemoExchange(seed, startAt + 60_000, snapshot)

    @Test
    fun 저장했다_되살리면_계좌와_주문과_원장이_같다() {
        val before = traded()
        val text = DemoSnapshot.encode(before.snapshot())

        val after = restore(DemoSnapshot.decode(text))

        assertEquals(before.account(), after.account())
        assertEquals(before.orders(), after.orders())
        assertEquals(before.ledger(), after.ledger())
    }

    @Test
    fun 되살린_뒤에도_시세는_같은_seed의_처음_상태에서_시작한다() {
        val fresh = DemoExchange(seed, startAt + 60_000)
        val after = restore(traded().snapshot())

        assertEquals(fresh.stocks(), after.stocks())
    }

    @Test
    fun 되살린_미체결_매수를_취소하면_묶인_현금이_풀리고_주문_번호가_이어진다() {
        val before = traded()
        val after = restore(before.snapshot())
        val open = after.orders().first { it.side == Side.BUY && it.status.isActive }
        val cash = after.account().account

        val cancelled = after.cancelOrder(open.orderId, startAt + 61_000)
        val next = after.placeOrder(PlaceOrderRequest(symbol, Side.BUY, open.price, 1), startAt + 62_000)

        assertEquals(OrderStatus.CANCELLED, cancelled.status)
        assertEquals(cash.reservedCash - open.price * open.remainingQuantity, after.account().account.reservedCash - open.price)
        assertEquals(cash.totalCash, after.account().account.totalCash)
        assertTrue(after.orders().count { it.orderId == next.orderId } == 1)
        assertEquals(before.orders().size + 1, after.orders().size)
    }

    @Test
    fun 묶인_현금이_미체결_매수와_어긋난_저장본은_버리고_처음_상태로_시작한다() {
        val broken = traded().snapshot().let { it.copy(reservedCash = it.reservedCash + 1) }

        val after = restore(broken)

        assertEquals(DemoExchange.GRANT_CASH, after.account().account.availableCash)
        assertTrue(after.orders().isEmpty())
    }

    @Test
    fun 버전이나_seed가_다른_저장본은_버린다() {
        val snapshot = traded().snapshot()

        assertTrue(restore(snapshot.copy(version = DemoSnapshot.VERSION + 1)).orders().isEmpty())
        assertTrue(restore(snapshot.copy(seed = seed + 1)).orders().isEmpty())
    }

    @Test
    fun 읽을_수_없는_글자는_저장본이_아니다() {
        assertNull(DemoSnapshot.decode(null))
        assertNull(DemoSnapshot.decode(""))
        assertNull(DemoSnapshot.decode("{\"version\":"))
        assertNotNull(DemoSnapshot.decode(DemoSnapshot.encode(traded().snapshot())))
    }

    @Test
    fun 주문과_체결이_있을_때만_revision이_오른다() {
        val exchange = DemoExchange(seed, startAt)
        val initial = exchange.revision
        repeat(5) { exchange.tick(startAt + it * 1_000L) }
        assertEquals(initial, exchange.revision)

        exchange.placeOrder(PlaceOrderRequest(symbol, Side.BUY, exchange.orderBook(symbol).asks.first().price, 1), startAt + 6_000)

        assertTrue(exchange.revision > initial)
    }
}
