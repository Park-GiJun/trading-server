package com.gijun.trading.contracts.vo

@JvmInline
value class TickSize(
    val value: Long,
) {
    init {
        require(value > 0) { "호가 단위는 0보다 커야 한다: $value" }
    }

    override fun toString(): String = value.toString()

    companion object {
        private val BANDS: List<Pair<Long, TickSize>> =
            listOf(
                2_000L to TickSize(1),
                5_000L to TickSize(5),
                20_000L to TickSize(10),
                50_000L to TickSize(50),
                200_000L to TickSize(100),
                500_000L to TickSize(500),
            )
        private val TOP = TickSize(1_000)

        fun of(price: Price): TickSize = BANDS.firstOrNull { (upper, _) -> price.value < upper }?.second ?: TOP
    }
}
