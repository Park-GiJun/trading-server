package com.gijun.trading.client.core.model

import com.gijun.trading.client.contract.TradingRules

object OrderRules {
    const val MAX_ORDER_AMOUNT = TradingRules.MAX_ORDER_AMOUNT

    fun violation(
        listing: Listing,
        price: Long,
        quantity: Long,
    ): String? =
        when {
            quantity <= 0 -> "수량은 1주 이상이어야 합니다"
            price <= 0 -> "가격은 0보다 커야 합니다"
            price % listing.tickSize != 0L -> "가격은 호가 단위 ${listing.tickSize}원의 배수여야 합니다"
            quantity > MAX_ORDER_AMOUNT / price -> "주문 금액이 한도를 넘습니다"
            else -> null
        }

    fun amount(
        price: Long,
        quantity: Long,
    ): Long = price * quantity

    fun snapToTick(
        listing: Listing,
        price: Long,
    ): Long = (price / listing.tickSize).coerceAtLeast(1) * listing.tickSize
}
