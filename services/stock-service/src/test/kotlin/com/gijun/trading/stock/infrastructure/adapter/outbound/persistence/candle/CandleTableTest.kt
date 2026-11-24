package com.gijun.trading.stock.infrastructure.adapter.outbound.persistence.candle

import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.shared.testing.TestDatabase
import com.gijun.trading.stock.domain.candle.model.CandleModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.time.Instant
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

class CandleTableTest :
    FunSpec({
        val symbol = Symbol("WHAL")
        val bucket = Instant.parse("2026-11-22T03:07:00Z")
        val candle = CandleModel.opened(symbol, Price(2_340), Quantity(10), bucket.plusSeconds(5))
        val own = (CandleTable.symbol eq symbol.value) and (CandleTable.bucketStart eq bucket)

        suspend fun TestDatabase.candles(): List<CandleModel> =
            transactions.read {
                CandleTable
                    .selectAll()
                    .orderBy(CandleTable.symbol to SortOrder.ASC, CandleTable.bucketStart to SortOrder.ASC)
                    .map(CandleTable::toModel)
                    .toList()
            }

        test("넣은 캔들을 분 순으로 읽으면 모델과 같다") {
            TestDatabase.migrated("stock").use { db ->
                val next = CandleModel.opened(symbol, Price(2_350), Quantity(4), bucket.plusSeconds(60))
                val other = CandleModel.opened(Symbol("DKBI"), Price(312_000), Quantity(1), bucket)
                db.transactions.write {
                    listOf(next, candle, other).forEach { made -> CandleTable.insert { CandleTable.assign(it, made) } }
                }

                db.candles() shouldContainExactly listOf(other, candle, next)
            }
        }

        test("같은 분의 체결로 바뀐 값만 갱신하면 시가는 그대로다") {
            TestDatabase.migrated("stock").use { db ->
                db.transactions.write { CandleTable.insert { CandleTable.assign(it, candle) } }
                val added =
                    candle
                        .add(
                            Price(2_360),
                            Quantity(3),
                            bucket.plusSeconds(20),
                        ).add(Price(2_320), Quantity(2), bucket.plusSeconds(40))

                db.transactions.write { CandleTable.update({ own }) { CandleTable.assignProgress(it, added) } } shouldBe 1

                db.candles() shouldContainExactly listOf(added)
            }
        }

        test("같은 종목의 같은 분은 pk_candle_1m 으로 한 행이다") {
            TestDatabase.migrated("stock").use { db ->
                db.transactions.write { CandleTable.insert { CandleTable.assign(it, candle) } }

                db.violationOf { CandleTable.insert { CandleTable.assign(it, candle) } } shouldBe "pk_candle_1m"
            }
        }

        test("분의 시작이 아닌 bucket_start 는 chk_candle_1m_bucket_start 로 막는다") {
            TestDatabase.migrated("stock").use { db ->
                db.violationOf {
                    CandleTable.insert {
                        CandleTable.assign(it, candle)
                        it[bucketStart] = bucket.plusSeconds(1)
                    }
                } shouldBe "chk_candle_1m_bucket_start"
            }
        }

        test("고가와 저가를 벗어난 값은 chk_candle_1m_range 로 막는다") {
            TestDatabase.migrated("stock").use { db ->
                db.transactions.write { CandleTable.insert { CandleTable.assign(it, candle) } }

                db.violationOf { CandleTable.update({ own }) { it[close] = 2_345 } } shouldBe "chk_candle_1m_range"
                db.violationOf { CandleTable.update({ own }) { it[low] = 2_345 } } shouldBe "chk_candle_1m_range"
            }
        }

        test("종목 마스터에 없는 종목의 캔들은 fk_candle_1m_listing 으로 막는다") {
            TestDatabase.migrated("stock").use { db ->
                db.violationOf {
                    CandleTable.insert { CandleTable.assign(it, candle.copy(symbol = Symbol("NONE"))) }
                } shouldBe "fk_candle_1m_listing"
            }
        }
    })
