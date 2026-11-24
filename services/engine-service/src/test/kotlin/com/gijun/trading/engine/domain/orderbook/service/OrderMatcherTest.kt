package com.gijun.trading.engine.domain.orderbook.service

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.engine.domain.EngineFixtures
import com.gijun.trading.engine.domain.orderbook.enums.BookOrderStatus
import com.gijun.trading.engine.domain.orderbook.model.BookOrderModel
import com.gijun.trading.engine.domain.orderbook.model.OrderBookModel
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class OrderMatcherTest :
    FunSpec({
        val now = EngineFixtures.NOW

        fun match(
            book: OrderBookModel,
            incoming: BookOrderModel,
        ): MatchResult = OrderMatcher.match(book, incoming, incoming.sequence.next(), now)

        test("빈 호가창에 들어온 주문은 체결 없이 도착 시퀀스 그대로 오른다") {
            val incoming = EngineFixtures.buy(number = 1, price = 12_340, quantity = 10)

            val result = match(OrderBookModel.empty(EngineFixtures.SYMBOL), incoming)

            result.trades shouldBe emptyList()
            result.makers shouldBe emptyList()
            result.incoming shouldBe incoming
            result.restingOrder shouldBe incoming
            result.lastSequence shouldBe EngineSequence(1)
            result.book.bids shouldContainExactly listOf(incoming)
            result.book.asks shouldBe emptyList()
        }

        test("가격이 맞지 않으면 체결하지 않고 호가창에 오른다") {
            val ask = EngineFixtures.sell(number = 1, price = 12_340, quantity = 10)
            val incoming = EngineFixtures.buy(number = 2, price = 12_330, quantity = 10)

            val result = match(EngineFixtures.book(ask), incoming)

            result.trades shouldBe emptyList()
            result.book.bids shouldContainExactly listOf(incoming)
            result.book.asks shouldContainExactly listOf(ask)
            result.lastSequence shouldBe EngineSequence(2)
        }

        test("가격과 수량이 꼭 맞으면 둘 다 FILLED 이고 호가창이 빈다") {
            val ask = EngineFixtures.sell(number = 1, price = 12_340, quantity = 10)
            val incoming = EngineFixtures.buy(number = 2, price = 12_340, quantity = 10)

            val result = match(EngineFixtures.book(ask), incoming)

            val trade = result.trades.single()
            trade.tradeId shouldBe TradeId("TRDA-3")
            trade.sequence shouldBe EngineSequence(3)
            trade.price shouldBe Price(12_340)
            trade.quantity shouldBe Quantity(10)
            trade.buyOrderId shouldBe incoming.orderId
            trade.sellOrderId shouldBe ask.orderId
            trade.buyerUserId shouldBe incoming.userId
            trade.sellerUserId shouldBe ask.userId
            trade.makerSide shouldBe Side.SELL
            trade.executedAt shouldBe now
            result.incoming.status shouldBe BookOrderStatus.FILLED
            result.makers.single().status shouldBe BookOrderStatus.FILLED
            result.restingOrder shouldBe null
            result.lastSequence shouldBe EngineSequence(3)
            result.book shouldBe OrderBookModel.empty(EngineFixtures.SYMBOL)
        }

        test("체결가는 들어온 주문의 가격이 아니라 먼저 있던 주문의 가격이다") {
            val ask = EngineFixtures.sell(number = 1, price = 12_340, quantity = 10)
            val bid = EngineFixtures.buy(number = 1, price = 12_340, quantity = 10)

            match(EngineFixtures.book(ask), EngineFixtures.buy(number = 2, price = 12_400, quantity = 10))
                .trades
                .single()
                .price shouldBe Price(12_340)
            match(EngineFixtures.book(bid), EngineFixtures.sell(number = 2, price = 12_300, quantity = 10))
                .trades
                .single()
                .price shouldBe Price(12_340)
        }

        test("매도가 들어와 매수 호가와 맞으면 maker 는 매수 쪽이다") {
            val bid = EngineFixtures.buy(number = 1, price = 12_340, quantity = 10)
            val incoming = EngineFixtures.sell(number = 2, price = 12_340, quantity = 10)

            val trade = match(EngineFixtures.book(bid), incoming).trades.single()

            trade.makerSide shouldBe Side.BUY
            trade.buyOrderId shouldBe bid.orderId
            trade.sellOrderId shouldBe incoming.orderId
        }

        test("들어온 주문이 더 크면 남은 수량이 도착 시퀀스 그대로 호가창에 오른다") {
            val ask = EngineFixtures.sell(number = 1, price = 12_340, quantity = 4)
            val incoming = EngineFixtures.buy(number = 2, price = 12_340, quantity = 10)

            val result = match(EngineFixtures.book(ask), incoming)

            result.trades.single().quantity shouldBe Quantity(4)
            result.incoming.status shouldBe BookOrderStatus.OPEN
            result.incoming.remainingQuantity shouldBe Quantity(6)
            result.incoming.sequence shouldBe EngineSequence(2)
            result.restingOrder shouldBe result.incoming
            result.book.bids shouldContainExactly listOf(result.incoming)
            result.book.asks shouldBe emptyList()
        }

        test("먼저 있던 주문이 더 크면 남은 수량이 맨 앞자리를 지킨다") {
            val first = EngineFixtures.sell(number = 1, price = 12_340, quantity = 10)
            val second = EngineFixtures.sell(number = 2, price = 12_340, quantity = 5)
            val incoming = EngineFixtures.buy(number = 3, price = 12_340, quantity = 4)

            val result = match(EngineFixtures.book(first, second), incoming)

            result.incoming.status shouldBe BookOrderStatus.FILLED
            result.makers shouldContainExactly listOf(first.fill(Quantity(4)))
            result.book.asks shouldContainExactly listOf(first.fill(Quantity(4)), second)
            result.book.bids shouldBe emptyList()
        }

        test("가격 우선, 같은 가격이면 먼저 도착한 순서로 여러 주문과 체결하고 체결마다 시퀀스를 하나씩 쓴다") {
            val firstAtBest = EngineFixtures.sell(number = 1, price = 12_340, quantity = 3)
            val secondAtBest = EngineFixtures.sell(number = 2, price = 12_340, quantity = 3)
            val next = EngineFixtures.sell(number = 3, price = 12_350, quantity = 5)
            val far = EngineFixtures.sell(number = 4, price = 12_360, quantity = 5)
            val incoming = EngineFixtures.buy(number = 5, price = 12_350, quantity = 10)

            val result = match(EngineFixtures.book(far, next, secondAtBest, firstAtBest), incoming)

            result.trades.map { it.tradeId.value } shouldContainExactly listOf("TRDA-6", "TRDA-7", "TRDA-8")
            result.trades.map { it.sellOrderId } shouldContainExactly listOf(firstAtBest.orderId, secondAtBest.orderId, next.orderId)
            result.trades.map { it.price } shouldContainExactly listOf(Price(12_340), Price(12_340), Price(12_350))
            result.trades.map { it.quantity } shouldContainExactly listOf(Quantity(3), Quantity(3), Quantity(4))
            result.lastSequence shouldBe EngineSequence(8)
            result.incoming.status shouldBe BookOrderStatus.FILLED
            result.makers.map { it.status } shouldContainExactly
                listOf(BookOrderStatus.FILLED, BookOrderStatus.FILLED, BookOrderStatus.OPEN)
            result.book.asks shouldContainExactly listOf(next.fill(Quantity(4)), far)
            result.book.bids shouldBe emptyList()
        }

        test("지정가를 넘는 호가와는 체결하지 않고 남은 수량이 호가창에 오른다") {
            val best = EngineFixtures.sell(number = 1, price = 12_340, quantity = 3)
            val beyond = EngineFixtures.sell(number = 2, price = 12_350, quantity = 5)
            val incoming = EngineFixtures.buy(number = 3, price = 12_340, quantity = 10)

            val result = match(EngineFixtures.book(best, beyond), incoming)

            result.trades.map { it.quantity } shouldContainExactly listOf(Quantity(3))
            result.book.bids shouldContainExactly listOf(incoming.fill(Quantity(3)))
            result.book.asks shouldContainExactly listOf(beyond)
        }

        test("호가창에 오르는 주문은 같은 가격의 먼저 온 주문 뒤, 더 나쁜 가격의 주문 앞에 선다") {
            val sameFirst = EngineFixtures.buy(number = 1, price = 12_340, quantity = 1)
            val worse = EngineFixtures.buy(number = 2, price = 12_330, quantity = 1)
            val incoming = EngineFixtures.buy(number = 3, price = 12_340, quantity = 1)
            val best = EngineFixtures.buy(number = 4, price = 12_350, quantity = 1)

            val afterIncoming = match(EngineFixtures.book(sameFirst, worse), incoming).book
            val afterBest = match(afterIncoming, best).book

            afterIncoming.bids shouldContainExactly listOf(sameFirst, incoming, worse)
            afterBest.bids shouldContainExactly listOf(best, sameFirst, incoming, worse)
        }

        test("매도도 같은 규칙으로 호가창에 선다") {
            val sameFirst = EngineFixtures.sell(number = 1, price = 12_340, quantity = 1)
            val worse = EngineFixtures.sell(number = 2, price = 12_350, quantity = 1)
            val incoming = EngineFixtures.sell(number = 3, price = 12_340, quantity = 1)

            match(EngineFixtures.book(sameFirst, worse), incoming).book.asks shouldContainExactly listOf(sameFirst, incoming, worse)
        }

        test("같은 회원의 주문끼리도 체결한다") {
            val ask = EngineFixtures.sell(number = 1, price = 12_340, quantity = 10, user = 7)
            val incoming = EngineFixtures.buy(number = 2, price = 12_340, quantity = 10, user = 7)

            val trade = match(EngineFixtures.book(ask), incoming).trades.single()

            trade.buyerUserId shouldBe trade.sellerUserId
        }

        test("체결 수량의 합은 들어온 주문과 호가창에서 줄어든 수량과 같다") {
            val asks = (1..5).map { EngineFixtures.sell(number = it, price = 12_300L + it * 10, quantity = it * 2L) }
            val incoming = EngineFixtures.buy(number = 6, price = 12_340, quantity = 17)
            val book = EngineFixtures.book(*asks.toTypedArray())

            val result = match(book, incoming)

            val traded = result.trades.sumOf { it.quantity.value }
            traded shouldBe result.incoming.filledQuantity().value
            traded shouldBe book.asks.sumOf { it.remainingQuantity.value } - result.book.asks.sumOf { it.remainingQuantity.value }
            traded shouldBe result.makers.sumOf { it.filledQuantity().value }
            result.incoming.filledQuantity() + result.incoming.remainingQuantity shouldBe incoming.quantity
        }

        test("같은 입력이면 같은 결과이고 넘겨받은 호가창은 바뀌지 않는다") {
            val ask = EngineFixtures.sell(number = 1, price = 12_340, quantity = 4)
            val book = EngineFixtures.book(ask)
            val incoming = EngineFixtures.buy(number = 2, price = 12_340, quantity = 10)

            match(book, incoming) shouldBe match(book, incoming)
            book.asks shouldContainExactly listOf(ask)
            incoming.remainingQuantity shouldBe Quantity(10)
        }

        test("매칭한 호가창을 OPEN 주문에서 다시 만들어도 같다") {
            val asks = (1..5).map { EngineFixtures.sell(number = it, price = 12_300L + it * 10, quantity = it * 2L) }
            val bid = EngineFixtures.buy(number = 6, price = 12_300, quantity = 5)
            val incoming = EngineFixtures.buy(number = 7, price = 12_330, quantity = 20)

            val result = match(EngineFixtures.book(*asks.toTypedArray(), bid), incoming)

            OrderBookModel.restore(EngineFixtures.SYMBOL, result.book.openOrders().shuffled(java.util.Random(7))) shouldBe result.book
        }

        test("취소한 주문을 빼낸 호가창에서는 그 주문과 체결하지 않는다") {
            val first = EngineFixtures.sell(number = 1, price = 12_340, quantity = 5)
            val second = EngineFixtures.sell(number = 2, price = 12_340, quantity = 5)
            val incoming = EngineFixtures.buy(number = 3, price = 12_340, quantity = 5)

            val result = match(EngineFixtures.book(first, second).remove(first.orderId), incoming)

            result.trades.single().sellOrderId shouldBe second.orderId
        }

        test("잘못된 입력은 매칭하지 않는다") {
            val ask = EngineFixtures.sell(number = 2, price = 12_340, quantity = 10)
            val book = EngineFixtures.book(ask)
            val incoming = EngineFixtures.buy(number = 3, price = 12_340, quantity = 10)

            shouldThrow<IllegalArgumentException> { match(book, incoming.copy(symbol = Symbol("TRDB"))) }
            shouldThrow<IllegalArgumentException> { match(book, incoming.fill(Quantity(1))) }
            shouldThrow<IllegalArgumentException> { match(book, incoming.cancel()) }
            shouldThrow<IllegalArgumentException> { match(book, ask) }
            shouldThrow<IllegalArgumentException> { match(book, EngineFixtures.buy(number = 1, price = 12_340, quantity = 10)) }
            shouldThrow<IllegalArgumentException> { OrderMatcher.match(book, incoming, incoming.sequence, now) }
        }
    })
