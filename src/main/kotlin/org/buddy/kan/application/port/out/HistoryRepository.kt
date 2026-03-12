package org.buddy.kan.application.port.out

import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.history.HistoryEntry

interface HistoryRepository {
    fun save(entry: HistoryEntry): HistoryEntry

    fun findById(id: Long): HistoryEntry?

    fun findByTicketId(
        ticketId: Long,
        action: String? = null,
        limit: Int = 50,
        offset: Int = 0,
    ): Page<HistoryEntry>
}
