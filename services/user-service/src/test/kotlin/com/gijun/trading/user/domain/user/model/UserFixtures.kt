package com.gijun.trading.user.domain.user.model

import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.user.domain.user.vo.Email
import com.gijun.trading.user.domain.user.vo.PasswordHash
import java.time.Instant

object UserFixtures {
    const val USER_ID = "3f2b8c1e-5a47-4d09-9e1b-6c7d8e9f0a1b"
    const val OTHER_USER_ID = "7a1c2d3e-4f5a-4b6c-8d7e-9f0a1b2c3d4e"
    val CREATED_AT: Instant = Instant.parse("2026-11-22T03:00:00.123456Z")

    fun active(
        userId: String = USER_ID,
        email: String = "trader@example.com",
        displayName: String = "거래자",
    ): UserModel =
        UserModel.register(
            userId = UserId(userId),
            email = Email(email),
            passwordHash = PasswordHash("\$argon2id\$v=19\$m=16384,t=2,p=1\$c2FsdA\$aGFzaA"),
            displayName = displayName,
            now = CREATED_AT,
        )
}
