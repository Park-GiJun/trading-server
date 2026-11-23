package com.gijun.trading.client.demo

import com.gijun.trading.client.contract.ApiErrorCode
import com.gijun.trading.client.contract.HoldRejectReason
import com.gijun.trading.client.contract.OrderStatus
import com.gijun.trading.client.contract.Side
import com.gijun.trading.client.contract.TickSizes
import com.gijun.trading.client.contract.TradingRules
import com.gijun.trading.client.core.api.ApiException
import com.gijun.trading.client.core.model.Account
import com.gijun.trading.client.core.model.AccountSummary
import com.gijun.trading.client.core.model.BookLevel
import com.gijun.trading.client.core.model.Candle
import com.gijun.trading.client.core.model.Holding
import com.gijun.trading.client.core.model.LedgerEntry
import com.gijun.trading.client.core.model.LedgerType
import com.gijun.trading.client.core.model.Listing
import com.gijun.trading.client.core.model.Order
import com.gijun.trading.client.core.model.OrderBook
import com.gijun.trading.client.core.model.OrderRules
import com.gijun.trading.client.core.model.PlaceOrderRequest
import com.gijun.trading.client.core.model.Quote
import com.gijun.trading.client.core.model.StockSummary
import com.gijun.trading.client.core.model.Trade
import com.gijun.trading.client.core.model.isActive
import kotlin.random.Random

class DemoExchange(
    private val seed: Int,
    startAt: Long,
    restored: DemoSnapshot? = null,
) {
    private val random = Random(seed)
    private val markets = DemoListings.ALL.associate { it.symbol to MarketState(it) }
    private val holdings = LinkedHashMap<String, Holding>()
    private val orders = mutableListOf<Order>()
    private val ledger = mutableListOf<LedgerEntry>()
    private var availableCash = GRANT_CASH
    private var reservedCash = 0L
    private var orderCount = 0

    var revision = 0L
        private set

    init {
        val kept = restored?.takeIf { it.version == DemoSnapshot.VERSION && it.seed == seed && it.isConsistent() }
        if (kept != null) {
            availableCash = kept.availableCash
            reservedCash = kept.reservedCash
            orderCount = kept.orderCount
            kept.holdings.forEach { holdings[it.symbol] = it }
            orders += kept.orders
            ledger += kept.ledger
        } else {
            record(LedgerType.GRANT, null, GRANT_CASH, 0, GRANT_REFERENCE, startAt)
        }
        markets.values.forEach { market ->
            val listing = market.listing
            if (kept == null) {
                holdings[listing.symbol] =
                    Holding(listing.symbol, GRANT_QUANTITY, 0, listing.referencePrice * GRANT_QUANTITY)
                record(LedgerType.GRANT, listing.symbol, 0, GRANT_QUANTITY, GRANT_REFERENCE, startAt)
            }
            val firstBucket = startAt / MINUTE_MILLIS * MINUTE_MILLIS - HISTORY_MINUTES * MINUTE_MILLIS
            repeat(HISTORY_MINUTES) { minute ->
                repeat(HISTORY_TRADES_PER_MINUTE) { index ->
                    val at = firstBucket + minute * MINUTE_MILLIS + index * (MINUTE_MILLIS / HISTORY_TRADES_PER_MINUTE)
                    marketTrade(market, at)
                }
            }
            rebuildBook(market)
        }
    }

    fun tick(now: Long) {
        markets.values.forEach { market ->
            repeat(random.nextInt(MAX_TRADES_PER_TICK + 1)) {
                val trade = marketTrade(market, now)
                fillResting(market, trade, now)
            }
            rebuildBook(market)
        }
    }

    fun stocks(): List<StockSummary> = markets.values.map { it.summary() }

    fun stock(symbol: String): StockSummary = market(symbol).summary()

    fun orderBook(symbol: String): OrderBook {
        val market = market(symbol)
        val own = orders.filter { it.symbol == symbol && it.status.isActive }
        return OrderBook(
            symbol = symbol,
            asks = levels(market.asks, own.filter { it.side == Side.SELL }).sortedBy { it.price }.take(BOOK_DEPTH),
            bids = levels(market.bids, own.filter { it.side == Side.BUY }).sortedByDescending { it.price }.take(BOOK_DEPTH),
        )
    }

    fun candles(symbol: String): List<Candle> = market(symbol).candles.toList()

    fun trades(symbol: String): List<Trade> = market(symbol).trades.toList().asReversed()

    fun account(): AccountSummary =
        AccountSummary(
            account = Account(availableCash, reservedCash),
            holdings = holdings.values.filter { it.quantity > 0 },
        )

    fun ledger(): List<LedgerEntry> = ledger.toList().asReversed()

    fun orders(): List<Order> = orders.toList().asReversed()

    fun snapshot(): DemoSnapshot =
        DemoSnapshot(
            version = DemoSnapshot.VERSION,
            seed = seed,
            availableCash = availableCash,
            reservedCash = reservedCash,
            orderCount = orderCount,
            holdings = holdings.values.toList(),
            orders = orders.toList(),
            ledger = ledger.toList(),
        )

    fun placeOrder(
        request: PlaceOrderRequest,
        now: Long,
    ): Order {
        val market = market(request.symbol)
        OrderRules.violation(request.price, request.quantity)?.let { throw ApiException(ApiErrorCode.INVALID_ORDER, it) }
        orderCount += 1
        revision += 1
        val order =
            Order(
                orderId = "demo-" + orderCount.toString().padStart(ORDER_ID_DIGITS, '0'),
                symbol = request.symbol,
                side = request.side,
                price = request.price,
                quantity = request.quantity,
                filledQuantity = 0,
                cancelledQuantity = 0,
                status = OrderStatus.OPEN,
                rejectReason = null,
                createdAt = now,
                updatedAt = now,
            )
        val rejectReason = hold(order)
        if (rejectReason != null) {
            val rejected = order.copy(status = OrderStatus.REJECTED, rejectReason = rejectReason)
            orders += rejected
            return rejected
        }
        orders += order
        cross(market, order.orderId, now)
        rebuildBook(market)
        return order(order.orderId)
    }

    fun cancelOrder(
        orderId: String,
        now: Long,
    ): Order {
        val order = orders.firstOrNull { it.orderId == orderId } ?: throw ApiException(ApiErrorCode.ORDER_NOT_FOUND, "주문을 찾을 수 없습니다")
        if (!order.status.isActive) throw ApiException(ApiErrorCode.ORDER_NOT_CANCELLABLE, "이미 끝난 주문은 취소할 수 없습니다")
        val remaining = order.remainingQuantity
        revision += 1
        when (order.side) {
            Side.BUY -> {
                val amount = order.price * remaining
                reservedCash -= amount
                availableCash += amount
            }

            Side.SELL -> {
                val holding = holding(order.symbol)
                holdings[order.symbol] =
                    holding.copy(
                        availableQuantity = holding.availableQuantity + remaining,
                        reservedQuantity = holding.reservedQuantity - remaining,
                    )
            }
        }
        val cancelled = order.copy(cancelledQuantity = remaining, status = OrderStatus.CANCELLED, updatedAt = now)
        replace(cancelled)
        return cancelled
    }

    private fun market(symbol: String): MarketState =
        markets[symbol] ?: throw ApiException(ApiErrorCode.LISTING_NOT_FOUND, "종목을 찾을 수 없습니다: $symbol")

    private fun order(orderId: String): Order = orders.first { it.orderId == orderId }

    private fun holding(symbol: String): Holding = holdings[symbol] ?: Holding(symbol, 0, 0, 0)

    private fun replace(order: Order) {
        orders[orders.indexOfFirst { it.orderId == order.orderId }] = order
    }

    private fun hold(order: Order): String? =
        when (order.side) {
            Side.BUY -> {
                val amount = order.price * order.quantity
                if (availableCash < amount) {
                    HoldRejectReason.INSUFFICIENT_CASH.name
                } else {
                    availableCash -= amount
                    reservedCash += amount
                    null
                }
            }

            Side.SELL -> {
                val holding = holding(order.symbol)
                if (holding.availableQuantity < order.quantity) {
                    HoldRejectReason.INSUFFICIENT_QUANTITY.name
                } else {
                    holdings[order.symbol] =
                        holding.copy(
                            availableQuantity = holding.availableQuantity - order.quantity,
                            reservedQuantity = holding.reservedQuantity + order.quantity,
                        )
                    null
                }
            }
        }

    private fun cross(
        market: MarketState,
        orderId: String,
        now: Long,
    ) {
        val side = order(orderId).side
        val opposite = if (side == Side.BUY) market.asks else market.bids
        val best = if (side == Side.BUY) opposite.sortedBy { it.price } else opposite.sortedByDescending { it.price }
        for (level in best) {
            val current = order(orderId)
            if (current.remainingQuantity == 0L) break
            val crosses = if (side == Side.BUY) level.price <= current.price else level.price >= current.price
            if (!crosses) break
            val quantity = minOf(current.remainingQuantity, level.quantity)
            level.quantity -= quantity
            applyFill(orderId, quantity, level.price, now)
            recordTrade(market, level.price, quantity, side, now)
        }
        opposite.removeAll { it.quantity == 0L }
    }

    private fun fillResting(
        market: MarketState,
        trade: Trade,
        now: Long,
    ) {
        var left = trade.quantity
        orders
            .filter { it.symbol == market.listing.symbol && it.status.isActive }
            .filter { if (it.side == Side.BUY) trade.price <= it.price else trade.price >= it.price }
            .sortedWith(restingPriority())
            .forEach { resting ->
                if (left == 0L) return
                val quantity = minOf(left, resting.remainingQuantity)
                left -= quantity
                applyFill(resting.orderId, quantity, resting.price, now)
            }
    }

    private fun restingPriority(): Comparator<Order> =
        Comparator { a, b ->
            val byPrice = if (a.side == Side.BUY) b.price.compareTo(a.price) else a.price.compareTo(b.price)
            if (byPrice != 0) byPrice else a.createdAt.compareTo(b.createdAt)
        }

    private fun applyFill(
        orderId: String,
        quantity: Long,
        tradePrice: Long,
        now: Long,
    ) {
        val order = order(orderId)
        val filled = order.filledQuantity + quantity
        revision += 1
        val status = if (filled + order.cancelledQuantity == order.quantity) OrderStatus.FILLED else OrderStatus.PARTIALLY_FILLED
        replace(order.copy(filledQuantity = filled, status = status, updatedAt = now))
        val holding = holding(order.symbol)
        when (order.side) {
            Side.BUY -> {
                reservedCash -= order.price * quantity
                availableCash += (order.price - tradePrice) * quantity
                holdings[order.symbol] =
                    holding.copy(
                        availableQuantity = holding.availableQuantity + quantity,
                        costBasis = holding.costBasis + tradePrice * quantity,
                    )
                record(LedgerType.BUY, order.symbol, -tradePrice * quantity, quantity, orderId, now)
            }

            Side.SELL -> {
                val removed = if (quantity == holding.quantity) holding.costBasis else holding.costBasis * quantity / holding.quantity
                availableCash += tradePrice * quantity
                holdings[order.symbol] =
                    holding.copy(
                        reservedQuantity = holding.reservedQuantity - quantity,
                        costBasis = holding.costBasis - removed,
                    )
                record(LedgerType.SELL, order.symbol, tradePrice * quantity, -quantity, orderId, now)
            }
        }
    }

    private fun marketTrade(
        market: MarketState,
        now: Long,
    ): Trade {
        val listing = market.listing
        val band = listing.referencePrice / DRIFT_BAND_DIVISOR
        val drift =
            when {
                market.lastPrice > listing.referencePrice + band -> -1
                market.lastPrice < listing.referencePrice - band -> 1
                else -> 0
            }
        val pull = if (random.nextInt(DRIFT_ODDS) == 0) drift else 0
        val steps = random.nextInt(-MAX_STEP, MAX_STEP + 1) + pull
        val price = TickSizes.step(market.lastPrice, steps)
        val quantity = random.nextLong(1, MAX_TRADE_QUANTITY + 1)
        val takerSide = if (random.nextBoolean()) Side.BUY else Side.SELL
        return recordTrade(market, price, quantity, takerSide, now)
    }

    private fun recordTrade(
        market: MarketState,
        price: Long,
        quantity: Long,
        takerSide: Side,
        now: Long,
    ): Trade {
        market.sequence += 1
        val trade = Trade("${market.listing.symbol}-${market.sequence}", market.listing.symbol, price, quantity, takerSide, now)
        market.trades += trade
        if (market.trades.size > TRADE_TAPE_SIZE) market.trades.removeAt(0)
        market.lastPrice = price
        if (market.dayVolume == 0L) market.dayOpen = price
        market.dayHigh = maxOf(market.dayHigh, price)
        market.dayLow = if (market.dayVolume == 0L) price else minOf(market.dayLow, price)
        market.dayVolume += quantity
        val bucket = now / MINUTE_MILLIS * MINUTE_MILLIS
        val last = market.candles.lastOrNull()
        if (last != null && last.bucketStart == bucket) {
            market.candles[market.candles.lastIndex] =
                last.copy(high = maxOf(last.high, price), low = minOf(last.low, price), close = price, volume = last.volume + quantity)
        } else {
            market.candles += Candle(bucket, price, price, price, price, quantity)
            if (market.candles.size > CANDLE_LIMIT) market.candles.removeAt(0)
        }
        return trade
    }

    private fun rebuildBook(market: MarketState) {
        market.asks.clear()
        market.bids.clear()
        var ask = market.lastPrice
        var bid = market.lastPrice
        for (step in 1..BOOK_DEPTH) {
            ask = TickSizes.up(ask)
            market.asks += LevelState(ask, random.nextLong(MIN_LEVEL_QUANTITY, MAX_LEVEL_QUANTITY + 1))
            val lower = TickSizes.down(bid)
            if (lower < bid) {
                bid = lower
                market.bids += LevelState(bid, random.nextLong(MIN_LEVEL_QUANTITY, MAX_LEVEL_QUANTITY + 1))
            }
        }
    }

    private fun levels(
        synthetic: List<LevelState>,
        own: List<Order>,
    ): List<BookLevel> {
        val ownByPrice = own.groupBy { it.price }.mapValues { (_, list) -> list.sumOf { it.remainingQuantity } }
        val prices = (synthetic.map { it.price } + ownByPrice.keys).distinct()
        return prices.map { price ->
            val ownQuantity = ownByPrice[price] ?: 0
            BookLevel(price, (synthetic.firstOrNull { it.price == price }?.quantity ?: 0) + ownQuantity, ownQuantity)
        }
    }

    private fun record(
        type: LedgerType,
        symbol: String?,
        cashDelta: Long,
        quantityDelta: Long,
        referenceId: String,
        now: Long,
    ) {
        ledger += LedgerEntry(ledger.size + 1L, type, symbol, cashDelta, quantityDelta, referenceId, now)
    }

    private class LevelState(
        val price: Long,
        var quantity: Long,
    )

    private class MarketState(
        val listing: Listing,
    ) {
        var lastPrice = listing.referencePrice
        var dayOpen = listing.referencePrice
        var dayHigh = listing.referencePrice
        var dayLow = listing.referencePrice
        var dayVolume = 0L
        var sequence = 0L
        val candles = mutableListOf<Candle>()
        val trades = mutableListOf<Trade>()
        val asks = mutableListOf<LevelState>()
        val bids = mutableListOf<LevelState>()

        fun summary(): StockSummary = StockSummary(listing, Quote(lastPrice, dayOpen, dayHigh, dayLow, dayVolume))
    }

    companion object {
        const val GRANT_CASH = 10_000_000L
        const val GRANT_QUANTITY = 100L
        const val BOOK_DEPTH = TradingRules.BOOK_DEPTH
        private const val GRANT_REFERENCE = "계좌 개설"
        private const val MINUTE_MILLIS = 60_000L
        private const val HISTORY_MINUTES = 90
        private const val HISTORY_TRADES_PER_MINUTE = 3
        private const val MAX_TRADES_PER_TICK = 2
        private const val MAX_STEP = 2
        private const val MAX_TRADE_QUANTITY = 40L
        private const val MIN_LEVEL_QUANTITY = 5L
        private const val MAX_LEVEL_QUANTITY = 180L
        private const val DRIFT_BAND_DIVISOR = 8
        private const val DRIFT_ODDS = 3
        private const val TRADE_TAPE_SIZE = 30
        private const val CANDLE_LIMIT = 120
        private const val ORDER_ID_DIGITS = 6
    }
}
