package com.gijun.trading.console.demo

import com.gijun.trading.console.model.Listing

object DemoListings {
    val ALL: List<Listing> =
        listOf(
            Listing("BOLT", "번개모빌리티", 100, 184_500),
            Listing("CTTN", "솜사탕바이오", 50, 28_450),
            Listing("DKBI", "도깨비소프트", 100, 312_000),
            Listing("DLPN", "돌고래건설", 10, 4_870),
            Listing("GLOW", "반딧불에너지", 50, 15_600),
            Listing("GLXY", "은하수통신", 50, 41_250),
            Listing("MOON", "달토끼전자", 100, 72_300),
            Listing("RAIN", "무지개화학", 100, 96_800),
            Listing("STAR", "별사탕식품", 10, 8_910),
            Listing("WHAL", "구름고래해운", 10, 2_340),
        )
}
