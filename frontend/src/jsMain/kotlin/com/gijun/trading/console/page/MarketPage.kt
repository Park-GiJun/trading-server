package com.gijun.trading.console.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.trading.console.Backend
import com.gijun.trading.console.Router
import com.gijun.trading.console.format.Format
import com.gijun.trading.console.model.StockSummary
import com.gijun.trading.console.nav.Route
import com.gijun.trading.console.ui.Card
import com.gijun.trading.console.ui.DsGrid
import com.gijun.trading.console.ui.GridColumn
import com.gijun.trading.console.ui.LoadView
import com.gijun.trading.console.ui.PageHeader
import com.gijun.trading.console.ui.directionClass
import com.gijun.trading.console.ui.dsObject
import com.gijun.trading.console.ui.escapeHtml
import com.gijun.trading.console.ui.rememberLoad
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.placeholder
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val SEARCH_ID = "market-search"

private val COLUMNS =
    listOf(
        GridColumn("name", "종목", width = 220, render = { _, row ->
            "<span class=\"cell-name\">${row.nameHtml}</span><span class=\"cell-symbol\">${row.symbol}</span>"
        }),
        GridColumn("lastPrice", "현재가", width = 120, numeric = true, render = { _, row ->
            "<span class=\"${row.direction}\">${row.lastPriceText}</span>"
        }),
        GridColumn("change", "기준가 대비", width = 120, numeric = true, render = { _, row ->
            "<span class=\"${row.direction}\">${row.changeText}</span>"
        }),
        GridColumn("rate", "등락률", width = 100, numeric = true, render = { _, row ->
            "<span class=\"${row.direction}\">${row.rateText}</span>"
        }),
        GridColumn("dayHigh", "고가", width = 110, numeric = true),
        GridColumn("dayLow", "저가", width = 110, numeric = true),
        GridColumn("dayVolume", "거래량", width = 110, numeric = true),
        GridColumn("tickSize", "호가 단위", width = 100, numeric = true),
    )

@Composable
fun MarketPage() {
    var keyword by remember { mutableStateOf("") }
    val stocks = rememberLoad { Backend.api.stocks() }

    PageHeader("종목", "가상 종목 10개입니다. 가격은 체결로만 움직입니다.")
    Card {
        Label(forId = SEARCH_ID, attrs = { classes("ds-field", "market-search") }) {
            Span({ classes("ds-field-label") }) { Text("종목 찾기") }
            Input(InputType.Search) {
                id(SEARCH_ID)
                classes("ds-input")
                placeholder("이름 또는 코드")
                value(keyword)
                onInput { keyword = it.value }
            }
        }
        LoadView(stocks, "종목을 불러오는 중") { list ->
            val query = keyword.trim()
            val shown =
                list.filter { it.listing.name.contains(query, ignoreCase = true) || it.listing.symbol.contains(query, ignoreCase = true) }
            DsGrid(
                columns = COLUMNS,
                rows = shown.map(::toRow),
                rowKey = "symbol",
                emptyText = "\"$query\"에 맞는 종목이 없습니다",
                onRowClick = { row -> Router.go(Route.stockUrl(row.symbol.unsafeCast<String>())) },
            )
        }
    }
}

private fun toRow(stock: StockSummary): Any =
    dsObject(
        "symbol" to stock.listing.symbol,
        "name" to stock.listing.name,
        "nameHtml" to escapeHtml(stock.listing.name),
        "lastPrice" to stock.quote.lastPrice.toDouble(),
        "lastPriceText" to Format.number(stock.quote.lastPrice),
        "change" to stock.change.toDouble(),
        "changeText" to Format.signed(stock.change),
        "rate" to stock.changeBasisPoints.toDouble(),
        "rateText" to Format.rate(stock.changeBasisPoints),
        "direction" to directionClass(stock.change),
        "dayHigh" to stock.quote.dayHigh.toDouble(),
        "dayLow" to stock.quote.dayLow.toDouble(),
        "dayVolume" to stock.quote.dayVolume.toDouble(),
        "tickSize" to stock.listing.tickSize.toDouble(),
    )
