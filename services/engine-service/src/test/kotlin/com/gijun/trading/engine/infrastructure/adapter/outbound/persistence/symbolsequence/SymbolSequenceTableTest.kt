package com.gijun.trading.engine.infrastructure.adapter.outbound.persistence.symbolsequence

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.engine.domain.EngineFixtures
import com.gijun.trading.engine.domain.symbolsequence.model.SymbolSequenceModel
import com.gijun.trading.shared.testing.TestDatabase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

class SymbolSequenceTableTest :
    FunSpec({
        val started = SymbolSequenceModel.started(EngineFixtures.SYMBOL, EngineSequence(3))

        suspend fun TestDatabase.all(): List<SymbolSequenceModel> =
            transactions.read {
                SymbolSequenceTable
                    .selectAll()
                    .orderBy(SymbolSequenceTable.symbol, SortOrder.ASC)
                    .map(SymbolSequenceTable::toModel)
                    .toList()
            }

        test("종목마다 넣은 시퀀스를 읽으면 모델과 같다") {
            TestDatabase.migrated("engine").use { db ->
                val other = SymbolSequenceModel.started(Symbol("DKBI"), EngineSequence.FIRST)
                db.transactions.write {
                    SymbolSequenceTable.insert { SymbolSequenceTable.assign(it, started) }
                    SymbolSequenceTable.insert { SymbolSequenceTable.assign(it, other) }
                }

                db.all() shouldContainExactly listOf(other, started)
            }
        }

        test("마지막 시퀀스만 갱신한다") {
            TestDatabase.migrated("engine").use { db ->
                db.transactions.write { SymbolSequenceTable.insert { SymbolSequenceTable.assign(it, started) } }
                val advanced = started.advanceTo(EngineSequence(8))

                db.transactions.write {
                    SymbolSequenceTable.update({ SymbolSequenceTable.symbol eq started.symbol.value }) {
                        SymbolSequenceTable.assignLastSequence(it, advanced)
                    }
                } shouldBe 1

                db.all() shouldContainExactly listOf(advanced)
            }
        }

        test("같은 종목은 pk_symbol_sequence 로 한 행이다") {
            TestDatabase.migrated("engine").use { db ->
                db.transactions.write { SymbolSequenceTable.insert { SymbolSequenceTable.assign(it, started) } }

                db.violationOf { SymbolSequenceTable.insert { SymbolSequenceTable.assign(it, started) } } shouldBe "pk_symbol_sequence"
            }
        }

        test("시퀀스가 1보다 작으면 chk_symbol_sequence_last_sequence 로 막는다") {
            TestDatabase.migrated("engine").use { db ->
                db.violationOf {
                    SymbolSequenceTable.insert {
                        it[symbol] = "TRDA"
                        it[lastSequence] = 0
                    }
                } shouldBe "chk_symbol_sequence_last_sequence"
            }
        }
    })
