package com.gijun.trading.account.domain.account.model

import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.UserId
import java.time.Instant

data class AccountModel(
    val userId: UserId,
    val availableCash: Amount,
    val reservedCash: Amount,
    val openedAt: Instant,
    val version: Long,
) {
    init {
        require(version >= 0) { "version 은 음수일 수 없다: $version" }
    }

    fun totalCash(): Amount = availableCash + reservedCash

    fun canReserve(amount: Amount): Boolean = availableCash >= amount

    fun reserve(amount: Amount): AccountModel {
        require(canReserve(amount)) { "주문 가능 현금이 모자란다: $userId $availableCash < $amount" }
        return copy(availableCash = availableCash - amount, reservedCash = reservedCash + amount)
    }

    fun release(amount: Amount): AccountModel {
        require(reservedCash >= amount) { "묶인 현금보다 많이 풀 수 없다: $userId $reservedCash < $amount" }
        return copy(availableCash = availableCash + amount, reservedCash = reservedCash - amount)
    }

    fun settleBuy(
        limitPrice: Price,
        tradePrice: Price,
        quantity: Quantity,
    ): AccountModel {
        require(quantity.isPositive()) { "체결 수량은 0보다 커야 한다: $quantity" }
        require(tradePrice <= limitPrice) { "매수 체결가는 지정가보다 높을 수 없다: $tradePrice > $limitPrice" }
        val held = limitPrice * quantity
        val paid = tradePrice * quantity
        require(reservedCash >= held) { "묶인 현금보다 많이 정산할 수 없다: $userId $reservedCash < $held" }
        return copy(availableCash = availableCash + (held - paid), reservedCash = reservedCash - held)
    }

    fun settleSell(
        tradePrice: Price,
        quantity: Quantity,
    ): AccountModel {
        require(quantity.isPositive()) { "체결 수량은 0보다 커야 한다: $quantity" }
        return copy(availableCash = availableCash + tradePrice * quantity)
    }

    companion object {
        const val INITIAL_VERSION = 0L

        fun open(
            userId: UserId,
            cash: Amount,
            now: Instant,
        ): AccountModel =
            AccountModel(
                userId = userId,
                availableCash = cash,
                reservedCash = Amount.ZERO,
                openedAt = now,
                version = INITIAL_VERSION,
            )
    }
}
