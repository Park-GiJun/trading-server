package com.gijun.trading.account.infrastructure.adapter.outbound.persistence.account

import com.gijun.trading.account.domain.AccountFixtures
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

class AccountTableTest :
    FunSpec({
        val account = AccountFixtures.account()

        test("넣은 계좌를 읽으면 모델과 같다") {
            TestDatabase.migrated("account").use { db ->
                db.transactions.write { AccountTable.insert { AccountTable.assign(it, account) } }

                db.transactions.read { AccountTable.toModel(AccountTable.selectAll().single()) } shouldBe account
            }
        }

        test("잔고만 바꾸면 개설 시각은 그대로다") {
            TestDatabase.migrated("account").use { db ->
                db.transactions.write { AccountTable.insert { AccountTable.assign(it, account) } }
                val reserved = account.reserve(Amount(123_400)).copy(version = 1)

                db.transactions.write {
                    AccountTable.update({ AccountTable.userId eq account.userId.value }) { AccountTable.assignBalance(it, reserved) }
                } shouldBe 1

                db.transactions.read { AccountTable.toModel(AccountTable.selectAll().single()) } shouldBe reserved
            }
        }

        test("같은 회원의 계좌는 pk_account 로 하나만 열린다") {
            TestDatabase.migrated("account").use { db ->
                db.transactions.write { AccountTable.insert { AccountTable.assign(it, account) } }

                db.violationOf { AccountTable.insert { AccountTable.assign(it, account) } } shouldBe "pk_account"
            }
        }

        test("주문 가능 현금이 음수가 되는 갱신은 chk_account_available_cash 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.transactions.write { AccountTable.insert { AccountTable.assign(it, account) } }

                db.violationOf {
                    AccountTable.update({ AccountTable.userId eq account.userId.value }) { it[availableCash] = -1 }
                } shouldBe "chk_account_available_cash"
                db.transactions.read { AccountTable.toModel(AccountTable.selectAll().single()) } shouldBe account
            }
        }

        test("묶인 현금이 음수가 되는 갱신은 chk_account_reserved_cash 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.transactions.write { AccountTable.insert { AccountTable.assign(it, account) } }

                db.violationOf {
                    AccountTable.update({ AccountTable.userId eq account.userId.value }) { it[reservedCash] = -1 }
                } shouldBe "chk_account_reserved_cash"
            }
        }
    })
