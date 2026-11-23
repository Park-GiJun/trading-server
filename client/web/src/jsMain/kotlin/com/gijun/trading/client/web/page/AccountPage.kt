package com.gijun.trading.client.web.page

import androidx.compose.runtime.Composable
import com.gijun.trading.client.core.format.Format
import com.gijun.trading.client.core.model.AccountSummary
import com.gijun.trading.client.core.model.Holding
import com.gijun.trading.client.core.model.LedgerEntry
import com.gijun.trading.client.core.model.StockSummary
import com.gijun.trading.client.core.nav.Route
import com.gijun.trading.client.core.state.Load
import com.gijun.trading.client.core.text.label
import com.gijun.trading.client.web.Backend
import com.gijun.trading.client.web.Router
import com.gijun.trading.client.web.ui.Card
import com.gijun.trading.client.web.ui.DsGrid
import com.gijun.trading.client.web.ui.GridColumn
import com.gijun.trading.client.web.ui.LoadView
import com.gijun.trading.client.web.ui.PageHeader
import com.gijun.trading.client.web.ui.Stat
import com.gijun.trading.client.web.ui.directionClass
import com.gijun.trading.client.web.ui.dsObject
import com.gijun.trading.client.web.ui.escapeHtml
import com.gijun.trading.client.web.ui.rememberLoad
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val BASIS_POINTS = 10_000L
private const val HOLDINGS_HEIGHT = 480

private val HOLDING_COLUMNS =
    listOf(
        GridColumn("name", "종목", width = 200, render = { _, row ->
            "<span class=\"cell-name\">${row.nameHtml}</span><span class=\"cell-symbol\">${row.symbol}</span>"
        }),
        GridColumn("quantity", "보유", width = 90, numeric = true),
        GridColumn("availableQuantity", "주문 가능", width = 100, numeric = true),
        GridColumn("reservedQuantity", "묶임", width = 90, numeric = true),
        GridColumn("averagePrice", "평균 단가", width = 110, numeric = true),
        GridColumn("lastPrice", "현재가", width = 110, numeric = true),
        GridColumn("value", "평가 금액", width = 130, numeric = true),
        GridColumn("profit", "평가 손익", width = 130, numeric = true, render = { _, row ->
            "<span class=\"${row.direction}\">${row.profitText}</span>"
        }),
        GridColumn("profitRate", "수익률", width = 100, numeric = true, render = { _, row ->
            "<span class=\"${row.direction}\">${row.profitRateText}</span>"
        }),
    )

private val LEDGER_COLUMNS =
    listOf(
        GridColumn("occurredAtText", "시각", width = 150),
        GridColumn("typeLabel", "내용", width = 110),
        GridColumn("symbol", "종목", width = 90),
        GridColumn("cashDelta", "현금", width = 140, numeric = true, render = { _, row ->
            "<span class=\"${row.cashClass}\">${row.cashText}</span>"
        }),
        GridColumn("quantityDelta", "수량", width = 110, numeric = true, render = { _, row ->
            "<span class=\"${row.quantityClass}\">${row.quantityText}</span>"
        }),
        GridColumn("referenceId", "참조", width = 130),
    )

private class Valuation(
    val holding: Holding,
    val stock: StockSummary,
) {
    val value: Long get() = stock.quote.lastPrice * holding.quantity

    val profit: Long get() = value - holding.costBasis

    val profitBasisPoints: Long get() = if (holding.costBasis == 0L) 0 else profit * BASIS_POINTS / holding.costBasis
}

@Composable
fun AccountPage() {
    val account = rememberLoad { Backend.api.account() }
    val stocks = rememberLoad { Backend.api.stocks() }
    val ledger = rememberLoad { Backend.api.ledger() }

    PageHeader("계좌", "현금과 보유 종목, 원장입니다.")
    val summary = (account as? Load.Ready)?.value
    val quotes = (stocks as? Load.Ready)?.value
    if (summary == null || quotes == null) {
        Card { LoadView(if (account is Load.Failed) account else stocks, "계좌를 불러오는 중") {} }
        return
    }
    val valuations = valuations(summary, quotes)
    val stockValue = valuations.sumOf { it.value }
    val profit = valuations.sumOf { it.profit }
    val cost = valuations.sumOf { it.holding.costBasis }

    val profitRate = if (cost == 0L) 0 else profit * BASIS_POINTS / cost
    Div({ classes("account-hero") }) {
        Div({ classes("account-total") }) {
            Span({ classes("account-total-label") }) { Text("총 자산") }
            Span({ classes("account-total-value") }) { Text(Format.won(summary.account.totalCash + stockValue)) }
            Span({ classes("account-total-profit", directionClass(profit)) }) {
                Text("평가 손익 ${Format.signedWon(profit)} (${Format.rate(profitRate)})")
            }
        }
        Div({ classes("stats") }) {
            Stat("주문 가능 현금", Format.won(summary.account.availableCash))
            Stat("묶인 현금", Format.won(summary.account.reservedCash), "미체결 매수 주문")
            Stat("평가 금액", Format.won(stockValue), "보유 수량 × 현재가")
        }
    }
    Card("보유 종목") {
        DsGrid(
            columns = HOLDING_COLUMNS,
            rows = valuations.map(::toHoldingRow),
            rowKey = "symbol",
            emptyText = "보유한 종목이 없습니다",
            height = HOLDINGS_HEIGHT,
            onRowClick = { row -> Router.go(Route.stockUrl(row.symbol.unsafeCast<String>())) },
        )
    }
    Card("원장") {
        LoadView(ledger, "원장을 불러오는 중") { entries ->
            DsGrid(
                columns = LEDGER_COLUMNS,
                rows = entries.map(::toLedgerRow),
                rowKey = "sequence",
                emptyText = "원장 기록이 없습니다",
                height = 320,
            )
        }
    }
}

private fun valuations(
    summary: AccountSummary,
    stocks: List<StockSummary>,
): List<Valuation> =
    summary.holdings.mapNotNull { holding ->
        stocks.firstOrNull { it.listing.symbol == holding.symbol }?.let { Valuation(holding, it) }
    }

private fun toHoldingRow(valuation: Valuation): Any =
    dsObject(
        "symbol" to valuation.holding.symbol,
        "name" to valuation.stock.listing.name,
        "nameHtml" to escapeHtml(valuation.stock.listing.name),
        "quantity" to valuation.holding.quantity.toDouble(),
        "availableQuantity" to valuation.holding.availableQuantity.toDouble(),
        "reservedQuantity" to valuation.holding.reservedQuantity.toDouble(),
        "averagePrice" to valuation.holding.averagePrice.toDouble(),
        "lastPrice" to valuation.stock.quote.lastPrice.toDouble(),
        "value" to valuation.value.toDouble(),
        "profit" to valuation.profit.toDouble(),
        "profitText" to Format.signed(valuation.profit),
        "profitRate" to valuation.profitBasisPoints.toDouble(),
        "profitRateText" to Format.rate(valuation.profitBasisPoints),
        "direction" to directionClass(valuation.profit),
    )

private fun toLedgerRow(entry: LedgerEntry): Any =
    dsObject(
        "sequence" to entry.sequence.toDouble(),
        "occurredAtText" to Format.dateTime(entry.occurredAt),
        "typeLabel" to entry.type.label,
        "symbol" to (entry.symbol ?: ""),
        "cashDelta" to entry.cashDelta.toDouble(),
        "cashText" to if (entry.cashDelta == 0L) "" else Format.signed(entry.cashDelta),
        "cashClass" to directionClass(entry.cashDelta),
        "quantityDelta" to entry.quantityDelta.toDouble(),
        "quantityText" to if (entry.quantityDelta == 0L) "" else Format.signed(entry.quantityDelta),
        "quantityClass" to directionClass(entry.quantityDelta),
        "referenceId" to entry.referenceId,
    )
