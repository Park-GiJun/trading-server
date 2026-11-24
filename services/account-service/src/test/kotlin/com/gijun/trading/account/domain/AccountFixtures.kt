package com.gijun.trading.account.domain

import com.gijun.trading.account.domain.account.model.AccountModel
import com.gijun.trading.account.domain.holding.model.HoldingModel
import com.gijun.trading.account.domain.listingcopy.model.ListingCopyModel
import com.gijun.trading.account.domain.orderhold.model.OrderHoldModel
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import java.time.Instant

object AccountFixtures {
    val USER = UserId("3f2b8c1e-5a47-4d09-9e1b-6c7d8e9f0a1b")
    val OTHER_USER = UserId("7a1c2d3e-4f5a-4b6c-8d7e-9f0a1b2c3d4e")
    val SYMBOL = Symbol("TRDA")
    val ORDER = OrderId("11111111-2222-4333-8444-555555555555")
    val NOW: Instant = Instant.parse("2026-11-22T03:00:00.123456Z")

    fun account(
        userId: UserId = USER,
        available: Long = 10_000_000,
        reserved: Long = 0,
    ): AccountModel =
        AccountModel(
            userId = userId,
            availableCash = Amount(available),
            reservedCash = Amount(reserved),
            openedAt = NOW,
            version = AccountModel.INITIAL_VERSION,
        )

    fun holding(
        userId: UserId = USER,
        symbol: Symbol = SYMBOL,
        available: Long = 100,
        reserved: Long = 0,
        costBasis: Long = 1_234_000,
    ): HoldingModel =
        HoldingModel(
            userId = userId,
            symbol = symbol,
            availableQuantity = Quantity(available),
            reservedQuantity = Quantity(reserved),
            costBasis = Amount(costBasis),
        )

    fun listingCopy(
        symbol: String = "TRDA",
        referencePrice: Long = 12_340,
    ): ListingCopyModel = ListingCopyModel(symbol = Symbol(symbol), referencePrice = Price(referencePrice), listedAt = NOW)

    fun hold(
        side: Side = Side.BUY,
        limitPrice: Long = 12_340,
        quantity: Long = 10,
        orderId: OrderId = ORDER,
        userId: UserId = USER,
    ): OrderHoldModel =
        OrderHoldModel.place(
            orderId = orderId,
            userId = userId,
            symbol = SYMBOL,
            side = side,
            limitPrice = Price(limitPrice),
            quantity = Quantity(quantity),
        )
}
