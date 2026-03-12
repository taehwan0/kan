package org.buddy.kan.application.port.`in`.comment

import org.buddy.kan.domain.comment.Comment
import org.buddy.kan.domain.common.Page

interface CreateCommentUseCase {
    fun createComment(command: CreateCommentCommand): Comment

    data class CreateCommentCommand(
        val ticketId: Long,
        val body: String,
        val createdBy: String,
    )
}

interface GetCommentUseCase {
    fun getComment(id: Long): Comment

    fun listComments(
        ticketId: Long,
        limit: Int,
        offset: Int,
    ): Page<Comment>
}

interface UpdateCommentUseCase {
    fun updateComment(
        id: Long,
        body: String,
    ): Comment
}

interface DeleteCommentUseCase {
    fun deleteComment(id: Long)
}
