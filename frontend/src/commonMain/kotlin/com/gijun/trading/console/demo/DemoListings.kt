package com.gijun.trading.console.demo

import com.gijun.trading.console.model.Listing

object DemoListings {
    val ALL: List<Listing> =
        listOf(
            listing("BOLT", "번개모빌리티", 100, 184_500),
            listing("CTTN", "솜사탕바이오", 50, 28_450),
            listing("DKBI", "도깨비소프트", 100, 312_000),
            listing("DLPN", "돌고래건설", 10, 4_870),
            listing("GLOW", "반딧불에너지", 50, 15_600),
            listing("GLXY", "은하수통신", 50, 41_250),
            listing("MOON", "달토끼전자", 100, 72_300),
            listing("RAIN", "무지개화학", 100, 96_800),
            listing("STAR", "별사탕식품", 10, 8_910),
            listing("WHAL", "구름고래해운", 10, 2_340),
        )

    private fun listing(
        symbol: String,
        name: String,
        tickSize: Long,
        referencePrice: Long,
    ): Listing = Listing(symbol, name, tickSize, referencePrice, "/listings/$symbol.webp")
}
