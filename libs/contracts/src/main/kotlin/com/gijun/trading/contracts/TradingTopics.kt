package com.gijun.trading.contracts

object TradingTopics {
    const val DLT_SUFFIX = ".DLT"

    val PARTITIONS: Map<String, Int> = emptyMap()

    private val VERSIONED = Regex("""^(.+)\.v(\d+)$""")

    fun dltOf(topic: String): String = topic + DLT_SUFFIX

    fun eventTypeOf(topic: String): String = requireVersioned(topic).groupValues[1]

    fun schemaVersionOf(topic: String): Int = requireVersioned(topic).groupValues[2].toInt()

    private fun requireVersioned(topic: String): MatchResult =
        requireNotNull(VERSIONED.matchEntire(topic)) { "토픽 이름이 `<context>.<subject>.<event>.v<N>` 형식이 아니다: $topic" }
}
