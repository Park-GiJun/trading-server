package com.gijun.trading.contracts

object TradingTopics {
    const val DLT_SUFFIX = ".DLT"

    const val USER_REGISTERED_V1 = "user.user.registered.v1"
    const val LISTING_LISTED_V1 = "stock.listing.listed.v1"
    const val ORDER_PLACED_V1 = "order.order.placed.v1"
    const val HOLD_PLACED_V1 = "account.hold.placed.v1"
    const val HOLD_REJECTED_V1 = "account.hold.rejected.v1"
    const val ORDER_SUBMITTED_V1 = "order.order.submitted.v1"
    const val CANCEL_REQUESTED_V1 = "order.cancel.requested.v1"
    const val TRADE_EXECUTED_V1 = "engine.trade.executed.v1"
    const val ORDER_CANCELLED_V1 = "engine.order.cancelled.v1"
    const val BOOK_CHANGED_V1 = "engine.book.changed.v1"

    val PARTITIONS: Map<String, Int> =
        mapOf(
            USER_REGISTERED_V1 to 3,
            LISTING_LISTED_V1 to 3,
            ORDER_PLACED_V1 to 6,
            HOLD_PLACED_V1 to 6,
            HOLD_REJECTED_V1 to 6,
            ORDER_SUBMITTED_V1 to 6,
            CANCEL_REQUESTED_V1 to 6,
            TRADE_EXECUTED_V1 to 6,
            ORDER_CANCELLED_V1 to 6,
            BOOK_CHANGED_V1 to 6,
        )

    private val VERSIONED = Regex("""^(.+)\.v(\d+)$""")

    fun dltOf(topic: String): String = topic + DLT_SUFFIX

    fun withDlt(vararg consumed: String): Map<String, Int> =
        consumed.distinct().fold(emptyMap()) { acc, topic ->
            val partitions = requireNotNull(PARTITIONS[topic]) { "계약에 없는 토픽이다: $topic" }
            acc + mapOf(topic to partitions, dltOf(topic) to partitions)
        }

    fun eventTypeOf(topic: String): String = requireVersioned(topic).groupValues[1]

    fun schemaVersionOf(topic: String): Int = requireVersioned(topic).groupValues[2].toInt()

    private fun requireVersioned(topic: String): MatchResult =
        requireNotNull(VERSIONED.matchEntire(topic)) { "토픽 이름이 `<context>.<subject>.<event>.v<N>` 형식이 아니다: $topic" }
}
