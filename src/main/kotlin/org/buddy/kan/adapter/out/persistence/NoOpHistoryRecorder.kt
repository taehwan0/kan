package org.buddy.kan.adapter.out.persistence

import org.buddy.kan.application.port.out.HistoryRecorder
import org.buddy.kan.domain.history.ActionType

class NoOpHistoryRecorder : HistoryRecorder {
    override fun record(
        ticketId: Long,
        action: ActionType,
        snapshot: Map<String, Any?>,
        triggeredBy: String,
    ) {
        // No-op: Phase 2~3에서 JooqHistoryRecorder로 교체될 빈 구현
    }
}
