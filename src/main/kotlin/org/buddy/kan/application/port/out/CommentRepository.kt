package org.buddy.kan.application.port.out

import org.buddy.kan.domain.comment.Comment
import org.buddy.kan.domain.common.Page

interface CommentRepository {
    fun save(comment: Comment): Comment

    fun findById(id: Long): Comment?

    fun findByTicketId(
        ticketId: Long,
        limit: Int,
        offset: Int,
    ): Page<Comment>

    fun update(comment: Comment): Comment

    fun delete(id: Long)
}
