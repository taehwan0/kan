package org.buddy.kan.domain.board

sealed class BoardException(
    message: String,
) : RuntimeException(message) {
    class NotFound(
        id: Long,
    ) : BoardException("board with id $id not found")

    class NotFoundByName(
        name: String,
    ) : BoardException("board with name '$name' not found")

    class DuplicateName(
        name: String,
    ) : BoardException("board with name '$name' already exists")

    class ForceDeleteRequired : BoardException("force=true is required to delete a board")
}
