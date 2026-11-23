package com.gijun.trading.contracts.vo

@JvmInline
value class Amount(
    val value: Long,
) : Comparable<Amount> {
    init {
        require(value >= 0) { "금액은 음수일 수 없다: $value" }
    }

    fun isZero(): Boolean = value == 0L

    operator fun plus(other: Amount): Amount = Amount(Math.addExact(value, other.value))

    operator fun minus(other: Amount): Amount = Amount(Math.subtractExact(value, other.value))

    override fun compareTo(other: Amount): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()

    companion object {
        val ZERO = Amount(0)
    }
}
