package org.buddy.kan.adapter.`in`.web.dto

import org.buddy.kan.domain.ticket.Ticket
import java.time.LocalDate
import java.time.LocalDateTime

data class TicketResponse(
    val id: Long,
    val boardId: Long,
    val columnId: Long,
    val milestoneId: Long?,
    val parentId: Long?,
    val title: String,
    val body: String,
    val priority: String,
    val dueDate: LocalDate?,
    val isDeleted: Boolean,
    val createdBy: String,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
) {
    companion object {
        fun from(ticket: Ticket) =
            TicketResponse(
                id = ticket.id,
                boardId = ticket.boardId,
                columnId = ticket.columnId,
                milestoneId = ticket.milestoneId,
                parentId = ticket.parentId,
                title = ticket.title,
                body = ticket.body,
                priority = ticket.priority.name,
                dueDate = ticket.dueDate,
                isDeleted = ticket.isDeleted,
                createdBy = ticket.createdBy,
                createdAt = ticket.createdAt,
                updatedAt = ticket.updatedAt,
            )
    }
}

data class TicketDetailResponse(
    val ticket: TicketResponse,
    val children: List<TicketResponse>,
    val comments: List<CommentResponse>,
)
