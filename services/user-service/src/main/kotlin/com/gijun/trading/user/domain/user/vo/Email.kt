package com.gijun.trading.user.domain.user.vo

@JvmInline
value class Email(
    val value: String,
) {
    init {
        require(value.length <= MAX_LENGTH) { "email 은 ${MAX_LENGTH}자 이하여야 한다: ${value.length}자" }
        require(FORMAT.matches(value)) { "email 형식이 아니다" }
        require(value == value.lowercase()) { "email 은 소문자로 정규화한 값이어야 한다" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 254
        private val FORMAT = Regex("[^@\\s]+@[^@\\s]+")

        fun of(raw: String): Email = Email(raw.trim().lowercase())
    }
}
