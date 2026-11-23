package com.gijun.trading.contracts.vo

@JvmInline
value class OrderId(
    val value: String,
) {
    init {
        require(FORMAT.matches(value)) { "orderId 는 소문자 UUID 여야 한다: $value" }
    }

    override fun toString(): String = value

    private companion object {
        val FORMAT = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    }
}
