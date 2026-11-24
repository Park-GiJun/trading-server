package com.gijun.trading.account.domain.account.vo

import com.gijun.trading.contracts.vo.Quantity

@JvmInline
value class QuantityDelta(
    val value: Long,
) {
    fun isZero(): Boolean = value == 0L

    operator fun plus(other: QuantityDelta): QuantityDelta = QuantityDelta(Math.addExact(value, other.value))

    override fun toString(): String = value.toString()

    companion object {
        val ZERO = QuantityDelta(0)

        fun increase(quantity: Quantity): QuantityDelta = QuantityDelta(quantity.value)

        fun decrease(quantity: Quantity): QuantityDelta = QuantityDelta(Math.negateExact(quantity.value))
    }
}
