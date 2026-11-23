package com.gijun.trading.client.web.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.trading.client.core.format.Format
import com.gijun.trading.client.core.model.StockSummary
import com.gijun.trading.client.core.nav.Route
import com.gijun.trading.client.core.state.Load
import com.gijun.trading.client.web.Backend
import com.gijun.trading.client.web.Watchlist
import com.gijun.trading.client.web.ui.AppLink
import com.gijun.trading.client.web.ui.Avatar
import com.gijun.trading.client.web.ui.Card
import com.gijun.trading.client.web.ui.Icon
import com.gijun.trading.client.web.ui.LoadView
import com.gijun.trading.client.web.ui.PageHeader
import com.gijun.trading.client.web.ui.Segmented
import com.gijun.trading.client.web.ui.StarButton
import com.gijun.trading.client.web.ui.StateBlock
import com.gijun.trading.client.web.ui.directionClass
import com.gijun.trading.client.web.ui.rememberLoad
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.Scope
import org.jetbrains.compose.web.attributes.placeholder
import org.jetbrains.compose.web.attributes.scope
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button as HtmlButton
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
    PRICE("현재가", compareByDescending { it.quote.lastPrice }),
    NAME("이름", compareBy { it.listing.name }),
}

private enum class MarketDirection(
    val label: String,
) {
    ALL("전체"),
    UP("상승"),
    DOWN("하락"),
    ;

    fun matches(stock: StockSummary): Boolean =
        when (this) {
            ALL -> true
            UP -> stock.change > 0
            DOWN -> stock.change < 0
        }
}

@Composable
fun MarketPage() {
    var keyword by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(MarketSort.VOLUME) }
    var direction by remember { mutableStateOf(MarketDirection.ALL) }
    var watchedOnly by remember { mutableStateOf(false) }
    val stocks = rememberLoad { Backend.api.stocks() }
    val total = (stocks as? Load.Ready)?.value?.size

    PageHeader("실시간 종목", if (total == null) null else "가상 종목 ${total}개입니다. 가격은 체결로만 움직입니다.")
    Card {
        Div({ classes("market-tools") }) {
            Div({ classes("market-filters") }) {
                Segmented("정렬 기준", MarketSort.entries.map { it to it.label }, sort) { sort = it }
                Segmented("등락", MarketDirection.entries.map { it to it.label }, direction) { direction = it }
                HtmlButton({
                    classes("ds-button", "ds-button-secondary", "watch-toggle")
                    type(ButtonType.Button)
                    attr("aria-pressed", watchedOnly.toString())
                    onClick { watchedOnly = !watchedOnly }
                }) {
                    Icon("star")
                    Span { Text("관심 종목만") }
                }
            }
            Div({ classes("market-search") }) {
                Label(forId = SEARCH_ID, attrs = { classes("visually-hidden") }) { Text("목록에서 찾기") }
                Input(InputType.Search) {
                    id(SEARCH_ID)
                    classes("ds-input")
                    placeholder("이름 또는 코드로 거르기")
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
                    .filter { direction.matches(it) }
                    .filter { !watchedOnly || Watchlist.contains(it.listing.symbol) }
                    .sortedWith(sort.comparator)
            when {
                shown.isNotEmpty() -> RankTable(shown)
                watchedOnly && Watchlist.symbols.isEmpty() ->
                    StateBlock("star", "관심 종목이 없습니다", "종목 줄 끝의 별을 누르면 관심 종목에 들어갑니다.")
                query.isNotEmpty() -> StateBlock("search", "\"$query\"에 맞는 종목이 없습니다", "이름이나 코드, 고른 조건을 다시 확인해 주세요.")
                else -> StateBlock("search", "조건에 맞는 종목이 없습니다", "등락이나 관심 종목 조건을 풀어 보세요.")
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
                Th({
                    scope(Scope.Col)
                    classes("rank-star")
                }) { Span({ classes("visually-hidden") }) { Text("관심 종목") } }
            }
        }
        Tbody {
            stocks.forEachIndexed { index, stock ->
                key(stock.listing.symbol) {
                    val direction = directionClass(stock.change)
                    Tr {
                        Td {
                            Div({ classes("rank-stock") }) {
                                Span({ classes("rank-no") }) { Text((index + 1).toString()) }
                                Avatar(stock.listing)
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
                        Td({ classes("rank-star") }) { StarButton(stock.listing) }
                    }
                }
            }
        }
    }
}
