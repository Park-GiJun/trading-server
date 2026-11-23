package com.gijun.trading.contracts.vo

@JvmInline
value class TickSize(
    val value: Long,
) {
    init {
        require(value > 0) { "호가 단위는 0보다 커야 한다: $value" }
    }

    override fun toString(): String = value.toString()
}
