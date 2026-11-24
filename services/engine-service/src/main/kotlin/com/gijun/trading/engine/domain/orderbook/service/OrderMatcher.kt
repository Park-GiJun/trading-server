package com.gijun.trading.engine.domain.orderbook.service

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.engine.domain.orderbook.model.BookOrderModel
import com.gijun.trading.engine.domain.orderbook.model.OrderBookModel
import com.gijun.trading.engine.domain.trade.model.TradeModel
import java.time.Instant

object OrderMatcher {
    fun match(
        book: OrderBookModel,
        incoming: BookOrderModel,
        nextSequence: EngineSequence,
        executedAt: Instant,
    ): MatchResult {
        require(incoming.symbol == book.symbol) { "다른 종목의 주문이다: ${incoming.symbol} / ${book.symbol}" }
        require(incoming.isOpen() && incoming.remainingQuantity == incoming.quantity) {
            "들어온 주문은 아직 체결되지 않은 OPEN 주문이어야 한다: ${incoming.orderId} ${incoming.status}"
        }
        require(!book.contains(incoming.orderId)) { "이미 호가창에 있는 주문이다: ${incoming.orderId}" }
        require(book.openOrders().all { it.sequence < incoming.sequence }) {
            "들어온 주문의 시퀀스는 호가창의 어느 주문보다 뒤여야 한다: ${incoming.orderId} ${incoming.sequence}"
        }
        require(incoming.sequence < nextSequence) { "체결 시퀀스는 들어온 주문의 시퀀스보다 뒤여야 한다: ${incoming.sequence} / $nextSequence" }

        val opposite = book.side(incoming.side.opposite())
        val trades = mutableListOf<TradeModel>()
        val makers = mutableListOf<BookOrderModel>()
        var taker = incoming
        var sequence = nextSequence
        var lastSequence = incoming.sequence

        for (maker in opposite) {
            if (!taker.isOpen() || !taker.crosses(maker)) break
            val quantity = minOf(taker.remainingQuantity, maker.remainingQuantity)
            val (buy, sell) = if (taker.side == Side.BUY) taker to maker else maker to taker
            trades +=
                TradeModel(
                    tradeId = TradeId.of(book.symbol, sequence),
                    symbol = book.symbol,
                    sequence = sequence,
                    price = maker.price,
                    quantity = quantity,
                    buyOrderId = buy.orderId,
                    sellOrderId = sell.orderId,
                    buyerUserId = buy.userId,
                    sellerUserId = sell.userId,
                    makerSide = maker.side,
                    executedAt = executedAt,
                )
            makers += maker.fill(quantity)
            taker = taker.fill(quantity)
            lastSequence = sequence
            sequence = sequence.next()
        }

        val remainingOpposite = makers.filter { it.isOpen() } + opposite.drop(makers.size)
        val own = if (taker.isOpen()) rest(book.side(incoming.side), taker) else book.side(incoming.side)
        val matched =
            when (incoming.side) {
                Side.BUY -> OrderBookModel(symbol = book.symbol, bids = own, asks = remainingOpposite)
                Side.SELL -> OrderBookModel(symbol = book.symbol, bids = remainingOpposite, asks = own)
            }

        return MatchResult(book = matched, trades = trades, incoming = taker, makers = makers, lastSequence = lastSequence)
    }

    private fun rest(
        side: List<BookOrderModel>,
        order: BookOrderModel,
    ): List<BookOrderModel> {
        val priority = if (order.side == Side.BUY) OrderBookModel.BID_PRIORITY else OrderBookModel.ASK_PRIORITY
        val index = side.indexOfFirst { priority.compare(order, it) < 0 }.let { if (it < 0) side.size else it }
        return side.subList(0, index) + order + side.subList(index, side.size)
    }

    private fun Side.opposite(): Side =
        when (this) {
            Side.BUY -> Side.SELL
            Side.SELL -> Side.BUY
        }
}
