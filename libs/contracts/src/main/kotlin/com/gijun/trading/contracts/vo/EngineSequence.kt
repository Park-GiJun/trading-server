package com.gijun.trading.contracts.vo

@JvmInline
value class EngineSequence(
    val value: Long,
) : Comparable<EngineSequence> {
    init {
        require(value >= 1) { "시퀀스는 1부터다: $value" }
    }

    fun next(): EngineSequence = EngineSequence(Math.addExact(value, 1L))

    override fun compareTo(other: EngineSequence): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()

    companion object {
        val FIRST = EngineSequence(1)
    }
}
