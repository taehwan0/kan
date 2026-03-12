package org.buddy.kan.domain.column

sealed class ColumnException(
    message: String,
) : RuntimeException(message) {
    class NotFound(
        id: Long,
    ) : ColumnException("column with id $id not found")

    class SystemColumnImmutable(
        name: String,
    ) : ColumnException("system column '$name' cannot be modified or deleted")

    class InvalidPosition(
        position: Int,
    ) : ColumnException("position $position is invalid: custom columns must be placed between WIP and DONE")

    class DuplicateName(
        boardId: Long,
        name: String,
    ) : ColumnException("column with name '$name' already exists in board $boardId")
}
