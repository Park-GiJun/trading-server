package com.gijun.trading.client.contract

object ApiPaths {
    const val SIGNUP = "/api/auth/signup"
    const val LOGIN = "/api/auth/login"
    const val MY_USER = "/api/users/me"
    const val MY_ACCOUNT = "/api/accounts/me"
    const val MY_LEDGER = "/api/accounts/me/ledger"
    const val ORDERS = "/api/orders"
    const val STOCKS = "/api/stocks"

    fun order(orderId: String): String = "$ORDERS/$orderId"

    fun stock(symbol: String): String = "$STOCKS/$symbol"

    fun candles(symbol: String): String = stock(symbol) + "/candles"

    fun orderBook(symbol: String): String = stock(symbol) + "/orderbook"
}

object ApiQuery {
    const val CURSOR = "cursor"
    const val STATUS = "status"
    const val SYMBOL = "symbol"
    const val FROM = "from"
    const val TO = "to"
}

object ApiHeaders {
    const val AUTHORIZATION = "Authorization"
    const val BEARER_PREFIX = "Bearer "
    const val IDEMPOTENCY_KEY = "Idempotency-Key"
}
