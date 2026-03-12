package org.buddy.kan.adapter.out.persistence

import org.buddy.kan.application.port.out.HistoryRecorder
import org.buddy.kan.application.port.out.HistoryRepository
import org.buddy.kan.domain.history.ActionType
import org.buddy.kan.domain.history.HistoryEntry
import org.springframework.stereotype.Component

@Component
class JooqHistoryRecorder(
    private val historyRepo: HistoryRepository,
) : HistoryRecorder {
    override fun record(
        ticketId: Long,
        action: ActionType,
        snapshot: Map<String, Any?>,
        triggeredBy: String,
    ) {
        historyRepo.save(
            HistoryEntry(
                ticketId = ticketId,
                action = action,
                snapshot = snapshot,
                triggeredBy = triggeredBy,
            ),
        )
    }
}
