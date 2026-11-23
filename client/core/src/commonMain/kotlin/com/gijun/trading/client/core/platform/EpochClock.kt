package com.gijun.trading.client.core.platform

fun interface EpochClock {
    fun nowMillis(): Long
}
