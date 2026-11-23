package com.gijun.trading.client.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.trading.client.core.format.Format
import com.gijun.trading.client.core.model.AccountSummary
import com.gijun.trading.client.core.model.Portfolio
import com.gijun.trading.client.core.model.StockSummary
import com.gijun.trading.client.core.model.isActive
import com.gijun.trading.client.core.nav.MenuItem
import com.gijun.trading.client.core.nav.Route
import com.gijun.trading.client.core.state.Load
import com.gijun.trading.client.web.Backend
import com.gijun.trading.client.web.RecentStocks
import com.gijun.trading.client.web.Router
import com.gijun.trading.client.web.Session
import com.gijun.trading.client.web.Theme
import com.gijun.trading.client.web.Watchlist
import kotlinx.browser.document
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.placeholder
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.Button as HtmlButton
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Footer
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Header
import org.jetbrains.compose.web.dom.Img
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Main
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul
import org.w3c.dom.HTMLElement

private const val APP_NAME = "모의 거래"
private const val BRAND_MARK = "/icons/icon-192.png"
private const val MAIN_ID = "main"
private const val SIDEBAR_ID = "sidebar"
private const val SEARCH_ID = "side-search"
private const val SEARCH_LIMIT = 6
private const val MENU_BUTTON = ".shell-menu-button"
private const val CLOSE_BUTTON = ".shell-side-close .ds-button"

@Composable
fun Shell(
    route: Route,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var entered by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(false) }
    val closeDrawer = {
        if (drawerOpen) {
            drawerOpen = false
            focusElement(MENU_BUTTON)
        }
    }
    LaunchedEffect(route) {
        document.title = "${route.title} · $APP_NAME 콘솔"
        drawerOpen = false
        if (entered) document.getElementById(MAIN_ID).unsafeCast<HTMLElement?>()?.focus()
        entered = true
    }
    LaunchedEffect(drawerOpen) {
        if (drawerOpen) focusElement(CLOSE_BUTTON)
    }
    ScrollLock(drawerOpen)

    Div({ classes("shell") }) {
        HtmlButton({
            type(ButtonType.Button)
            classes("shell-backdrop")
            if (drawerOpen) classes("is-open")
            attr("aria-label", "메뉴 닫기")
            attr("tabindex", "-1")
            onClick { closeDrawer() }
        })
        Aside({
            id(SIDEBAR_ID)
            classes("shell-side")
            if (drawerOpen) {
                classes("is-open")
                attr("role", "dialog")
                attr("aria-modal", "true")
                attr("aria-label", "메뉴")
            }
            onKeyDown { event ->
                if (!drawerOpen) return@onKeyDown
                when (event.key) {
                    "Escape" -> closeDrawer()
                    "Tab" -> {
                        val side = document.getElementById(SIDEBAR_ID)
                        if (side != null && cyclesFocus(side, event.shiftKey)) event.preventDefault()
                    }
                }
            }
        }) { Sidebar(route, closeDrawer) }
        Div({ classes("shell-body") }) {
            Header({ classes("shell-top") }) {
                Div({ classes("shell-top-inner") }) {
                    IconButton(
                        icon = "menu",
                        label = "메뉴 열기",
                        extraClass = "shell-menu-button",
                        expanded = drawerOpen,
                        controls = SIDEBAR_ID,
                    ) { drawerOpen = true }
                    Brand()
                    ThemeButton()
                }
            }
            Main({
                id(MAIN_ID)
                classes("shell-main")
                attr("tabindex", "-1")
            }) {
                Div({ classes("page") }) { content() }
            }
            if (Backend.DEMO_MODE) {
                Footer({ classes("shell-foot") }) {
                    P({ classes("shell-note") }) {
                        Text("더미 데이터로 동작합니다. 주문과 잔고는 이 브라우저에 남고, 시세는 새로고침하면 처음부터 다시 움직입니다.")
                    }
                    Button("처음 상태로 되돌리기", ButtonVariant.Ghost, icon = "rotate-ccw", small = true) {
                        scope.launch {
                            val agreed =
                                confirm(
                                    title = "처음 상태로 되돌리기",
                                    message = "이 브라우저에 남긴 주문 · 잔고 · 원장을 지우고 시드 현금과 주식으로 다시 시작합니다.",
                                    confirmText = "되돌리기",
                                    tone = Tone.Danger,
                                )
                            if (agreed) Backend.reset()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Brand() {
    AppLink(Route.MARKET_URL, "shell-brand") {
        Img(src = BRAND_MARK, alt = "", attrs = { classes("shell-brand-mark") })
        Span { Text(APP_NAME) }
    }
}

@Composable
private fun ThemeButton() {
    IconButton(
        icon = if (Theme.isDark) "sun" else "moon",
        label = if (Theme.isDark) "밝은 화면으로 바꾸기" else "어두운 화면으로 바꾸기",
    ) { Theme.toggle() }
}

@Composable
private fun Sidebar(
    route: Route,
    closeDrawer: () -> Unit,
) {
    val signedIn = Session.isSignedIn
    val stocks = (rememberLoad { Backend.api.stocks() } as? Load.Ready)?.value.orEmpty()
    val account = (rememberLoad<AccountSummary?>(signedIn) { if (signedIn) Backend.api.account() else null } as? Load.Ready)?.value
    val orders = (rememberLoad(signedIn) { if (signedIn) Backend.api.orders() else emptyList() } as? Load.Ready)?.value.orEmpty()
    val openCount = orders.count { it.status.isActive }
    val bySymbol = stocks.associateBy { it.listing.symbol }

    Div({ classes("side-head") }) {
        Brand()
        Span({ classes("shell-side-close") }) { IconButton("x", "메뉴 닫기") { closeDrawer() } }
    }
    StockSearch(route, stocks)
    Nav({
        classes("side-nav")
        attr("aria-label", "주 메뉴")
    }) {
        MenuItem.entries.forEach { item ->
            AppLink(item.url, "shell-nav-item", current = item.isActive(route)) {
                Icon(item.iconName)
                Span({ classes("shell-nav-label") }) { Text(item.label) }
                if (item == MenuItem.ORDERS && openCount > 0) {
                    Span({ classes("ds-badge", "ds-badge-brand") }) {
                        Span({ classes("visually-hidden") }) { Text("미체결 ") }
                        Text(openCount.toString())
                        Span({ classes("visually-hidden") }) { Text("건") }
                    }
                }
            }
        }
    }
    if (account != null && stocks.isNotEmpty()) AssetSummary(Portfolio.of(account, stocks))
    Section({ classes("side-section") }) {
        H2({ classes("side-title") }) { Text("관심 종목") }
        val watched = Watchlist.symbols.mapNotNull { bySymbol[it] }
        if (watched.isEmpty()) {
            P({ classes("side-empty") }) { Text("종목 옆의 별을 누르면 여기에 모입니다.") }
        } else {
            StockLinks(watched)
        }
    }
    val recent = RecentStocks.symbols.mapNotNull { bySymbol[it] }
    if (recent.isNotEmpty()) {
        Section({ classes("side-section") }) {
            H2({ classes("side-title") }) { Text("최근 본 종목") }
            StockLinks(recent)
        }
    }
    Div({ classes("side-foot") }) {
        val email = Session.email
        if (email != null) {
            Span({
                classes("shell-user")
                attr("title", email)
            }) { Text(email) }
        }
        Div({ classes("side-foot-actions") }) {
            if (email != null) {
                Button("로그아웃", ButtonVariant.Secondary, icon = "log-out", small = true) {
                    Session.signOut()
                    Router.go(Route.MARKET_URL)
                }
            } else {
                Button("로그인", ButtonVariant.Primary, icon = "log-in", small = true) { Router.go(Route.LOGIN_URL) }
            }
            ThemeButton()
        }
    }
}

@Composable
private fun StockSearch(
    route: Route,
    stocks: List<StockSummary>,
) {
    var keyword by remember { mutableStateOf("") }
    LaunchedEffect(route) { keyword = "" }
    val query = keyword.trim()
    val found =
        if (query.isEmpty()) {
            emptyList()
        } else {
            stocks
                .filter { it.listing.name.contains(query, ignoreCase = true) || it.listing.symbol.contains(query, ignoreCase = true) }
                .take(SEARCH_LIMIT)
        }
    Div({ classes("side-search") }) {
        Label(forId = SEARCH_ID, attrs = { classes("visually-hidden") }) { Text("종목 찾기") }
        Input(InputType.Search) {
            id(SEARCH_ID)
            classes("ds-input")
            placeholder("종목 찾기")
            value(keyword)
            onInput { keyword = it.value }
            onKeyDown { event ->
                val composing = event.nativeEvent.asDynamic().isComposing == true
                val first = found.firstOrNull()
                if (event.key == "Enter" && !composing && first != null) {
                    keyword = ""
                    Router.go(Route.stockUrl(first.listing.symbol))
                }
            }
        }
        if (query.isNotEmpty()) {
            if (found.isEmpty()) {
                P({
                    classes("side-empty")
                    attr("role", "status")
                }) { Text("맞는 종목이 없습니다.") }
            } else {
                StockLinks(found)
            }
        }
    }
}

@Composable
private fun AssetSummary(portfolio: Portfolio) {
    Section({ classes("side-section") }) {
        H2({ classes("side-title") }) { Text("내 자산") }
        AppLink(Route.ACCOUNT_URL, "side-asset") {
            Span({ classes("side-row") }) {
                Span({ classes("side-row-label") }) { Text("총 자산") }
                Span({ classes("side-asset-total") }) { Text(Format.won(portfolio.totalAsset)) }
            }
            Span({ classes("side-row") }) {
                Span({ classes("side-row-label") }) { Text("주문 가능 현금") }
                Span { Text(Format.won(portfolio.availableCash)) }
            }
            Span({ classes("side-row") }) {
                Span({ classes("side-row-label") }) { Text("평가 손익") }
                Span({ classes(directionClass(portfolio.profit)) }) {
                    Text("${Format.signedWon(portfolio.profit)} (${Format.rate(portfolio.profitBasisPoints)})")
                }
            }
        }
    }
}

@Composable
private fun StockLinks(stocks: List<StockSummary>) {
    Ul({ classes("side-stocks") }) {
        stocks.forEach { stock ->
            key(stock.listing.symbol) {
                Li {
                    AppLink(Route.stockUrl(stock.listing.symbol), "side-stock") {
                        Avatar(stock.listing, small = true)
                        Span({ classes("side-stock-name") }) { Text(stock.listing.name) }
                        Span({ classes("side-stock-quote") }) {
                            Span({ classes("side-stock-price") }) { Text(Format.won(stock.quote.lastPrice)) }
                            Span({ classes(directionClass(stock.change)) }) { Text(Format.rate(stock.changeBasisPoints)) }
                        }
                    }
                }
            }
        }
    }
}

private val MenuItem.iconName: String
    get() =
        when (this) {
            MenuItem.MARKET -> "chart-line"
            MenuItem.ORDERS -> "receipt"
            MenuItem.ACCOUNT -> "wallet"
        }
