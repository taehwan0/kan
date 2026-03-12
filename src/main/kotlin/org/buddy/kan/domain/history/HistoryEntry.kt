package org.buddy.kan.domain.history

import java.time.LocalDateTime

data class HistoryEntry(
    val id: Long = 0,
    val ticketId: Long,
    val action: ActionType,
    val snapshot: Map<String, Any?>,
    val triggeredBy: String,
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
