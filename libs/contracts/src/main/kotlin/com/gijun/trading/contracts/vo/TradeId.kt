package com.gijun.trading.contracts.vo

@JvmInline
value class TradeId(
    val value: String,
) {
    init {
        require(FORMAT.matches(value)) { "tradeId 는 <symbol>-<sequence> 여야 한다: $value" }
    }

    override fun toString(): String = value

    companion object {
        private val FORMAT = Regex("[A-Z0-9]{2,8}-[1-9][0-9]{0,18}")

        fun of(
            symbol: Symbol,
            sequence: EngineSequence,
        ): TradeId = TradeId("${symbol.value}-${sequence.value}")
    }
}
