package com.gijun.trading.shared.infrastructure.persistence.outbox

import java.time.Instant
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

class OutboxQueue {
    suspend fun unsent(limit: Int): List<OutboxRow> {
        require(limit > 0) { "limit 은 1 이상이어야 한다: $limit" }
        return OutboxTable
            .selectAll()
            .where { OutboxTable.sentAt.isNull() }
            .orderBy(OutboxTable.id, SortOrder.ASC)
            .limit(limit)
            .map { it.toRow() }
            .toList()
    }

    suspend fun markSent(
        ids: List<OutboxId>,
        at: Instant,
    ): Int {
        if (ids.isEmpty()) return 0
        return OutboxTable.update({ (OutboxTable.id inList ids.map { it.value }) and OutboxTable.sentAt.isNull() }) {
            it[sentAt] = at
        }
    }

    private fun ResultRow.toRow(): OutboxRow =
        OutboxRow(
            id = OutboxId(this[OutboxTable.id]),
            topic = this[OutboxTable.topic],
            key = this[OutboxTable.msgKey],
            payload = this[OutboxTable.payload],
            createdAt = this[OutboxTable.createdAt],
        )
}
