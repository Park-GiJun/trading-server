package com.gijun.trading.user.infrastructure.adapter.outbound.persistence.user

import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.shared.infrastructure.persistence.instant
import com.gijun.trading.user.domain.user.enums.UserStatus
import com.gijun.trading.user.domain.user.model.UserModel
import com.gijun.trading.user.domain.user.vo.Email
import com.gijun.trading.user.domain.user.vo.PasswordHash
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object UserTable : Table("app_user") {
    val userId = varchar("user_id", 36)
    val email = varchar("email", Email.MAX_LENGTH)
    val passwordHash = varchar("password_hash", PasswordHash.MAX_LENGTH)
    val displayName = varchar("display_name", UserModel.MAX_DISPLAY_NAME_LENGTH)
    val status = enumerationByName<UserStatus>("status", 16)
    val createdAt = instant("created_at")

    override val primaryKey = PrimaryKey(userId)

    fun toModel(row: ResultRow): UserModel =
        UserModel(
            userId = UserId(row[userId]),
            email = Email(row[email]),
            passwordHash = PasswordHash(row[passwordHash]),
            displayName = row[displayName],
            status = row[status],
            createdAt = row[createdAt],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: UserModel,
    ) {
        statement[userId] = model.userId.value
        statement[email] = model.email.value
        statement[passwordHash] = model.passwordHash.value
        statement[displayName] = model.displayName
        statement[createdAt] = model.createdAt
        assignStatus(statement, model)
    }

    fun assignStatus(
        statement: UpdateBuilder<*>,
        model: UserModel,
    ) {
        statement[status] = model.status
    }
}
