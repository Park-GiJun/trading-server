package com.gijun.trading.contracts.vo

data class BookLevel(
    val price: Price,
    val quantity: Quantity,
) {
    init {
        require(price.isOnTick()) { "호가 가격은 그 가격대 호가 단위의 배수여야 한다: $price / ${price.tickSize()}" }
        require(quantity.isPositive()) { "호가 수량은 0보다 커야 한다: $quantity" }
    }
}
