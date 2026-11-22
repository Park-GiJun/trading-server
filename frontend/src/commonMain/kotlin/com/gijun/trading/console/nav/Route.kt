package com.gijun.trading.console.nav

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
        private val SYMBOL = Regex("[A-Z0-9]{2,8}")

        fun parse(path: String): Route {
            val clean = path.substringBefore('?').substringBefore('#').trimEnd('/').ifEmpty { "/" }
            return when {
                clean == MARKET_URL -> Market
                clean == ORDERS_URL -> Orders
                clean == ACCOUNT_URL -> Account
                clean == LOGIN_URL -> Login
                clean.startsWith(STOCK_PREFIX) && SYMBOL.matches(clean.removePrefix(STOCK_PREFIX)) ->
                    Stock(clean.removePrefix(STOCK_PREFIX))
                else -> NotFound(clean)
            }
        }

        fun stockUrl(symbol: String): String = STOCK_PREFIX + symbol
    }
}

enum class MenuItem(
    val label: String,
    val icon: String,
    val url: String,
) {
    MARKET("종목", "chart-line", Route.MARKET_URL),
    ORDERS("주문 내역", "receipt", Route.ORDERS_URL),
    ACCOUNT("계좌", "wallet", Route.ACCOUNT_URL),
    ;

    fun isActive(route: Route): Boolean =
        when (this) {
            MARKET -> route == Route.Market || route is Route.Stock
            ORDERS -> route == Route.Orders
            ACCOUNT -> route == Route.Account
        }
}
