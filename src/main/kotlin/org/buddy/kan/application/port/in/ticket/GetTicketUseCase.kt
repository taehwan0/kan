package org.buddy.kan.application.port.`in`.ticket

import org.buddy.kan.domain.comment.Comment
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.ticket.Ticket
import org.buddy.kan.domain.ticket.TicketFilter

interface GetTicketUseCase {
    fun getTicket(
        id: Long,
        includeChildren: Boolean = false,
        includeComments: Boolean = false,
    ): TicketDetail

    fun listTickets(filter: TicketFilter): Page<Ticket>

    data class TicketDetail(
        val ticket: Ticket,
        val children: List<Ticket> = emptyList(),
        val comments: List<Comment> = emptyList(),
    )
}
