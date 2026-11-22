package com.gijun.trading.console.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.trading.console.Backend
import com.gijun.trading.console.format.Format
import com.gijun.trading.console.model.StockSummary
import com.gijun.trading.console.nav.Route
import com.gijun.trading.console.ui.AppLink
import com.gijun.trading.console.ui.Avatar
import com.gijun.trading.console.ui.Card
import com.gijun.trading.console.ui.LoadView
import com.gijun.trading.console.ui.PageHeader
import com.gijun.trading.console.ui.Segmented
import com.gijun.trading.console.ui.StateBlock
import com.gijun.trading.console.ui.directionClass
import com.gijun.trading.console.ui.rememberLoad
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.placeholder
import org.jetbrains.compose.web.attributes.scope
import org.jetbrains.compose.web.attributes.Scope
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Table
import org.jetbrains.compose.web.dom.Tbody
import org.jetbrains.compose.web.dom.Td
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Th
import org.jetbrains.compose.web.dom.Thead
import org.jetbrains.compose.web.dom.Tr

private const val SEARCH_ID = "market-search"

private enum class MarketSort(
    val label: String,
    val comparator: Comparator<StockSummary>,
) {
    VOLUME("거래량", compareByDescending { it.quote.dayVolume }),
    RISING("상승률", compareByDescending { it.changeBasisPoints }),
    FALLING("하락률", compareBy { it.changeBasisPoints }),
    NAME("이름", compareBy { it.listing.name }),
}

@Composable
fun MarketPage() {
    var keyword by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(MarketSort.VOLUME) }
    val stocks = rememberLoad { Backend.api.stocks() }

    PageHeader("실시간 종목", "가상 종목 10개입니다. 가격은 체결로만 움직입니다.")
    Card {
        Div({ classes("market-tools") }) {
            Segmented("정렬 기준", MarketSort.entries.map { it to it.label }, sort) { sort = it }
            Div({ classes("market-search") }) {
                Label(forId = SEARCH_ID, attrs = { classes("visually-hidden") }) { Text("종목 찾기") }
                Input(InputType.Search) {
                    id(SEARCH_ID)
                    classes("ds-input")
                    placeholder("이름 또는 코드로 찾기")
                    value(keyword)
                    onInput { keyword = it.value }
                }
            }
        }
        LoadView(stocks, "종목을 불러오는 중") { list ->
            val query = keyword.trim()
            val shown =
                list
                    .filter { it.listing.name.contains(query, ignoreCase = true) || it.listing.symbol.contains(query, ignoreCase = true) }
                    .sortedWith(sort.comparator)
            if (shown.isEmpty()) {
                StateBlock("search", "\"$query\"에 맞는 종목이 없습니다", "이름이나 코드를 다시 확인해 주세요.")
            } else {
                RankTable(shown)
            }
        }
    }
}

@Composable
private fun RankTable(stocks: List<StockSummary>) {
    Table({ classes("rank-table") }) {
        Thead {
            Tr {
                Th({ scope(Scope.Col) }) { Text("종목") }
                Th({
                    scope(Scope.Col)
                    classes("is-numeric")
                }) { Text("현재가") }
                Th({
                    scope(Scope.Col)
                    classes("is-numeric")
                }) { Text("기준가 대비") }
                Th({
                    scope(Scope.Col)
                    classes("is-numeric", "is-wide-only")
                }) { Text("거래량") }
                Th({
                    scope(Scope.Col)
                    classes("is-numeric", "is-wide-only")
                }) { Text("고가") }
                Th({
                    scope(Scope.Col)
                    classes("is-numeric", "is-wide-only")
                }) { Text("저가") }
            }
        }
        Tbody {
            stocks.forEachIndexed { index, stock ->
                val direction = directionClass(stock.change)
                Tr {
                    Td {
                        Div({ classes("rank-stock") }) {
                            Span({ classes("rank-no") }) { Text((index + 1).toString()) }
                            Avatar(stock.listing.symbol, stock.listing.name)
                            AppLink(Route.stockUrl(stock.listing.symbol), "rank-link") {
                                Span({ classes("rank-name") }) { Text(stock.listing.name) }
                                Span({ classes("rank-symbol") }) { Text(stock.listing.symbol) }
                            }
                        }
                    }
                    Td({ classes("is-numeric", "rank-price") }) { Text(Format.won(stock.quote.lastPrice)) }
                    Td({ classes("is-numeric", direction) }) {
                        Span({ classes("rank-change") }) { Text(Format.signedWon(stock.change)) }
                        Span({ classes("rank-rate", direction) }) { Text(Format.rate(stock.changeBasisPoints)) }
                    }
                    Td({ classes("is-numeric", "is-wide-only") }) { Text(Format.quantity(stock.quote.dayVolume)) }
                    Td({ classes("is-numeric", "is-wide-only") }) { Text(Format.won(stock.quote.dayHigh)) }
                    Td({ classes("is-numeric", "is-wide-only") }) { Text(Format.won(stock.quote.dayLow)) }
                }
            }
        }
    }
}
