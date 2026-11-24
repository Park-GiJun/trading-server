package com.gijun.trading.account.domain.account.model

import com.gijun.trading.account.domain.account.enums.AccountEventType
import com.gijun.trading.account.domain.account.vo.AccountEventSeq
import com.gijun.trading.account.domain.account.vo.CashDelta
import com.gijun.trading.account.domain.account.vo.QuantityDelta
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.contracts.vo.UserId
import java.time.Instant

data class AccountEventModel(
    val userId: UserId,
    val seq: AccountEventSeq,
    val eventType: AccountEventType,
    val cashDelta: CashDelta,
    val symbol: Symbol?,
    val quantityDelta: QuantityDelta,
    val refId: String,
    val occurredAt: Instant,
) {
    init {
        require(refId.isNotBlank()) { "refId 는 비어 있을 수 없다" }
        require(refId.length <= MAX_REF_ID_LENGTH) { "refId 는 ${MAX_REF_ID_LENGTH}자 이하여야 한다: ${refId.length}자" }
        val valid =
            when (eventType) {
                AccountEventType.GRANT -> {
                    if (symbol == null) cashDelta.value > 0 && quantityDelta.isZero() else cashDelta.isZero() && quantityDelta.value > 0
                }

                AccountEventType.HOLD, AccountEventType.RELEASE -> {
                    symbol != null && cashDelta.isZero() && quantityDelta.isZero()
                }

                AccountEventType.BUY -> {
                    symbol != null && cashDelta.value < 0 && quantityDelta.value > 0
                }

                AccountEventType.SELL -> {
                    symbol != null && cashDelta.value > 0 && quantityDelta.value < 0
                }
            }
        require(valid) { "$eventType 원장의 델타가 맞지 않다: cash=$cashDelta symbol=$symbol quantity=$quantityDelta" }
    }

    companion object {
        const val MAX_REF_ID_LENGTH = 64

        fun grantCash(
            userId: UserId,
            seq: AccountEventSeq,
            cash: Amount,
            now: Instant,
        ): AccountEventModel =
            AccountEventModel(
                userId = userId,
                seq = seq,
                eventType = AccountEventType.GRANT,
                cashDelta = CashDelta.increase(cash),
                symbol = null,
                quantityDelta = QuantityDelta.ZERO,
                refId = userId.value,
                occurredAt = now,
            )

        fun grantHolding(
            userId: UserId,
            seq: AccountEventSeq,
            symbol: Symbol,
            quantity: Quantity,
            now: Instant,
        ): AccountEventModel =
            AccountEventModel(
                userId = userId,
                seq = seq,
                eventType = AccountEventType.GRANT,
                cashDelta = CashDelta.ZERO,
                symbol = symbol,
                quantityDelta = QuantityDelta.increase(quantity),
                refId = symbol.value,
                occurredAt = now,
            )

        fun hold(
            userId: UserId,
            seq: AccountEventSeq,
            orderId: OrderId,
            symbol: Symbol,
            now: Instant,
        ): AccountEventModel = moved(AccountEventType.HOLD, userId, seq, orderId, symbol, now)

        fun release(
            userId: UserId,
            seq: AccountEventSeq,
            orderId: OrderId,
            symbol: Symbol,
            now: Instant,
        ): AccountEventModel = moved(AccountEventType.RELEASE, userId, seq, orderId, symbol, now)

        fun buy(
            userId: UserId,
            seq: AccountEventSeq,
            tradeId: TradeId,
            symbol: Symbol,
            tradePrice: Price,
            quantity: Quantity,
            now: Instant,
        ): AccountEventModel =
            AccountEventModel(
                userId = userId,
                seq = seq,
                eventType = AccountEventType.BUY,
                cashDelta = CashDelta.decrease(tradePrice * quantity),
                symbol = symbol,
                quantityDelta = QuantityDelta.increase(quantity),
                refId = tradeId.value,
                occurredAt = now,
            )

        fun sell(
            userId: UserId,
            seq: AccountEventSeq,
            tradeId: TradeId,
            symbol: Symbol,
            tradePrice: Price,
            quantity: Quantity,
            now: Instant,
        ): AccountEventModel =
            AccountEventModel(
                userId = userId,
                seq = seq,
                eventType = AccountEventType.SELL,
                cashDelta = CashDelta.increase(tradePrice * quantity),
                symbol = symbol,
                quantityDelta = QuantityDelta.decrease(quantity),
                refId = tradeId.value,
                occurredAt = now,
            )

        private fun moved(
            eventType: AccountEventType,
            userId: UserId,
            seq: AccountEventSeq,
            orderId: OrderId,
            symbol: Symbol,
            now: Instant,
        ): AccountEventModel =
            AccountEventModel(
                userId = userId,
                seq = seq,
                eventType = eventType,
                cashDelta = CashDelta.ZERO,
                symbol = symbol,
                quantityDelta = QuantityDelta.ZERO,
                refId = orderId.value,
                occurredAt = now,
            )
    }
}
