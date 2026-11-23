package com.gijun.trading.client.core.model

import com.gijun.trading.client.contract.TickSizes
import com.gijun.trading.client.contract.TradingRules

object OrderRules {
    const val MAX_ORDER_AMOUNT = TradingRules.MAX_ORDER_AMOUNT

    fun violation(
        price: Long,
        quantity: Long,
    ): String? =
        when {
            quantity <= 0 -> "수량은 1주 이상이어야 합니다"
            price <= 0 -> "가격은 0보다 커야 합니다"
            !TickSizes.isOnTick(price) -> "가격은 호가 단위 ${TickSizes.of(price)}원의 배수여야 합니다"
            quantity > MAX_ORDER_AMOUNT / price -> "주문 금액이 한도를 넘습니다"
            else -> null
        }

    fun amount(
        price: Long,
        quantity: Long,
    ): Long = price * quantity

    fun snapToTick(price: Long): Long = TickSizes.snap(price)
}
