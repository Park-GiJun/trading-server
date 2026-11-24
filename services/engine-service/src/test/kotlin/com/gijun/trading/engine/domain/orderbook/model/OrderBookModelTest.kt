package com.gijun.trading.engine.domain.orderbook.model

import com.gijun.trading.contracts.vo.BookLevel
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.engine.domain.EngineFixtures
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class OrderBookModelTest :
    FunSpec({
        val bidLow = EngineFixtures.buy(number = 1, price = 12_320, quantity = 5)
        val bidHighFirst = EngineFixtures.buy(number = 2, price = 12_330, quantity = 3)
        val bidHighSecond = EngineFixtures.buy(number = 5, price = 12_330, quantity = 7)
        val askHigh = EngineFixtures.sell(number = 3, price = 12_360, quantity = 4)
        val askLowFirst = EngineFixtures.sell(number = 4, price = 12_350, quantity = 2)
        val askLowSecond = EngineFixtures.sell(number = 6, price = 12_350, quantity = 9)
        val book = EngineFixtures.book(bidLow, bidHighFirst, bidHighSecond, askHigh, askLowFirst, askLowSecond)

        test("OPEN 주문에서 다시 만들면 매수는 높은 가격, 매도는 낮은 가격부터이고 같은 가격은 시퀀스 순이다") {
            book.bids shouldContainExactly listOf(bidHighFirst, bidHighSecond, bidLow)
            book.asks shouldContainExactly listOf(askLowFirst, askLowSecond, askHigh)
        }

        test("넣는 순서가 달라도 같은 호가창이 된다") {
            EngineFixtures.book(askLowSecond, bidHighSecond, askHigh, bidLow, askLowFirst, bidHighFirst) shouldBe book
        }

        test("호가 한 줄은 같은 가격의 남은 수량을 더한 것이다") {
            book.bidLevels() shouldContainExactly
                listOf(BookLevel(Price(12_330), Quantity(10)), BookLevel(Price(12_320), Quantity(5)))
            book.askLevels() shouldContainExactly
                listOf(BookLevel(Price(12_350), Quantity(11)), BookLevel(Price(12_360), Quantity(4)))
        }

        test("호가는 depth 줄까지만 나오고 마지막 줄의 수량은 끝까지 더한다") {
            book.bidLevels(depth = 1) shouldContainExactly listOf(BookLevel(Price(12_330), Quantity(10)))
            book.askLevels(depth = 0) shouldBe emptyList()

            val deep =
                EngineFixtures.book(
                    *(1..12).map { EngineFixtures.buy(number = it, price = 12_000L + it * 10, quantity = 1) }.toTypedArray(),
                )

            deep.bidLevels().size shouldBe OrderBookModel.DEPTH
            deep.bidLevels().first() shouldBe BookLevel(Price(12_120), Quantity(1))
            deep.bidLevels().last() shouldBe BookLevel(Price(12_030), Quantity(1))
        }

        test("빈 호가창은 호가가 없다") {
            val empty = OrderBookModel.empty(EngineFixtures.SYMBOL)

            empty.bidLevels() shouldBe emptyList()
            empty.askLevels() shouldBe emptyList()
            empty.openOrders() shouldBe emptyList()
        }

        test("주문을 orderId 로 찾고 빼낼 수 있다") {
            book.find(askLowFirst.orderId) shouldBe askLowFirst
            book.find(EngineFixtures.orderId(99)) shouldBe null

            val removed = book.remove(askLowFirst.orderId)

            removed.asks shouldContainExactly listOf(askLowSecond, askHigh)
            removed.bids shouldBe book.bids
            removed.contains(askLowFirst.orderId) shouldBe false
            shouldThrow<IllegalArgumentException> { removed.remove(askLowFirst.orderId) }
        }

        test("빼내도 원래 호가창은 그대로다") {
            book.remove(bidLow.orderId)

            book.bids shouldContainExactly listOf(bidHighFirst, bidHighSecond, bidLow)
        }

        test("최우선 매수가가 최우선 매도가 이상이면 호가창이 될 수 없다") {
            shouldThrow<IllegalArgumentException> {
                EngineFixtures.book(
                    EngineFixtures.buy(number = 1, price = 12_350, quantity = 1),
                    EngineFixtures.sell(number = 2, price = 12_350, quantity = 1),
                )
            }
        }

        test("OPEN 이 아니거나 다른 종목이거나 순서가 틀린 주문은 호가창에 둘 수 없다") {
            shouldThrow<IllegalArgumentException> { EngineFixtures.book(bidLow.cancel()) }
            shouldThrow<IllegalArgumentException> { EngineFixtures.book(bidLow.fill(Quantity(5))) }
            shouldThrow<IllegalArgumentException> { EngineFixtures.book(bidLow.copy(symbol = Symbol("TRDB"))) }
            shouldThrow<IllegalArgumentException> { book.copy(bids = listOf(bidLow, bidHighFirst)) }
            shouldThrow<IllegalArgumentException> { book.copy(bids = listOf(bidHighSecond, bidHighFirst)) }
            shouldThrow<IllegalArgumentException> { book.copy(asks = listOf(askHigh, askLowFirst)) }
            shouldThrow<IllegalArgumentException> { book.copy(bids = listOf(askHigh)) }
            shouldThrow<IllegalArgumentException> { EngineFixtures.book(bidLow, bidLow) }
        }
    })
