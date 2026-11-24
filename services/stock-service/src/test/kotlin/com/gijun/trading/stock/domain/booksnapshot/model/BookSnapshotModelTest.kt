package com.gijun.trading.stock.domain.booksnapshot.model

import com.gijun.trading.contracts.vo.BookLevel
import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class BookSnapshotModelTest :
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

        test("더 큰 시퀀스의 스냅샷만 덮어쓴다") {
            snapshot.supersedes(null) shouldBe true
            snapshot.copy(sequence = EngineSequence(11)).supersedes(snapshot) shouldBe true
            snapshot.supersedes(snapshot) shouldBe false
            snapshot.copy(sequence = EngineSequence(9)).supersedes(snapshot) shouldBe false
        }

        test("다른 종목의 스냅샷과는 견주지 않는다") {
            shouldThrow<IllegalArgumentException> { snapshot.supersedes(snapshot.copy(symbol = Symbol("DKBI"))) }
        }

        test("양쪽이 비어 있어도 스냅샷이다") {
            snapshot.copy(bids = emptyList(), asks = emptyList()).bids shouldBe emptyList()
        }

        test("한쪽은 10줄까지다") {
            val ten = (0 until 10).map { level(2_500L + it * 5) }

            snapshot.copy(asks = ten).asks.size shouldBe BookSnapshotModel.DEPTH
            shouldThrow<IllegalArgumentException> { snapshot.copy(asks = ten + level(2_550)) }
            shouldThrow<IllegalArgumentException> { snapshot.copy(bids = (0..10).map { level(2_300L - it * 5) }) }
        }

        test("bids 는 높은 가격부터, asks 는 낮은 가격부터이고 가격이 겹치지 않는다") {
            shouldThrow<IllegalArgumentException> { snapshot.copy(bids = listOf(level(2_330), level(2_335))) }
            shouldThrow<IllegalArgumentException> { snapshot.copy(bids = listOf(level(2_335), level(2_335))) }
            shouldThrow<IllegalArgumentException> { snapshot.copy(asks = listOf(level(2_345), level(2_340))) }
            shouldThrow<IllegalArgumentException> { snapshot.copy(asks = listOf(level(2_340), level(2_340))) }
        }

        test("최우선 매수가는 최우선 매도가보다 낮아야 한다") {
            shouldThrow<IllegalArgumentException> { snapshot.copy(bids = listOf(level(2_340))) }
            shouldThrow<IllegalArgumentException> { snapshot.copy(bids = listOf(level(2_345))) }
        }
    })
