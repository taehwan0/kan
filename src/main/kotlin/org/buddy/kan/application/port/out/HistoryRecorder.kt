package org.buddy.kan.application.port.out

import org.buddy.kan.domain.history.ActionType

interface HistoryRecorder {
    fun record(
        ticketId: Long,
        action: ActionType,
        snapshot: Map<String, Any?>,
        triggeredBy: String,
    )
}
