package com.gijun.trading.client.core.nav

import com.gijun.trading.client.contract.TradingRules

sealed interface Route {
    data object Market : Route

    data class Stock(
        val symbol: String,
    ) : Route

    data object Orders : Route

    data object Account : Route

    data object Login : Route

    data class NotFound(
        val path: String,
    ) : Route

    val requiresLogin: Boolean get() = this == Orders || this == Account

    val title: String
        get() =
            when (this) {
                Market -> "실시간 종목"
                is Stock -> symbol
                Orders -> "주문 내역"
                Account -> "계좌"
                Login -> "로그인"
                is NotFound -> "없는 화면"
            }

    companion object {
        const val MARKET_URL = "/"
        const val ORDERS_URL = "/orders"
        const val ACCOUNT_URL = "/account"
        const val LOGIN_URL = "/login"
        private const val STOCK_PREFIX = "/stocks/"

        fun parse(path: String): Route {
            val clean = path.substringBefore('?').substringBefore('#').trimEnd('/').ifEmpty { "/" }
            return when {
                clean == MARKET_URL -> Market
                clean == ORDERS_URL -> Orders
                clean == ACCOUNT_URL -> Account
                clean == LOGIN_URL -> Login
                clean.startsWith(STOCK_PREFIX) && TradingRules.isSymbol(clean.removePrefix(STOCK_PREFIX)) ->
                    Stock(clean.removePrefix(STOCK_PREFIX))
                else -> NotFound(clean)
            }
        }

        fun stockUrl(symbol: String): String = STOCK_PREFIX + symbol
    }
}

enum class MenuItem(
    val label: String,
    val url: String,
) {
    MARKET("종목", Route.MARKET_URL),
    ORDERS("주문 내역", Route.ORDERS_URL),
    ACCOUNT("계좌", Route.ACCOUNT_URL),
    ;

    fun isActive(route: Route): Boolean =
        when (this) {
            MARKET -> route == Route.Market || route is Route.Stock
            ORDERS -> route == Route.Orders
            ACCOUNT -> route == Route.Account
        }
}
