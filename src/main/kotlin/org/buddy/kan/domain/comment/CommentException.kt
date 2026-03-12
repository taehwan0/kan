package org.buddy.kan.domain.comment

sealed class CommentException(
    message: String,
) : RuntimeException(message) {
    class NotFound(
        id: Long,
    ) : CommentException("comment with id $id not found")
}
