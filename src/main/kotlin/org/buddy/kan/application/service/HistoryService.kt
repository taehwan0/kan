package org.buddy.kan.application.service

import org.buddy.kan.application.port.`in`.history.GetHistoryUseCase
import org.buddy.kan.application.port.out.HistoryRepository
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.history.HistoryEntry
import org.buddy.kan.domain.history.HistoryException
import org.springframework.stereotype.Service

@Service
class HistoryService(
    private val historyRepo: HistoryRepository,
) : GetHistoryUseCase {
    override fun getHistory(id: Long): HistoryEntry = historyRepo.findById(id) ?: throw HistoryException.NotFound(id)

    override fun listHistory(
        ticketId: Long,
        action: String?,
        limit: Int,
        offset: Int,
    ): Page<HistoryEntry> = historyRepo.findByTicketId(ticketId, action, limit, offset)
}
