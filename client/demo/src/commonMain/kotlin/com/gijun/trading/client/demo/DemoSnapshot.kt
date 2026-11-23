package com.gijun.trading.client.demo

import com.gijun.trading.client.contract.Side
import com.gijun.trading.client.core.model.Holding
import com.gijun.trading.client.core.model.LedgerEntry
import com.gijun.trading.client.core.model.Order
import com.gijun.trading.client.core.model.isActive
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class DemoSnapshot(
    val version: Int,
    val seed: Int,
    val availableCash: Long,
    val reservedCash: Long,
    val orderCount: Int,
    val holdings: List<Holding>,
    val orders: List<Order>,
    val ledger: List<LedgerEntry>,
) {
    fun isConsistent(): Boolean {
        val active = orders.filter { it.status.isActive }
        val heldCash = active.filter { it.side == Side.BUY }.sumOf { it.price * it.remainingQuantity }
        val symbols = DemoListings.ALL.map { it.symbol }.toSet()
        return availableCash >= 0 &&
            reservedCash == heldCash &&
            orderCount >= orders.size &&
            orders.all { it.symbol in symbols && it.remainingQuantity >= 0 && it.filledQuantity >= 0 && it.cancelledQuantity >= 0 } &&
            orders.map { it.orderId }.toSet().size == orders.size &&
            holdings.map { it.symbol }.toSet().size == holdings.size &&
            holdings.all { holding ->
                val heldQuantity =
                    active.filter { it.side == Side.SELL && it.symbol == holding.symbol }.sumOf { it.remainingQuantity }
                holding.symbol in symbols &&
                    holding.availableQuantity >= 0 &&
                    holding.costBasis >= 0 &&
                    holding.reservedQuantity == heldQuantity
            } &&
            active.filter { it.side == Side.SELL }.all { order -> holdings.any { it.symbol == order.symbol } }
    }

    companion object {
        const val VERSION = 2

        private val json = Json { ignoreUnknownKeys = true }

        fun encode(snapshot: DemoSnapshot): String = json.encodeToString(serializer(), snapshot)

        fun decode(text: String?): DemoSnapshot? =
            if (text.isNullOrBlank()) null else runCatching { json.decodeFromString(serializer(), text) }.getOrNull()
    }
}
