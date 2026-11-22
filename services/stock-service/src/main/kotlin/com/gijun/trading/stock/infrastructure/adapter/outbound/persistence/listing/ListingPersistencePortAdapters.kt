package com.gijun.trading.stock.infrastructure.adapter.outbound.persistence.listing

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.stock.application.port.outbound.persistence.ListingCommandPersistencePort
import com.gijun.trading.stock.application.port.outbound.persistence.ListingListedApplyResult
import com.gijun.trading.stock.application.port.outbound.persistence.ListingQueryPersistencePort
import com.gijun.trading.stock.domain.listing.enums.ListingStatus
import com.gijun.trading.stock.domain.listing.model.ListingModel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.singleOrNull
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update
import org.springframework.stereotype.Component

@Component
class ListingCommandPersistenceAdapter : ListingCommandPersistencePort {
    override suspend fun applyListed(listing: ListingModel): ListingListedApplyResult {
        check(listing.status == ListingStatus.LISTED) { "LISTED 로 전이한 종목만 반영할 수 있다: ${listing.symbol} ${listing.status}" }
        val updated =
            ListingTable.update({ (ListingTable.symbol eq listing.symbol.value) and (ListingTable.status eq ListingStatus.REGISTERED) }) {
                assignStatus(it, listing)
            }
        return if (updated == 1) ListingListedApplyResult.Applied else ListingListedApplyResult.NotRegistered
    }
}

@Component
class ListingQueryPersistenceAdapter : ListingQueryPersistencePort {
    override suspend fun findBySymbol(symbol: Symbol): ListingModel? =
        ListingTable
            .selectAll()
            .where { ListingTable.symbol eq symbol.value }
            .map(ListingTable::toModel)
            .singleOrNull()

    override suspend fun findAllByStatus(status: ListingStatus): List<ListingModel> =
        ListingTable
            .selectAll()
            .where { ListingTable.status eq status }
            .orderBy(ListingTable.symbol, SortOrder.ASC)
            .map(ListingTable::toModel)
            .toList()
}
