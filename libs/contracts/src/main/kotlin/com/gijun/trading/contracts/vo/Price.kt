package com.gijun.trading.contracts.vo

@JvmInline
value class Price(
    val value: Long,
) : Comparable<Price> {
    init {
        require(value > 0) { "가격은 0보다 커야 한다: $value" }
    }

    fun tickSize(): TickSize = TickSize.of(this)

    fun isOnTick(): Boolean = value % tickSize().value == 0L

    operator fun times(quantity: Quantity): Amount = Amount(Math.multiplyExact(value, quantity.value))

    override fun compareTo(other: Price): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()
}
