package org.buddy.kan.adapter.`in`.web.dto

import org.buddy.kan.domain.history.HistoryEntry
import java.time.LocalDateTime

data class HistoryResponse(
    val id: Long,
    val ticketId: Long,
    val action: String,
    val snapshot: Map<String, Any?>,
    val triggeredBy: String,
    val createdAt: LocalDateTime,
) {
    companion object {
        fun from(entry: HistoryEntry) =
            HistoryResponse(
                id = entry.id,
                ticketId = entry.ticketId,
                action = entry.action.value,
                snapshot = entry.snapshot,
                triggeredBy = entry.triggeredBy,
                createdAt = entry.createdAt,
            )
    }
}
