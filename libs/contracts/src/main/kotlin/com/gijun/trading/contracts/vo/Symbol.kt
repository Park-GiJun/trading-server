package com.gijun.trading.contracts.vo

@JvmInline
value class Symbol(
    val value: String,
) {
    init {
        require(FORMAT.matches(value)) { "symbol 은 대문자 영숫자 2~8자여야 한다: $value" }
    }

    override fun toString(): String = value

    private companion object {
        val FORMAT = Regex("[A-Z0-9]{2,8}")
    }
}
