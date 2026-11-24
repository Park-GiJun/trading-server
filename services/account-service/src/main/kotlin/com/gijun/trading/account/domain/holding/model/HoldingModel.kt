package com.gijun.trading.account.domain.holding.model

import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import java.math.BigInteger

data class HoldingModel(
    val userId: UserId,
    val symbol: Symbol,
    val availableQuantity: Quantity,
    val reservedQuantity: Quantity,
    val costBasis: Amount,
) {
    init {
        require(totalQuantity().isPositive() || costBasis.isZero()) { "수량 합이 0이면 costBasis 도 0이어야 한다: $userId $symbol $costBasis" }
    }

    fun totalQuantity(): Quantity = availableQuantity + reservedQuantity

    fun averagePrice(): Price? = if (totalQuantity().isZero()) null else Price(costBasis.value / totalQuantity().value)

    fun canReserve(quantity: Quantity): Boolean = availableQuantity >= quantity

    fun reserve(quantity: Quantity): HoldingModel {
        require(canReserve(quantity)) { "주문 가능 수량이 모자란다: $userId $symbol $availableQuantity < $quantity" }
        return copy(availableQuantity = availableQuantity - quantity, reservedQuantity = reservedQuantity + quantity)
    }

    fun release(quantity: Quantity): HoldingModel {
        require(reservedQuantity >= quantity) { "묶인 수량보다 많이 풀 수 없다: $userId $symbol $reservedQuantity < $quantity" }
        return copy(availableQuantity = availableQuantity + quantity, reservedQuantity = reservedQuantity - quantity)
    }

    fun addBought(
        quantity: Quantity,
        tradePrice: Price,
    ): HoldingModel {
        require(quantity.isPositive()) { "체결 수량은 0보다 커야 한다: $quantity" }
        return copy(availableQuantity = availableQuantity + quantity, costBasis = costBasis + tradePrice * quantity)
    }

    fun removeSold(quantity: Quantity): HoldingModel {
        require(quantity.isPositive()) { "체결 수량은 0보다 커야 한다: $quantity" }
        require(reservedQuantity >= quantity) { "묶인 수량보다 많이 팔 수 없다: $userId $symbol $reservedQuantity < $quantity" }
        return copy(reservedQuantity = reservedQuantity - quantity, costBasis = costBasis - removedCost(quantity))
    }

    fun removedCost(sold: Quantity): Amount {
        require(sold.isPositive()) { "체결 수량은 0보다 커야 한다: $sold" }
        require(sold <= totalQuantity()) { "보유 수량보다 많이 팔 수 없다: $userId $symbol ${totalQuantity()} < $sold" }
        val removed =
            BigInteger
                .valueOf(costBasis.value)
                .multiply(BigInteger.valueOf(sold.value))
                .divide(BigInteger.valueOf(totalQuantity().value))
        return Amount(removed.longValueExact())
    }

    companion object {
        fun empty(
            userId: UserId,
            symbol: Symbol,
        ): HoldingModel =
            HoldingModel(
                userId = userId,
                symbol = symbol,
                availableQuantity = Quantity.ZERO,
                reservedQuantity = Quantity.ZERO,
                costBasis = Amount.ZERO,
            )

        fun granted(
            userId: UserId,
            symbol: Symbol,
            quantity: Quantity,
            referencePrice: Price,
        ): HoldingModel {
            require(quantity.isPositive()) { "시작 주식 수량은 0보다 커야 한다: $quantity" }
            return HoldingModel(
                userId = userId,
                symbol = symbol,
                availableQuantity = quantity,
                reservedQuantity = Quantity.ZERO,
                costBasis = referencePrice * quantity,
            )
        }
    }
}
