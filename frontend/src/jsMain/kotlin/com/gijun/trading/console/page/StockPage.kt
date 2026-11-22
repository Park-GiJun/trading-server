package com.gijun.trading.console.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.trading.console.Backend
import com.gijun.trading.console.Router
import com.gijun.trading.console.Session
import com.gijun.trading.console.api.ApiException
import com.gijun.trading.console.format.Format
import com.gijun.trading.console.model.AccountSummary
import com.gijun.trading.console.model.BookLevel
import com.gijun.trading.console.model.Order
import com.gijun.trading.console.model.OrderBook
import com.gijun.trading.console.model.Side
import com.gijun.trading.console.model.StockSummary
import com.gijun.trading.console.model.Trade
import com.gijun.trading.console.nav.Route
import com.gijun.trading.console.ui.AppLink
import com.gijun.trading.console.ui.Avatar
import com.gijun.trading.console.ui.Badge
import com.gijun.trading.console.ui.Button
import com.gijun.trading.console.ui.ButtonVariant
import com.gijun.trading.console.ui.CandleChart
import com.gijun.trading.console.ui.Card
import com.gijun.trading.console.ui.Icon
import com.gijun.trading.console.ui.IconButton
import com.gijun.trading.console.ui.Load
import com.gijun.trading.console.ui.LoadView
import com.gijun.trading.console.ui.PageHeader
import com.gijun.trading.console.ui.Stat
import com.gijun.trading.console.ui.StateBlock
import com.gijun.trading.console.ui.Tone
import com.gijun.trading.console.ui.directionClass
import com.gijun.trading.console.ui.rememberLoad
import com.gijun.trading.console.ui.toast
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Table
import org.jetbrains.compose.web.dom.Tbody
import org.jetbrains.compose.web.dom.Td
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Th
import org.jetbrains.compose.web.dom.Thead
import org.jetbrains.compose.web.dom.Tr
import org.w3c.dom.HTMLElement
import org.w3c.dom.asList
import org.jetbrains.compose.web.dom.Button as HtmlButton

private const val BAR_SCALE = 100
private const val SHEET_MEDIA = "(max-width: 768px)"
private const val SHEET_LOCK_CLASS = "is-sheet-open"
private const val SHEET_FOCUSABLE =
    "a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), " +
        "[tabindex]:not([tabindex=\"-1\"])"
private const val BASIS_POINTS = 10_000L

@Composable
fun StockPage(symbol: String) {
    val stock = rememberLoad(symbol) { Backend.api.stock(symbol) }
    when (stock) {
        is Load.Loading -> LoadView(stock, "종목을 불러오는 중") {}
        is Load.Failed -> {
            PageHeader("없는 종목", symbol)
            Card {
                StateBlock("circle-help", "이 코드의 종목이 없습니다", "종목 목록에서 다시 골라 주세요.") {
                    Button("종목 목록", ButtonVariant.Primary, icon = "list") { Router.go(Route.MARKET_URL) }
                }
            }
        }
        is Load.Ready -> StockView(stock.value)
    }
}

@Composable
private fun StockView(stock: StockSummary) {
    val listing = stock.listing
    val symbol = listing.symbol
    val draft = remember(symbol) { OrderDraft(stock.quote.lastPrice) }
    val signedIn = Session.isSignedIn
    val book = rememberLoad(symbol) { Backend.api.orderBook(symbol) }
    val candles = rememberLoad(symbol) { Backend.api.candles(symbol) }
    val trades = rememberLoad(symbol) { Backend.api.trades(symbol) }
    val account =
        rememberLoad(symbol, signedIn) {
            if (signedIn) Backend.api.account() else AccountSummary(com.gijun.trading.console.model.Account(0, 0), emptyList())
        }
    val orders = rememberLoad(symbol, signedIn) { if (signedIn) Backend.api.orders() else emptyList() }
    var sheetOpen by remember(symbol) { mutableStateOf(false) }
    var sheetOpener by remember(symbol) { mutableStateOf<HTMLElement?>(null) }
    val openSheet = {
        if (!sheetOpen) {
            sheetOpener = document.activeElement.unsafeCast<HTMLElement?>()
            sheetOpen = true
        }
    }
    val closeSheet = {
        if (sheetOpen) {
            sheetOpen = false
            val opener = sheetOpener?.takeIf { it.isConnected }
            (opener ?: document.querySelector(".order-bar .ds-button").unsafeCast<HTMLElement?>())?.focus()
            sheetOpener = null
        }
    }
    LaunchedEffect(sheetOpen) {
        if (sheetOpen) document.querySelector(".order-sheet-close .ds-button").unsafeCast<HTMLElement?>()?.focus()
    }
    DisposableEffect(sheetOpen) {
        val root = document.documentElement
        if (sheetOpen) root?.classList?.add(SHEET_LOCK_CLASS)
        onDispose { root?.classList?.remove(SHEET_LOCK_CLASS) }
    }

    Div({ classes("stock-head") }) {
        AppLink(Route.MARKET_URL, "page-back") {
            Icon("chevron-left")
            Span { Text("종목 목록") }
        }
        Div({ classes("stock-title") }) {
            Avatar(listing, large = true)
            H1({ classes("stock-name") }) { Text(listing.name) }
            Span({ classes("stock-symbol") }) { Text(symbol) }
        }
        Div({ classes("stock-quote") }) {
            Div({ classes("quote-price") }) {
                Span({ classes("quote-last") }) { Text(Format.won(stock.quote.lastPrice)) }
                Span({ classes("quote-change", directionClass(stock.change)) }) {
                    Text("기준가보다 ${Format.signedWon(stock.change)} (${Format.rate(stock.changeBasisPoints)})")
                }
            }
            Div({ classes("quote-stats") }) {
                Stat("기준가", Format.won(listing.referencePrice))
                Stat("시가", Format.won(stock.quote.dayOpen))
                Stat("고가", Format.won(stock.quote.dayHigh))
                Stat("저가", Format.won(stock.quote.dayLow))
                Stat("거래량", Format.quantity(stock.quote.dayVolume))
            }
        }
    }
    Div({ classes("stock-layout") }) {
        Div({ classes("stock-main") }) {
            Card("1분 캔들") {
                LoadView(candles, "차트를 불러오는 중") { CandleChart(it, listing.tickSize) }
            }
            Card("체결") {
                LoadView(trades, "체결을 불러오는 중") { TradeTape(it) }
            }
        }
        Card("호가", "stock-book") {
            LoadView(book, "호가를 불러오는 중") {
                OrderBookView(it, stock) { price ->
                    draft.priceText = price.toString()
                    if (window.matchMedia(SHEET_MEDIA).matches) openSheet()
                }
            }
        }
        Div({ classes("stock-side") }) {
            HtmlButton({
                type(ButtonType.Button)
                classes("order-sheet-backdrop")
                if (sheetOpen) classes("is-open")
                attr("aria-label", "주문 닫기")
                attr("tabindex", "-1")
                onClick { closeSheet() }
            })
            Div({
                classes("order-sheet")
                if (sheetOpen) {
                    classes("is-open")
                    attr("role", "dialog")
                    attr("aria-modal", "true")
                    attr("aria-label", "${listing.name} 주문")
                }
                onKeyDown { event ->
                    if (!sheetOpen) return@onKeyDown
                    when (event.key) {
                        "Escape" -> closeSheet()
                        "Tab" -> if (wrapsFocus(event.shiftKey)) event.preventDefault()
                    }
                }
            }) {
                Card("주문", actions = {
                    Span({ classes("order-sheet-close") }) { IconButton("x", "주문 닫기") { closeSheet() } }
                }) { OrderForm(listing, draft, account) { closeSheet() } }
            }
            if (signedIn) {
                Card("이 종목의 미체결 주문") {
                    LoadView(orders, "주문을 불러오는 중") { all ->
                        OpenOrders(all.filter { it.symbol == symbol && it.status.isActive })
                    }
                }
            }
        }
    }
    Div({ classes("order-bar") }) {
        Side.entries.forEach { side ->
            Button(
                label = side.label,
                variant = ButtonVariant.Primary,
                large = true,
                block = true,
                extraClass = if (side == Side.BUY) "order-submit-buy" else "order-submit-sell",
            ) {
                draft.side = side
                openSheet()
            }
        }
    }
}

private fun wrapsFocus(backward: Boolean): Boolean {
    val sheet = document.querySelector(".order-sheet.is-open") ?: return false
    val focusable =
        sheet
            .querySelectorAll(SHEET_FOCUSABLE)
            .asList()
            .map { it.unsafeCast<HTMLElement>() }
            .filter { it.offsetParent != null }
    val first = focusable.firstOrNull() ?: return false
    val last = focusable.last()
    val active = document.activeElement
    val target =
        when {
            active == null || !sheet.contains(active) -> first
            backward && active == first -> last
            !backward && active == last -> first
            else -> return false
        }
    target.focus()
    return true
}

@Composable
private fun OrderBookView(
    book: OrderBook,
    stock: StockSummary,
    onPick: (Long) -> Unit,
) {
    val reference = stock.listing.referencePrice
    val max = book.maxQuantity.coerceAtLeast(1)
    Div({
        classes("book")
        attr("role", "group")
        attr("aria-label", "호가. 위아래 화살표로 줄을 옮기고, 줄을 누르면 주문 가격에 들어갑니다")
        onKeyDown { event ->
            val step =
                when (event.key) {
                    "ArrowDown" -> 1
                    "ArrowUp" -> -1
                    else -> return@onKeyDown
                }
            val rows = document.querySelectorAll(".book-row").asList()
            val next = rows.getOrNull(rows.indexOfFirst { it === document.activeElement } + step) ?: return@onKeyDown
            event.preventDefault()
            next.unsafeCast<HTMLElement>().focus()
        }
    }) {
        Div({
            classes("book-head")
            attr("aria-hidden", "true")
        }) {
            Span { Text("매도 잔량") }
            Span { Text("가격") }
            Span { Text("매수 잔량") }
        }
        book.asks.sortedByDescending { it.price }.forEach { BookRow(it, Side.SELL, reference, max, false, onPick) }
        Div({ classes("book-last", directionClass(stock.change)) }) {
            Span { Text("현재가 " + Format.number(stock.quote.lastPrice)) }
            Span { Text(Format.rate(stock.changeBasisPoints)) }
        }
        book.bids.forEachIndexed { index, level -> BookRow(level, Side.BUY, reference, max, index == 0, onPick) }
    }
}

@Composable
private fun BookRow(
    level: BookLevel,
    side: Side,
    reference: Long,
    max: Long,
    tabStop: Boolean,
    onPick: (Long) -> Unit,
) {
    val rate = (level.price - reference) * BASIS_POINTS / reference
    HtmlButton({
        type(ButtonType.Button)
        classes("book-row", if (side == Side.SELL) "is-ask" else "is-bid")
        attr("tabindex", if (tabStop) "0" else "-1")
        attr(
            "aria-label",
            "${side.label} 호가 ${Format.won(level.price)}, 기준가 대비 ${Format.rate(rate)}, 잔량 ${Format.quantity(level.quantity)}. 주문 가격으로 넣기",
        )
        attr("style", "--book-fill: ${level.quantity * BAR_SCALE / max}%")
        onClick { onPick(level.price) }
    }) {
        if (side == Side.SELL) BookQuantity(level) else Span()
        Span({ classes("book-price", directionClass(level.price - reference)) }) {
            Span({ classes("book-price-value") }) { Text(Format.number(level.price)) }
            Span({ classes("book-rate") }) { Text(Format.rate(rate)) }
        }
        if (side == Side.BUY) BookQuantity(level) else Span()
    }
}

@Composable
private fun BookQuantity(level: BookLevel) {
    Span({ classes("book-quantity") }) {
        Span({ classes("book-quantity-value") }) { Text(Format.number(level.quantity)) }
        if (level.ownQuantity > 0) Badge("내 주문 ${Format.number(level.ownQuantity)}", Tone.Info)
    }
}

@Composable
private fun TradeTape(trades: List<Trade>) {
    if (trades.isEmpty()) {
        StateBlock("activity", "아직 체결이 없습니다", "체결이 나오면 최근 것부터 보입니다.")
        return
    }
    Table({ classes("mini-table") }) {
        Thead {
            Tr {
                Th { Text("시각") }
                Th { Text("구분") }
                Th({ classes("is-numeric") }) { Text("체결가") }
                Th({ classes("is-numeric") }) { Text("수량") }
            }
        }
        Tbody {
            trades.take(12).forEach { trade ->
                val tone = if (trade.takerSide == Side.BUY) "is-up" else "is-down"
                Tr {
                    Td { Text(Format.time(trade.executedAt)) }
                    Td({ classes(tone) }) { Text(trade.takerSide.label) }
                    Td({ classes("is-numeric", tone) }) { Text(Format.number(trade.price)) }
                    Td({ classes("is-numeric") }) { Text(Format.number(trade.quantity)) }
                }
            }
        }
    }
}

@Composable
private fun OpenOrders(orders: List<Order>) {
    val scope = rememberCoroutineScope()
    if (orders.isEmpty()) {
        StateBlock("receipt", "미체결 주문이 없습니다", "호가창에 남은 주문이 여기에 보입니다.")
        return
    }
    Table({ classes("mini-table") }) {
        Thead {
            Tr {
                Th { Text("구분") }
                Th({ classes("is-numeric") }) { Text("가격") }
                Th({ classes("is-numeric") }) { Text("미체결") }
                Th { Span({ classes("visually-hidden") }) { Text("취소") } }
            }
        }
        Tbody {
            orders.forEach { order ->
                Tr {
                    Td({ classes(if (order.side == Side.BUY) "is-up" else "is-down") }) { Text(order.side.label) }
                    Td({ classes("is-numeric") }) { Text(Format.number(order.price)) }
                    Td({ classes("is-numeric") }) { Text("${Format.number(order.remainingQuantity)} / ${Format.number(order.quantity)}") }
                    Td({ classes("is-action") }) {
                        Button("취소", ButtonVariant.DangerSoft, small = true) {
                            scope.launch {
                                try {
                                    Backend.api.cancelOrder(order.orderId)
                                    toast("주문을 취소했습니다", Tone.Success)
                                } catch (e: ApiException) {
                                    toast(e.message, Tone.Danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
