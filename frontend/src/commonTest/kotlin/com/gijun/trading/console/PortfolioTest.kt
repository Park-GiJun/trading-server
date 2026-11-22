package com.gijun.trading.console

import com.gijun.trading.console.demo.DemoExchange
import com.gijun.trading.console.demo.DemoListings
import com.gijun.trading.console.model.Account
import com.gijun.trading.console.model.AccountSummary
import com.gijun.trading.console.model.Holding
import com.gijun.trading.console.model.Listing
import com.gijun.trading.console.model.Portfolio
import com.gijun.trading.console.model.Quote
import com.gijun.trading.console.model.StockSummary
import kotlin.test.Test
import kotlin.test.assertEquals

class PortfolioTest {
    private fun stock(
        symbol: String,
        lastPrice: Long,
    ): StockSummary = StockSummary(Listing(symbol, symbol, 10, lastPrice), Quote(lastPrice, lastPrice, lastPrice, lastPrice, 0))

    @Test
    fun 총_자산은_현금과_평가_금액의_합이고_손익은_원가와의_차이다() {
        val summary =
            AccountSummary(
                Account(availableCash = 700_000, reservedCash = 300_000),
                listOf(Holding("MOON", 8, 2, 500_000), Holding("WHAL", 100, 0, 250_000)),
            )

        val portfolio = Portfolio.of(summary, listOf(stock("MOON", 60_000), stock("WHAL", 2_000)))

        assertEquals(1_000_000, portfolio.cash)
        assertEquals(700_000, portfolio.availableCash)
        assertEquals(800_000, portfolio.stockValue)
        assertEquals(1_800_000, portfolio.totalAsset)
        assertEquals(50_000, portfolio.profit)
        assertEquals(666, portfolio.profitBasisPoints)
    }

    @Test
    fun 시세가_없는_종목은_평가에서_빼고_원가가_없으면_수익률은_0이다() {
        val summary = AccountSummary(Account(100, 0), listOf(Holding("GONE", 10, 0, 5_000)))

        val portfolio = Portfolio.of(summary, emptyList())

        assertEquals(0, portfolio.stockValue)
        assertEquals(0, portfolio.profit)
        assertEquals(0, portfolio.profitBasisPoints)
    }

    @Test
    fun 시드를_받은_직후의_평가_금액은_기준가_곱하기_시드_수량의_합이다() {
        val exchange = DemoExchange(7, 1_795_000_000_000L)

        val portfolio = Portfolio.of(exchange.account(), exchange.stocks())

        assertEquals(DemoListings.ALL.sumOf { it.referencePrice } * DemoExchange.GRANT_QUANTITY, portfolio.costBasis)
        assertEquals(DemoExchange.GRANT_CASH, portfolio.cash)
    }
}
