package com.gijun.trading.contracts.vo

@JvmInline
value class Quantity(
    val value: Long,
) : Comparable<Quantity> {
    init {
        require(value >= 0) { "수량은 음수일 수 없다: $value" }
    }

    fun isZero(): Boolean = value == 0L

    fun isPositive(): Boolean = value > 0

    operator fun plus(other: Quantity): Quantity = Quantity(Math.addExact(value, other.value))

    operator fun minus(other: Quantity): Quantity = Quantity(Math.subtractExact(value, other.value))

    override fun compareTo(other: Quantity): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()

    companion object {
        val ZERO = Quantity(0)
    }
}
