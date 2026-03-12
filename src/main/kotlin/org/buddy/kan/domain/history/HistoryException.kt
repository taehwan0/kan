package org.buddy.kan.domain.history

sealed class HistoryException(
    message: String,
) : RuntimeException(message) {
    class NotFound(
        id: Long,
    ) : HistoryException("history entry with id $id not found")
}
