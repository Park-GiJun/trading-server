package com.gijun.trading.stock.infrastructure.adapter.outbound.persistence.booksnapshot

import com.gijun.trading.contracts.vo.BookLevel
import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.shared.testing.TestDatabase
import com.gijun.trading.stock.domain.booksnapshot.model.BookSnapshotModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

class BookSnapshotTableTest :
    FunSpec({
        val symbol = Symbol("WHAL")

        fun level(
            price: Long,
            quantity: Long = 1,
        ): BookLevel = BookLevel(Price(price), Quantity(quantity))

        val snapshot =
            BookSnapshotModel(
                symbol = symbol,
                sequence = EngineSequence(10),
                bids = listOf(level(2_335, 7), level(2_330, 3)),
                asks = listOf(level(2_340, 4), level(2_345, 9)),
            )

        suspend fun TestDatabase.find(): BookSnapshotModel =
            transactions.read { BookSnapshotTable.toModel(BookSnapshotTable.selectAll().single()) }

        suspend fun TestDatabase.overwrite(next: BookSnapshotModel): Int =
            transactions.write {
                BookSnapshotTable.update({
                    (BookSnapshotTable.symbol eq next.symbol.value) and (BookSnapshotTable.sequence less next.sequence.value)
                }) { BookSnapshotTable.assignLevels(it, next) }
            }

        test("넣은 스냅샷을 읽으면 호가 줄의 순서와 값까지 모델과 같다") {
            TestDatabase.migrated("stock").use { db ->
                db.transactions.write { BookSnapshotTable.insert { BookSnapshotTable.assign(it, snapshot) } }

                db.find() shouldBe snapshot
            }
        }

        test("호가가 빈 스냅샷은 빈 배열로 왕복한다") {
            TestDatabase.migrated("stock").use { db ->
                val empty = snapshot.copy(bids = emptyList(), asks = emptyList())
                db.transactions.write { BookSnapshotTable.insert { BookSnapshotTable.assign(it, empty) } }

                db.find() shouldBe empty
            }
        }

        test("더 큰 sequence 로만 덮어쓰는 갱신은 오래된 스냅샷을 0행으로 흘린다") {
            TestDatabase.migrated("stock").use { db ->
                db.transactions.write { BookSnapshotTable.insert { BookSnapshotTable.assign(it, snapshot) } }
                val newer = snapshot.copy(sequence = EngineSequence(11), bids = listOf(level(2_335, 2)), asks = emptyList())
                val older = snapshot.copy(sequence = EngineSequence(9), bids = emptyList())

                db.overwrite(newer) shouldBe 1
                db.overwrite(older) shouldBe 0
                db.overwrite(newer) shouldBe 0

                db.find() shouldBe newer
            }
        }

        test("같은 종목의 스냅샷은 pk_book_snapshot 으로 한 행이다") {
            TestDatabase.migrated("stock").use { db ->
                db.transactions.write { BookSnapshotTable.insert { BookSnapshotTable.assign(it, snapshot) } }

                db.violationOf { BookSnapshotTable.insert { BookSnapshotTable.assign(it, snapshot) } } shouldBe "pk_book_snapshot"
            }
        }

        test("종목 마스터에 없는 종목의 스냅샷은 fk_book_snapshot_listing 으로 막는다") {
            TestDatabase.migrated("stock").use { db ->
                db.violationOf {
                    BookSnapshotTable.insert { BookSnapshotTable.assign(it, snapshot.copy(symbol = Symbol("NONE"))) }
                } shouldBe "fk_book_snapshot_listing"
            }
        }

        test("한쪽이 10줄을 넘으면 chk_book_snapshot_asks 로 막는다") {
            TestDatabase.migrated("stock").use { db ->
                db.violationOf {
                    BookSnapshotTable.insert {
                        it[BookSnapshotTable.symbol] = symbol.value
                        it[sequence] = 1
                        it[bids] = emptyList()
                        it[asks] = (0..10).map { step -> level(2_500L + step * 5) }
                    }
                } shouldBe "chk_book_snapshot_asks"
            }
        }
    })
