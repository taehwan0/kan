package org.buddy.kan.application.port.`in`.history

import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.history.HistoryEntry

interface GetHistoryUseCase {
    fun getHistory(id: Long): HistoryEntry

    fun listHistory(
        ticketId: Long,
        action: String? = null,
        limit: Int = 50,
        offset: Int = 0,
    ): Page<HistoryEntry>
}
