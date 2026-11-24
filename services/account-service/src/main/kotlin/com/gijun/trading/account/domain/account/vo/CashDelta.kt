package com.gijun.trading.account.domain.account.vo

import com.gijun.trading.contracts.vo.Amount

@JvmInline
value class CashDelta(
    val value: Long,
) {
    fun isZero(): Boolean = value == 0L

    operator fun plus(other: CashDelta): CashDelta = CashDelta(Math.addExact(value, other.value))

    override fun toString(): String = value.toString()

    companion object {
        val ZERO = CashDelta(0)

        fun increase(amount: Amount): CashDelta = CashDelta(amount.value)

        fun decrease(amount: Amount): CashDelta = CashDelta(Math.negateExact(amount.value))
    }
}
