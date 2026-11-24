package com.gijun.trading.account.domain.account.vo

@JvmInline
value class AccountEventSeq(
    val value: Long,
) : Comparable<AccountEventSeq> {
    init {
        require(value >= 1) { "원장 seq 는 1부터다: $value" }
    }

    fun next(): AccountEventSeq = AccountEventSeq(Math.addExact(value, 1L))

    override fun compareTo(other: AccountEventSeq): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()

    companion object {
        val FIRST = AccountEventSeq(1)
    }
}
