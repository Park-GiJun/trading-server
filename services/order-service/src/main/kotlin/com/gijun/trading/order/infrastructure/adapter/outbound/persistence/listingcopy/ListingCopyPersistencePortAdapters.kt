package com.gijun.trading.order.infrastructure.adapter.outbound.persistence.listingcopy

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.order.application.port.outbound.persistence.ListingCopyCommandPersistencePort
import com.gijun.trading.order.application.port.outbound.persistence.ListingCopyQueryPersistencePort
import com.gijun.trading.order.domain.listingcopy.model.ListingCopyModel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.singleOrNull
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.upsert
import org.springframework.stereotype.Component

@Component
class ListingCopyQueryPersistenceAdapter : ListingCopyQueryPersistencePort {
    override suspend fun findBySymbol(symbol: Symbol): ListingCopyModel? =
        ListingCopyTable
            .selectAll()
            .where { ListingCopyTable.symbol eq symbol.value }
            .map(ListingCopyTable::toModel)
            .singleOrNull()
}

@Component
class ListingCopyCommandPersistenceAdapter : ListingCopyCommandPersistencePort {
    override suspend fun upsert(model: ListingCopyModel) {
        ListingCopyTable.upsert { ListingCopyTable.assign(it, model) }
    }
}
