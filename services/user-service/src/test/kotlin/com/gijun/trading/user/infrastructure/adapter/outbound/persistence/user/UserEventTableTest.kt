package com.gijun.trading.user.infrastructure.adapter.outbound.persistence.user

import com.gijun.trading.shared.testing.TestDatabase
import com.gijun.trading.user.domain.user.model.UserEventModel
import com.gijun.trading.user.domain.user.model.UserFixtures
import com.gijun.trading.user.domain.user.vo.UserEventSeq
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll

class UserEventTableTest :
    FunSpec({
        val user = UserFixtures.active()
        val registered = UserEventModel.registered(user)

        test("넣은 이벤트를 seq 순으로 읽으면 모델과 같다") {
            TestDatabase.migrated("user").use { db ->
                val suspended = UserEventModel.suspended(user.userId, registered.seq.next(), user.createdAt.plusSeconds(60))
                db.transactions.write {
                    UserTable.insert { UserTable.assign(it, user) }
                    UserEventTable.insert { UserEventTable.assign(it, registered) }
                    UserEventTable.insert { UserEventTable.assign(it, suspended) }
                }

                db.transactions.read {
                    UserEventTable
                        .selectAll()
                        .orderBy(UserEventTable.seq, SortOrder.ASC)
                        .map(UserEventTable::toModel)
                        .toList()
                } shouldContainExactly listOf(registered, suspended)
            }
        }

        test("같은 회원의 같은 seq 는 pk_user_event 로 막는다") {
            TestDatabase.migrated("user").use { db ->
                db.transactions.write {
                    UserTable.insert { UserTable.assign(it, user) }
                    UserEventTable.insert { UserEventTable.assign(it, registered) }
                }

                db.violationOf { UserEventTable.insert { UserEventTable.assign(it, registered) } } shouldBe "pk_user_event"
            }
        }

        test("없는 회원의 이벤트는 fk_user_event_user 로 막는다") {
            TestDatabase.migrated("user").use { db ->
                db.violationOf { UserEventTable.insert { UserEventTable.assign(it, registered) } } shouldBe "fk_user_event_user"
            }
        }

        test("seq 가 1보다 작으면 chk_user_event_seq 로 막는다") {
            TestDatabase.migrated("user").use { db ->
                db.transactions.write { UserTable.insert { UserTable.assign(it, user) } }

                db.violationOf {
                    UserEventTable.insert {
                        it[userId] = user.userId.value
                        it[seq] = 0
                        it[eventType] = registered.eventType
                        it[occurredAt] = registered.occurredAt
                    }
                } shouldBe "chk_user_event_seq"
                UserEventSeq.FIRST.value shouldBe 1
            }
        }
    })
