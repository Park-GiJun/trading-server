package com.gijun.trading.engine.domain.orderbook.service

import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.engine.domain.orderbook.model.BookOrderModel
import com.gijun.trading.engine.domain.orderbook.model.OrderBookModel
import com.gijun.trading.engine.domain.trade.model.TradeModel

data class MatchResult(
    val book: OrderBookModel,
    val trades: List<TradeModel>,
    val incoming: BookOrderModel,
    val makers: List<BookOrderModel>,
    val lastSequence: EngineSequence,
) {
    val restingOrder: BookOrderModel? get() = incoming.takeIf { it.isOpen() }
}
