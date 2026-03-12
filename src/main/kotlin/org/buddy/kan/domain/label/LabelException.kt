package org.buddy.kan.domain.label

sealed class LabelException(
    message: String,
) : RuntimeException(message) {
    class NotFound(
        id: Long,
    ) : LabelException("label with id $id not found")

    class DuplicateName(
        boardId: Long,
        name: String,
    ) : LabelException("label with name '$name' already exists in board $boardId")

    class AlreadyAttached(
        ticketId: Long,
        labelId: Long,
    ) : LabelException("label $labelId is already attached to ticket $ticketId")

    class NotAttached(
        ticketId: Long,
        labelId: Long,
    ) : LabelException("label $labelId is not attached to ticket $ticketId")
}
