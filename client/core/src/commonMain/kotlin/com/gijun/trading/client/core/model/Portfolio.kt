package com.gijun.trading.client.core.model

data class Portfolio(
    val cash: Long,
    val availableCash: Long,
    val stockValue: Long,
    val costBasis: Long,
) {
    val totalAsset: Long get() = cash + stockValue

    val profit: Long get() = stockValue - costBasis

    val profitBasisPoints: Long get() = if (costBasis == 0L) 0 else profit * BASIS_POINTS / costBasis

    companion object {
        private const val BASIS_POINTS = 10_000L

        fun of(
            summary: AccountSummary,
            stocks: List<StockSummary>,
        ): Portfolio {
            val prices = stocks.associate { it.listing.symbol to it.quote.lastPrice }
            val priced = summary.holdings.filter { it.symbol in prices }
            return Portfolio(
                cash = summary.account.totalCash,
                availableCash = summary.account.availableCash,
                stockValue = priced.sumOf { prices.getValue(it.symbol) * it.quantity },
                costBasis = priced.sumOf { it.costBasis },
            )
        }
    }
}
