package com.gijun.trading.client.core

import com.gijun.trading.client.core.model.SymbolList
import kotlin.test.Test
import kotlin.test.assertEquals

class SymbolListTest {
    @Test
    fun 저장한_글을_되읽으면_같은_목록이다() {
        val symbols = listOf("MOON", "WHAL", "DKBI")

        assertEquals(symbols, SymbolList.decode(SymbolList.encode(symbols)))
    }

    @Test
    fun 종목_코드가_아닌_것과_겹친_것은_버린다() {
        assertEquals(listOf("MOON", "WHAL"), SymbolList.decode("MOON,moon,,WHAL,<b>,MOON,TOOLONGSYMBOL"))
        assertEquals(emptyList(), SymbolList.decode(null))
    }

    @Test
    fun 없는_종목은_끝에_넣고_있는_종목은_뺀다() {
        assertEquals(listOf("MOON", "WHAL"), SymbolList.toggled(listOf("MOON"), "WHAL"))
        assertEquals(listOf("WHAL"), SymbolList.toggled(listOf("MOON", "WHAL"), "MOON"))
    }

    @Test
    fun 방금_본_종목이_맨_앞에_오고_한도를_넘으면_오래된_것이_빠진다() {
        val seen = listOf("MOON", "WHAL", "DKBI")

        assertEquals(listOf("WHAL", "MOON", "DKBI"), SymbolList.visited(seen, "WHAL", 3))
        assertEquals(listOf("BOLT", "MOON", "WHAL"), SymbolList.visited(seen, "BOLT", 3))
    }
}
