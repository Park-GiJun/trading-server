package com.gijun.trading.user.domain.user.model

import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.user.domain.user.enums.UserStatus
import com.gijun.trading.user.domain.user.vo.Email
import com.gijun.trading.user.domain.user.vo.PasswordHash
import java.time.Instant

data class UserModel(
    val userId: UserId,
    val email: Email,
    val passwordHash: PasswordHash,
    val displayName: String,
    val status: UserStatus,
    val createdAt: Instant,
) {
    init {
        require(USER_ID.matches(userId.value)) { "userId 는 소문자 UUID 여야 한다: $userId" }
        require(displayName.isNotBlank()) { "displayName 은 비어 있을 수 없다" }
        require(displayName == displayName.trim()) { "displayName 은 앞뒤 공백이 없어야 한다" }
        require(displayName.length <= MAX_DISPLAY_NAME_LENGTH) {
            "displayName 은 ${MAX_DISPLAY_NAME_LENGTH}자 이하여야 한다: ${displayName.length}자"
        }
    }

    fun suspend(): UserModel {
        check(status == UserStatus.ACTIVE) { "ACTIVE 회원만 정지할 수 있다: $userId $status" }
        return copy(status = UserStatus.SUSPENDED)
    }

    fun canLogin(): Boolean = status == UserStatus.ACTIVE

    companion object {
        const val MAX_DISPLAY_NAME_LENGTH = 50
        private val USER_ID = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")

        fun register(
            userId: UserId,
            email: Email,
            passwordHash: PasswordHash,
            displayName: String,
            now: Instant,
        ): UserModel =
            UserModel(
                userId = userId,
                email = email,
                passwordHash = passwordHash,
                displayName = displayName.trim(),
                status = UserStatus.ACTIVE,
                createdAt = now,
            )
    }
}
