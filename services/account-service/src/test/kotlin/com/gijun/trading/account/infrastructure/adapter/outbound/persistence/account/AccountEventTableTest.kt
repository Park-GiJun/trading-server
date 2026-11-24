package com.gijun.trading.account.infrastructure.adapter.outbound.persistence.account

import com.gijun.trading.account.domain.AccountFixtures
import com.gijun.trading.account.domain.account.enums.AccountEventType
import com.gijun.trading.account.domain.account.model.AccountEventModel
import com.gijun.trading.account.domain.account.service.SeedGrant
import com.gijun.trading.account.domain.account.vo.AccountEventSeq
import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll

class AccountEventTableTest :
    FunSpec({
        val user = AccountFixtures.USER
        val symbol = AccountFixtures.SYMBOL
        val now = AccountFixtures.NOW
        val tradeId = TradeId.of(symbol, EngineSequence(7))

        suspend fun TestDatabase.openAccounts() {
            transactions.write {
                AccountTable.insert { AccountTable.assign(it, AccountFixtures.account()) }
                AccountTable.insert { AccountTable.assign(it, AccountFixtures.account(userId = AccountFixtures.OTHER_USER)) }
            }
        }

        suspend fun TestDatabase.events(): List<AccountEventModel> =
            transactions.read {
                AccountEventTable
                    .selectAll()
                    .orderBy(AccountEventTable.userId to SortOrder.ASC, AccountEventTable.seq to SortOrder.ASC)
                    .map(AccountEventTable::toModel)
                    .toList()
            }

        test("종류마다 넣은 원장을 seq 순으로 읽으면 모델과 같다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccounts()
                val events =
                    generateSequence(AccountEventSeq.FIRST) { it.next() }.iterator().let { seq ->
                        listOf(
                            AccountEventModel.grantCash(user, seq.next(), Amount(10_000_000), now),
                            AccountEventModel.grantHolding(user, seq.next(), symbol, Quantity(100), now),
                            AccountEventModel.hold(user, seq.next(), AccountFixtures.ORDER, symbol, now),
                            AccountEventModel.buy(user, seq.next(), tradeId, symbol, Price(12_300), Quantity(4), now),
                            AccountEventModel.sell(user, seq.next(), tradeId, symbol, Price(12_300), Quantity(4), now),
                            AccountEventModel.release(user, seq.next(), AccountFixtures.ORDER, symbol, now),
                        )
                    }
                db.transactions.write { events.forEach { event -> AccountEventTable.insert { AccountEventTable.assign(it, event) } } }

                db.events() shouldContainExactly events
            }
        }

        test("시드 지급의 원장은 현금 줄과 종목 줄이 한 번에 들어간다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccounts()
                val grant =
                    SeedGrant.grant(
                        userId = user,
                        cash = Amount(10_000_000),
                        quantityPerListing = Quantity(100),
                        listings = listOf(AccountFixtures.listingCopy("WHAL", 2_340), AccountFixtures.listingCopy("DKBI", 312_000)),
                        now = now,
                    )
                db.transactions.write { grant.events.forEach { event -> AccountEventTable.insert { AccountEventTable.assign(it, event) } } }

                db.events() shouldContainExactly grant.events
            }
        }

        test("같은 종류 · ref_id · 회원의 줄은 uq_account_event_ref 로 한 번만 들어간다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccounts()
                val first = AccountEventModel.buy(user, AccountEventSeq(1), tradeId, symbol, Price(12_300), Quantity(4), now)
                db.transactions.write { AccountEventTable.insert { AccountEventTable.assign(it, first) } }

                db.violationOf {
                    AccountEventTable.insert { AccountEventTable.assign(it, first.copy(seq = AccountEventSeq(2))) }
                } shouldBe "uq_account_event_ref"
            }
        }

        test("자기 체결은 같은 tradeId 로 BUY 한 줄과 SELL 한 줄이 같은 계좌에 남는다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccounts()
                val buy = AccountEventModel.buy(user, AccountEventSeq(1), tradeId, symbol, Price(12_300), Quantity(4), now)
                val sell = AccountEventModel.sell(user, AccountEventSeq(2), tradeId, symbol, Price(12_300), Quantity(4), now)

                db.transactions.write {
                    AccountEventTable.insert { AccountEventTable.assign(it, buy) }
                    AccountEventTable.insert { AccountEventTable.assign(it, sell) }
                }

                db.events() shouldContainExactly listOf(buy, sell)
            }
        }

        test("같은 체결의 줄이 다른 계좌에는 따로 들어간다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccounts()
                val buy = AccountEventModel.buy(user, AccountEventSeq(1), tradeId, symbol, Price(12_300), Quantity(4), now)
                val otherBuy = buy.copy(userId = AccountFixtures.OTHER_USER)

                db.transactions.write {
                    AccountEventTable.insert { AccountEventTable.assign(it, buy) }
                    AccountEventTable.insert { AccountEventTable.assign(it, otherBuy) }
                }

                db.events().size shouldBe 2
            }
        }

        test("같은 계좌의 같은 seq 는 pk_account_event 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccounts()
                val first = AccountEventModel.grantCash(user, AccountEventSeq(1), Amount(10_000_000), now)
                db.transactions.write { AccountEventTable.insert { AccountEventTable.assign(it, first) } }

                db.violationOf {
                    AccountEventTable.insert {
                        AccountEventTable.assign(it, AccountEventModel.grantHolding(user, AccountEventSeq(1), symbol, Quantity(100), now))
                    }
                } shouldBe "pk_account_event"
            }
        }

        test("계좌가 없는 회원의 원장은 fk_account_event_account 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.violationOf {
                    AccountEventTable.insert {
                        AccountEventTable.assign(it, AccountEventModel.grantCash(user, AccountEventSeq(1), Amount(1), now))
                    }
                } shouldBe "fk_account_event_account"
            }
        }

        test("종류와 맞지 않는 델타는 chk_account_event_delta 로 막는다") {
            TestDatabase.migrated("account").use { db ->
                db.openAccounts()
                val rows =
                    listOf(
                        Triple(AccountEventType.GRANT, 0L, 0L),
                        Triple(AccountEventType.GRANT, 100L, 1L),
                        Triple(AccountEventType.HOLD, -100L, 0L),
                        Triple(AccountEventType.RELEASE, 0L, 1L),
                        Triple(AccountEventType.BUY, 100L, 1L),
                        Triple(AccountEventType.SELL, 100L, 1L),
                    )
                rows.forEach { (type, cash, quantity) ->
                    db.violationOf {
                        AccountEventTable.insert {
                            it[userId] = user.value
                            it[seq] = 1
                            it[eventType] = type
                            it[cashDelta] = cash
                            it[AccountEventTable.symbol] = symbol.value
                            it[quantityDelta] = quantity
                            it[refId] = "ref"
                            it[occurredAt] = now
                        }
                    } shouldBe "chk_account_event_delta"
                }
            }
        }
    })
