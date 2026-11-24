package com.gijun.trading.engine.domain.orderbook.model

import com.gijun.trading.contracts.vo.BookLevel
import com.gijun.trading.contracts.vo.OrderId
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol

data class OrderBookModel(
    val symbol: Symbol,
    val bids: List<BookOrderModel>,
    val asks: List<BookOrderModel>,
) {
    init {
        val orders = bids + asks
        require(orders.all { it.symbol == symbol }) { "호가창의 주문은 모두 $symbol 이어야 한다" }
        require(orders.all { it.isOpen() }) { "호가창에는 OPEN 주문만 있다: $symbol" }
        require(bids.all { it.side == Side.BUY } && asks.all { it.side == Side.SELL }) { "매수는 bids, 매도는 asks 에 있어야 한다: $symbol" }
        require(orders.map { it.orderId }.distinct().size == orders.size) { "호가창에 같은 주문이 두 번 있다: $symbol" }
        require(orders.map { it.sequence }.distinct().size == orders.size) { "호가창에 같은 시퀀스가 두 번 있다: $symbol" }
        require(bids.zipWithNext().all { (first, second) -> BID_PRIORITY.compare(first, second) < 0 }) {
            "bids 는 높은 가격, 같은 가격이면 앞선 시퀀스부터다: $symbol"
        }
        require(asks.zipWithNext().all { (first, second) -> ASK_PRIORITY.compare(first, second) < 0 }) {
            "asks 는 낮은 가격, 같은 가격이면 앞선 시퀀스부터다: $symbol"
        }
        val bestBid = bids.firstOrNull()
        val bestAsk = asks.firstOrNull()
        require(bestBid == null || bestAsk == null || bestBid.price < bestAsk.price) {
            "최우선 매수가가 최우선 매도가보다 낮아야 한다: $symbol ${bestBid?.price} / ${bestAsk?.price}"
        }
    }

    fun openOrders(): List<BookOrderModel> = bids + asks

    fun find(orderId: OrderId): BookOrderModel? = openOrders().firstOrNull { it.orderId == orderId }

    fun contains(orderId: OrderId): Boolean = find(orderId) != null

    fun side(side: Side): List<BookOrderModel> =
        when (side) {
            Side.BUY -> bids
            Side.SELL -> asks
        }

    fun bidLevels(depth: Int = DEPTH): List<BookLevel> = levels(bids, depth)

    fun askLevels(depth: Int = DEPTH): List<BookLevel> = levels(asks, depth)

    fun remove(orderId: OrderId): OrderBookModel {
        require(contains(orderId)) { "호가창에 없는 주문이다: $symbol $orderId" }
        return copy(bids = bids.filterNot { it.orderId == orderId }, asks = asks.filterNot { it.orderId == orderId })
    }

    private fun levels(
        orders: List<BookOrderModel>,
        depth: Int,
    ): List<BookLevel> {
        require(depth >= 0) { "depth 는 음수일 수 없다: $depth" }
        val levels = mutableListOf<BookLevel>()
        for (order in orders) {
            val last = levels.lastOrNull()
            if (last != null && last.price == order.price) {
                levels[levels.lastIndex] = BookLevel(last.price, last.quantity + order.remainingQuantity)
            } else {
                if (levels.size == depth) break
                levels += BookLevel(order.price, order.remainingQuantity)
            }
        }
        return levels
    }

    companion object {
        const val DEPTH = 10

        val BID_PRIORITY: Comparator<BookOrderModel> =
            compareByDescending<BookOrderModel> { it.price }.thenBy { it.sequence }
        val ASK_PRIORITY: Comparator<BookOrderModel> =
            compareBy<BookOrderModel> { it.price }.thenBy { it.sequence }

        fun empty(symbol: Symbol): OrderBookModel = OrderBookModel(symbol = symbol, bids = emptyList(), asks = emptyList())

        fun restore(
            symbol: Symbol,
            openOrders: List<BookOrderModel>,
        ): OrderBookModel =
            OrderBookModel(
                symbol = symbol,
                bids = openOrders.filter { it.side == Side.BUY }.sortedWith(BID_PRIORITY),
                asks = openOrders.filter { it.side == Side.SELL }.sortedWith(ASK_PRIORITY),
            )
    }
}
