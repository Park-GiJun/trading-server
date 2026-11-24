package com.gijun.trading.order.domain.order.vo

@JvmInline
value class IdempotencyKey(
    val value: String,
) {
    init {
        require(value.isNotBlank()) { "멱등 키는 비어 있을 수 없다" }
        require(value.length <= MAX_LENGTH) { "멱등 키는 ${MAX_LENGTH}자 이하여야 한다: ${value.length}자" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 64
    }
}
