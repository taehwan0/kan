package org.buddy.kan.domain.ticket

sealed class TicketException(
    message: String,
) : RuntimeException(message) {
    class NotFound(
        id: Long,
    ) : TicketException("ticket with id $id not found")

    class InvalidPriority(
        value: String,
    ) : TicketException("invalid priority '$value': must be LOW, MEDIUM, or HIGH")

    class ParentDepthExceeded : TicketException("parent-child depth limit exceeded: maximum depth is 2 levels")

    class SelfParentReference(
        id: Long,
    ) : TicketException("ticket $id cannot be its own parent")

    class HardDeleteRequiresFlag : TicketException("hard=true is required for permanent deletion")

    class AlreadyDeleted(
        id: Long,
    ) : TicketException("ticket $id is already deleted")

    class NotDeleted(
        id: Long,
    ) : TicketException("ticket $id is not deleted")

    class CrossBoardMove : TicketException("ticket cannot be moved to a column in a different board")
}
