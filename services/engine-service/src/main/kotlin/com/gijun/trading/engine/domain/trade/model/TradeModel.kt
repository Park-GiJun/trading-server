package com.gijun.trading.engine.domain.trade.model

import com.gijun.trading.contracts.vo.Amount
import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.TradeId
import com.gijun.trading.contracts.vo.UserId
import java.time.Instant

data class TradeModel(
    val tradeId: TradeId,
    val symbol: Symbol,
    val sequence: EngineSequence,
    val price: Price,
    val quantity: Quantity,
    val buyOrderId: OrderId,
    val sellOrderId: OrderId,
    val buyerUserId: UserId,
    val sellerUserId: UserId,
    val makerSide: Side,
    val executedAt: Instant,
) {
    init {
        require(tradeId == TradeId.of(symbol, sequence)) { "tradeId 는 <symbol>-<sequence> 여야 한다: $tradeId / $symbol-$sequence" }
        require(quantity.isPositive()) { "체결 수량은 0보다 커야 한다: $tradeId $quantity" }
        require(buyOrderId != sellOrderId) { "매수 주문과 매도 주문은 달라야 한다: $tradeId $buyOrderId" }
    }

    fun amount(): Amount = price * quantity
}
