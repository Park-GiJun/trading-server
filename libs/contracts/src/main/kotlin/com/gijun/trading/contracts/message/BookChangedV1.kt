package com.gijun.trading.contracts.message

import com.gijun.trading.contracts.vo.BookLevel
import com.gijun.trading.contracts.vo.EngineSequence
import com.gijun.trading.contracts.vo.Symbol

data class BookChangedV1(
    val symbol: Symbol,
    val sequence: EngineSequence,
    val bids: List<BookLevel>,
    val asks: List<BookLevel>,
) {
    init {
        require(bids.size <= DEPTH) { "bids 는 $DEPTH 줄까지다: ${bids.size}" }
        require(asks.size <= DEPTH) { "asks 는 $DEPTH 줄까지다: ${asks.size}" }
        require(bids.zipWithNext().all { (higher, lower) -> higher.price > lower.price }) { "bids 는 높은 가격부터 겹치지 않아야 한다: $bids" }
        require(asks.zipWithNext().all { (lower, higher) -> lower.price < higher.price }) { "asks 는 낮은 가격부터 겹치지 않아야 한다: $asks" }
        val bestBid = bids.firstOrNull()
        val bestAsk = asks.firstOrNull()
        require(bestBid == null || bestAsk == null || bestBid.price < bestAsk.price) {
            "최우선 매수가가 최우선 매도가보다 낮아야 한다: ${bestBid?.price} / ${bestAsk?.price}"
        }
    }

    companion object {
        const val DEPTH = 10
    }
}
