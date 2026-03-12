package org.buddy.kan.application.port.`in`.ticket

import org.buddy.kan.domain.ticket.Ticket

interface ArchiveTicketUseCase {
    fun archiveTicket(
        id: Long,
        archivedBy: String,
    ): Ticket
}
