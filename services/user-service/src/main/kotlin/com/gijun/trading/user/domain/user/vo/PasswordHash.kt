package com.gijun.trading.user.domain.user.vo

@JvmInline
value class PasswordHash(
    val value: String,
) {
    init {
        require(value.isNotBlank()) { "passwordHash 는 비어 있을 수 없다" }
        require(value.length <= MAX_LENGTH) { "passwordHash 는 ${MAX_LENGTH}자 이하여야 한다: ${value.length}자" }
    }

    override fun toString(): String = MASKED

    companion object {
        const val MAX_LENGTH = 255
        private const val MASKED = "PasswordHash(***)"
    }
}
