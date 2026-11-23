package com.gijun.trading.client.web

import androidx.compose.runtime.Composable
import com.gijun.trading.client.core.nav.Route
import com.gijun.trading.client.web.page.AccountPage
import com.gijun.trading.client.web.page.LoginPage
import com.gijun.trading.client.web.page.MarketPage
import com.gijun.trading.client.web.page.OrdersPage
import com.gijun.trading.client.web.page.StockPage
import com.gijun.trading.client.web.ui.Button
import com.gijun.trading.client.web.ui.ButtonVariant
import com.gijun.trading.client.web.ui.Card
import com.gijun.trading.client.web.ui.PageHeader
import com.gijun.trading.client.web.ui.Shell
import com.gijun.trading.client.web.ui.StateBlock
import org.jetbrains.compose.web.renderComposable

fun main() {
    Router.start()
    Backend.start()
    renderComposable(rootElementId = "root") {
        val route = Router.route
        Shell(route) { Page(route) }
    }
}

@Composable
private fun Page(route: Route) {
    if (route.requiresLogin && !Session.isSignedIn) {
        PageHeader("로그인이 필요합니다")
        Card {
            StateBlock("lock", "로그인한 뒤에 볼 수 있습니다", "주문 내역과 계좌는 내 것만 보입니다.") {
                Button("로그인", ButtonVariant.Primary, icon = "log-in") { Router.go(Route.LOGIN_URL) }
            }
        }
        return
    }
    when (route) {
        Route.Market -> MarketPage()
        is Route.Stock -> StockPage(route.symbol)
        Route.Orders -> OrdersPage()
        Route.Account -> AccountPage()
        Route.Login -> LoginPage()
        is Route.NotFound -> {
            PageHeader("없는 화면", route.path)
            Card {
                StateBlock("circle-help", "이 주소에는 화면이 없습니다", "주소를 다시 확인하거나 종목 목록에서 시작해 주세요.") {
                    Button("종목 목록", ButtonVariant.Primary, icon = "list") { Router.go(Route.MARKET_URL) }
                }
            }
        }
    }
}
