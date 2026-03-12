package org.buddy.kan.adapter.`in`.web.dto

import org.buddy.kan.domain.comment.Comment
import java.time.LocalDateTime

data class CommentResponse(
    val id: Long,
    val ticketId: Long,
    val body: String,
    val createdBy: String,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
) {
    companion object {
        fun from(comment: Comment) =
            CommentResponse(
                id = comment.id,
                ticketId = comment.ticketId,
                body = comment.body,
                createdBy = comment.createdBy,
                createdAt = comment.createdAt,
                updatedAt = comment.updatedAt,
            )
    }
}
