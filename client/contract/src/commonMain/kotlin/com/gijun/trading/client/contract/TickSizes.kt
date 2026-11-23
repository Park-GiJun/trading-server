package com.gijun.trading.client.contract

object TickSizes {
    private val BANDS: List<Pair<Long, Long>> =
        listOf(
            2_000L to 1L,
            5_000L to 5L,
            20_000L to 10L,
            50_000L to 50L,
            200_000L to 100L,
            500_000L to 500L,
        )
    private const val TOP = 1_000L
    private const val MIN_PRICE = 1L

    fun of(price: Long): Long {
        require(price > 0) { "가격은 0보다 커야 한다: $price" }
        return BANDS.firstOrNull { (upper, _) -> price < upper }?.second ?: TOP
    }

    fun isOnTick(price: Long): Boolean = price > 0 && price % of(price) == 0L

    fun snap(price: Long): Long {
        val positive = price.coerceAtLeast(MIN_PRICE)
        return positive - positive % of(positive)
    }

    fun up(price: Long): Long {
        val base = snap(price)
        return base + of(base)
    }

    fun down(price: Long): Long {
        val base = snap(price)
        return if (base <= MIN_PRICE) MIN_PRICE else base - of(base - 1)
    }

    fun step(
        price: Long,
        steps: Int,
    ): Long {
        var current = snap(price)
        repeat(if (steps < 0) -steps else steps) { current = if (steps > 0) up(current) else down(current) }
        return current
    }
}
