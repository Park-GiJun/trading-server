package com.gijun.trading.order.domain.order.vo

@JvmInline
value class OrderEventSeq(
    val value: Long,
) : Comparable<OrderEventSeq> {
    init {
        require(value >= 1) { "주문 전이 기록 seq 는 1부터다: $value" }
    }

    fun next(): OrderEventSeq = OrderEventSeq(Math.addExact(value, 1L))

    override fun compareTo(other: OrderEventSeq): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()

    companion object {
        val FIRST = OrderEventSeq(1)
    }
}
