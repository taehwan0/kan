package org.buddy.kan.application.port.`in`.ticket

import org.buddy.kan.domain.ticket.Ticket

interface MoveTicketUseCase {
    fun moveTicket(
        id: Long,
        columnId: Long,
        movedBy: String,
    ): Ticket
}
