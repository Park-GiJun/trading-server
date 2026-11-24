package com.gijun.trading.stock.infrastructure.adapter.outbound.persistence.quote

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.shared.testing.TestDatabase
import com.gijun.trading.stock.domain.quote.model.QuoteModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

class QuoteTableTest :
    FunSpec({
        val symbol = Symbol("WHAL")
        val seoul = ZoneId.of("Asia/Seoul")
        val at = Instant.parse("2026-11-22T03:00:00Z")
        val quote = QuoteModel.opened(symbol, TradeId.of(symbol, EngineSequence(5)), Price(2_340), Quantity(10), at, seoul)
        val own = QuoteTable.symbol eq symbol.value

        suspend fun TestDatabase.find(): QuoteModel = transactions.read { QuoteTable.toModel(QuoteTable.selectAll().single()) }

        test("시드 종목에 넣은 시세를 읽으면 모델과 같다") {
            TestDatabase.migrated("stock").use { db ->
                db.transactions.write { QuoteTable.insert { QuoteTable.assign(it, quote) } }

                db.find() shouldBe quote
            }
        }

        test("체결로 바뀐 시세를 갱신하면 날짜가 바뀐 값까지 그대로 읽힌다") {
            TestDatabase.migrated("stock").use { db ->
                db.transactions.write { QuoteTable.insert { QuoteTable.assign(it, quote) } }
                val sameDay = quote.applyTrade(TradeId.of(symbol, EngineSequence(6)), Price(2_360), Quantity(3), at.plusSeconds(1), seoul)
                val nextDay =
                    sameDay.applyTrade(TradeId.of(symbol, EngineSequence(7)), Price(2_350), Quantity(4), at.plusSeconds(86_400), seoul)

                listOf(sameDay, nextDay).forEach { next ->
                    db.transactions.write { QuoteTable.update({ own }) { QuoteTable.assignQuote(it, next) } } shouldBe 1

                    db.find() shouldBe next
                }
            }
        }

        test("같은 종목의 시세는 pk_quote 로 한 행이다") {
            TestDatabase.migrated("stock").use { db ->
                db.transactions.write { QuoteTable.insert { QuoteTable.assign(it, quote) } }

                db.violationOf { QuoteTable.insert { QuoteTable.assign(it, quote) } } shouldBe "pk_quote"
            }
        }

        test("종목 마스터에 없는 종목의 시세는 fk_quote_listing 으로 막는다") {
            TestDatabase.migrated("stock").use { db ->
                val unknown = Symbol("NONE")
                val orphan = QuoteModel.opened(unknown, TradeId.of(unknown, EngineSequence(1)), Price(2_340), Quantity(1), at, seoul)

                db.violationOf { QuoteTable.insert { QuoteTable.assign(it, orphan) } } shouldBe "fk_quote_listing"
            }
        }

        test("다른 종목의 체결 ID 는 chk_quote_last_trade_id 로 막는다") {
            TestDatabase.migrated("stock").use { db ->
                db.transactions.write { QuoteTable.insert { QuoteTable.assign(it, quote) } }

                db.violationOf { QuoteTable.update({ own }) { it[lastTradeId] = "DKBI-6" } } shouldBe "chk_quote_last_trade_id"
            }
        }

        test("현재가가 저가와 고가를 벗어나면 chk_quote_day_range 로 막는다") {
            TestDatabase.migrated("stock").use { db ->
                db.transactions.write { QuoteTable.insert { QuoteTable.assign(it, quote) } }

                db.violationOf { QuoteTable.update({ own }) { it[lastPrice] = 2_345 } } shouldBe "chk_quote_day_range"
                db.violationOf { QuoteTable.update({ own }) { it[dayLow] = 2_345 } } shouldBe "chk_quote_day_range"
            }
        }
    })
