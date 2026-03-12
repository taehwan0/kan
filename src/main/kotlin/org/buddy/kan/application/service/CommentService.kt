package org.buddy.kan.application.service

import org.buddy.kan.application.port.`in`.comment.CreateCommentUseCase
import org.buddy.kan.application.port.`in`.comment.DeleteCommentUseCase
import org.buddy.kan.application.port.`in`.comment.GetCommentUseCase
import org.buddy.kan.application.port.`in`.comment.UpdateCommentUseCase
import org.buddy.kan.application.port.out.CommentRepository
import org.buddy.kan.application.port.out.TicketRepository
import org.buddy.kan.domain.comment.Comment
import org.buddy.kan.domain.comment.CommentException
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.ticket.TicketException
import org.springframework.stereotype.Service

@Service
class CommentService(
    private val ticketRepo: TicketRepository,
    private val commentRepo: CommentRepository,
) : CreateCommentUseCase,
    GetCommentUseCase,
    UpdateCommentUseCase,
    DeleteCommentUseCase {
    override fun createComment(command: CreateCommentUseCase.CreateCommentCommand): Comment {
        ticketRepo.findById(command.ticketId) ?: throw TicketException.NotFound(command.ticketId)
        return commentRepo.save(
            Comment(
                ticketId = command.ticketId,
                body = command.body,
                createdBy = command.createdBy,
            ),
        )
    }

    override fun getComment(id: Long): Comment = commentRepo.findById(id) ?: throw CommentException.NotFound(id)

    override fun listComments(
        ticketId: Long,
        limit: Int,
        offset: Int,
    ): Page<Comment> = commentRepo.findByTicketId(ticketId, limit, offset)

    override fun updateComment(
        id: Long,
        body: String,
    ): Comment {
        commentRepo.findById(id) ?: throw CommentException.NotFound(id)
        val updated = commentRepo.findById(id)!!.copy(body = body)
        return commentRepo.update(updated)
    }

    override fun deleteComment(id: Long) {
        commentRepo.findById(id) ?: throw CommentException.NotFound(id)
        commentRepo.delete(id)
    }
}
