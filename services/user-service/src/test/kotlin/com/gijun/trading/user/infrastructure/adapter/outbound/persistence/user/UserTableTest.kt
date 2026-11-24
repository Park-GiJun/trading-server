package com.gijun.trading.user.infrastructure.adapter.outbound.persistence.user

import com.gijun.trading.shared.testing.TestDatabase
import com.gijun.trading.user.domain.user.enums.UserStatus
import com.gijun.trading.user.domain.user.model.UserFixtures
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

class UserTableTest :
    FunSpec({
        test("넣은 회원을 읽으면 모델과 같다") {
            TestDatabase.migrated("user").use { db ->
                val user = UserFixtures.active()
                db.transactions.write { UserTable.insert { UserTable.assign(it, user) } }

                db.transactions.read { UserTable.toModel(UserTable.selectAll().single()) } shouldBe user
            }
        }

        test("상태만 바꾸면 다른 컬럼은 그대로다") {
            TestDatabase.migrated("user").use { db ->
                val user = UserFixtures.active()
                db.transactions.write { UserTable.insert { UserTable.assign(it, user) } }
                val suspended = user.suspend()

                db.transactions.write {
                    UserTable.update({ UserTable.userId eq user.userId.value }) { UserTable.assignStatus(it, suspended) }
                } shouldBe 1

                db.transactions.read { UserTable.toModel(UserTable.selectAll().single()) } shouldBe suspended
            }
        }

        test("같은 email 로 두 번 가입하면 uq_app_user_email 로 막는다") {
            TestDatabase.migrated("user").use { db ->
                db.transactions.write { UserTable.insert { UserTable.assign(it, UserFixtures.active()) } }

                db.violationOf {
                    UserTable.insert { UserTable.assign(it, UserFixtures.active(userId = UserFixtures.OTHER_USER_ID)) }
                } shouldBe "uq_app_user_email"
            }
        }

        test("같은 userId 는 pk_app_user 로 막는다") {
            TestDatabase.migrated("user").use { db ->
                db.transactions.write { UserTable.insert { UserTable.assign(it, UserFixtures.active()) } }

                db.violationOf {
                    UserTable.insert { UserTable.assign(it, UserFixtures.active(email = "other@example.com")) }
                } shouldBe "pk_app_user"
            }
        }

        test("소문자로 정규화하지 않은 email 은 chk_app_user_email 로 막는다") {
            TestDatabase.migrated("user").use { db ->
                listOf("Trader@example.com", "trader", "tra der@example.com").forEach { raw ->
                    db.violationOf {
                        UserTable.insert {
                            it[userId] = UserFixtures.USER_ID
                            it[email] = raw
                            it[passwordHash] = "hash"
                            it[displayName] = "거래자"
                            it[status] = UserStatus.ACTIVE
                            it[createdAt] = Instant.EPOCH
                        }
                    } shouldBe "chk_app_user_email"
                }
            }
        }

        test("UUID 가 아닌 userId 는 chk_app_user_user_id 로 막는다") {
            TestDatabase.migrated("user").use { db ->
                db.violationOf {
                    UserTable.insert {
                        it[userId] = "user-1"
                        it[email] = "trader@example.com"
                        it[passwordHash] = "hash"
                        it[displayName] = "거래자"
                        it[status] = UserStatus.ACTIVE
                        it[createdAt] = Instant.EPOCH
                    }
                } shouldBe "chk_app_user_user_id"
            }
        }
    })
