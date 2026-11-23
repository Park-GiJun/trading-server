package com.gijun.trading.client.demo

import com.gijun.trading.client.core.model.Portfolio
import kotlin.test.Test
import kotlin.test.assertEquals

class DemoPortfolioTest {
    @Test
    fun 시드를_받은_직후의_평가_금액은_기준가_곱하기_시드_수량의_합이다() {
        val exchange = DemoExchange(7, 1_795_000_000_000L)

        val portfolio = Portfolio.of(exchange.account(), exchange.stocks())

        assertEquals(DemoListings.ALL.sumOf { it.referencePrice } * DemoExchange.GRANT_QUANTITY, portfolio.costBasis)
        assertEquals(DemoExchange.GRANT_CASH, portfolio.cash)
    }
}
