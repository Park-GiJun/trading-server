package com.gijun.trading.user.domain.user.vo

@JvmInline
value class UserEventSeq(
    val value: Long,
) : Comparable<UserEventSeq> {
    init {
        require(value >= 1) { "회원 이벤트 seq 는 1부터다: $value" }
    }

    fun next(): UserEventSeq = UserEventSeq(Math.addExact(value, 1L))

    override fun compareTo(other: UserEventSeq): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()

    companion object {
        val FIRST = UserEventSeq(1)
    }
}
