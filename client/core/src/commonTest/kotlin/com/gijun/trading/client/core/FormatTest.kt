package com.gijun.trading.client.core

import com.gijun.trading.client.core.format.Format
import com.gijun.trading.client.core.model.Listing
import com.gijun.trading.client.core.model.OrderRules
import com.gijun.trading.client.core.nav.MenuItem
import com.gijun.trading.client.core.nav.Route
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FormatTest {
    private val listing = Listing("MOON", "달토끼전자", 100, 72_300)

    @Test
    fun 숫자는_세_자리마다_쉼표를_넣는다() {
        assertEquals("0", Format.number(0))
        assertEquals("999", Format.number(999))
        assertEquals("1,000", Format.number(1_000))
        assertEquals("10,000,000", Format.number(10_000_000))
        assertEquals("-12,340", Format.number(-12_340))
        assertEquals("72,300원", Format.won(72_300))
        assertEquals("100주", Format.quantity(100))
    }

    @Test
    fun 증감은_양수에만_더하기_기호를_붙인다() {
        assertEquals("+1,200", Format.signed(1_200))
        assertEquals("-1,200", Format.signed(-1_200))
        assertEquals("0", Format.signed(0))
    }

    @Test
    fun 등락률은_베이시스_포인트를_소수_둘째_자리까지_적는다() {
        assertEquals("+1.23%", Format.rate(123))
        assertEquals("-0.05%", Format.rate(-5))
        assertEquals("0.00%", Format.rate(0))
        assertEquals("+100.00%", Format.rate(10_000))
    }

    @Test
    fun 시각은_한국_시간으로_적는다() {
        assertEquals("09:00:00", Format.time(0))
        assertEquals("01-01 09:00:00", Format.dateTime(0))
        assertEquals("12:00:00", Format.time(1_795_316_400_000L))
        assertEquals("11-22 12:00:00", Format.dateTime(1_795_316_400_000L))
        assertEquals("12:00", Format.minute(1_795_316_400_000L))
        assertEquals("11-23 00:30:00", Format.dateTime(1_795_316_400_000L + 12 * 3_600_000L + 30 * 60_000L))
        assertEquals("02-29 09:00:00", Format.dateTime(1_709_164_800_000L))
    }

    @Test
    fun 주문_규칙은_수량_가격_호가_단위_한도를_차례로_본다() {
        assertNull(OrderRules.violation(listing, 72_300, 1))
        assertNotNull(OrderRules.violation(listing, 72_300, 0))
        assertNotNull(OrderRules.violation(listing, 0, 1))
        assertNotNull(OrderRules.violation(listing, 72_350, 1))
        assertNotNull(OrderRules.violation(listing, 72_300, OrderRules.MAX_ORDER_AMOUNT))
        assertEquals(72_300, OrderRules.snapToTick(listing, 72_399))
        assertEquals(100, OrderRules.snapToTick(listing, 1))
    }

    @Test
    fun 주소는_화면으로_바뀌고_모르는_주소는_없는_화면이다() {
        assertEquals(Route.Market, Route.parse("/"))
        assertEquals(Route.Stock("MOON"), Route.parse("/stocks/MOON"))
        assertEquals(Route.Stock("MOON"), Route.parse(Route.stockUrl("MOON")))
        assertEquals(Route.Orders, Route.parse("/orders/"))
        assertEquals(Route.Account, Route.parse("/account"))
        assertEquals(Route.Login, Route.parse("/login"))
        assertEquals(Route.NotFound("/stocks/moon"), Route.parse("/stocks/moon"))
        assertEquals(Route.NotFound("/nowhere"), Route.parse("/nowhere"))
    }

    @Test
    fun 주문_내역과_계좌만_로그인이_필요하고_종목_상세는_종목_메뉴에_속한다() {
        assertTrue(Route.Orders.requiresLogin)
        assertTrue(Route.Account.requiresLogin)
        assertTrue(!Route.Market.requiresLogin)
        assertTrue(!Route.Stock("MOON").requiresLogin)
        assertTrue(MenuItem.MARKET.isActive(Route.Stock("MOON")))
        assertTrue(!MenuItem.ORDERS.isActive(Route.Market))
    }
}
