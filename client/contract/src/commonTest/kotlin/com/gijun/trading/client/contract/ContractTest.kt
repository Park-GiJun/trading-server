package com.gijun.trading.client.contract

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContractTest {
    @Test
    fun pathsFollowF001() {
        assertEquals("/api/auth/signup", ApiPaths.SIGNUP)
        assertEquals("/api/auth/login", ApiPaths.LOGIN)
        assertEquals("/api/accounts/me/ledger", ApiPaths.MY_LEDGER)
        assertEquals("/api/orders/o-1", ApiPaths.order("o-1"))
        assertEquals("/api/stocks/TRDA", ApiPaths.stock("TRDA"))
        assertEquals("/api/stocks/TRDA/candles", ApiPaths.candles("TRDA"))
        assertEquals("/api/stocks/TRDA/orderbook", ApiPaths.orderBook("TRDA"))
    }

    @Test
    fun errorCodeReadsWireNameOnly() {
        assertEquals(ApiErrorCode.ORDER_NOT_CANCELLABLE, ApiErrorCode.of("ORDER_NOT_CANCELLABLE"))
        assertNull(ApiErrorCode.of("order_not_cancellable"))
        assertNull(ApiErrorCode.of("HTTP_418"))
        assertNull(ApiErrorCode.of(null))
    }

    @Test
    fun holdRejectReasonReadsWireNameOnly() {
        assertEquals(HoldRejectReason.INSUFFICIENT_CASH, HoldRejectReason.of("INSUFFICIENT_CASH"))
        assertNull(HoldRejectReason.of("UNKNOWN"))
        assertNull(HoldRejectReason.of(null))
    }

    @Test
    fun symbolIsUpperAlphanumericTwoToEight() {
        assertTrue(TradingRules.isSymbol("TRDA"))
        assertTrue(TradingRules.isSymbol("A1"))
        assertTrue(TradingRules.isSymbol("ABCDEFGH"))
        assertFalse(TradingRules.isSymbol("A"))
        assertFalse(TradingRules.isSymbol("ABCDEFGHI"))
        assertFalse(TradingRules.isSymbol("trda"))
        assertFalse(TradingRules.isSymbol(""))
    }
}
