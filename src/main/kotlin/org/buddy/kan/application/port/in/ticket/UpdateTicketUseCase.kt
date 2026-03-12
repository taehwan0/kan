package org.buddy.kan.application.port.`in`.ticket

import org.buddy.kan.domain.ticket.Priority
import org.buddy.kan.domain.ticket.Ticket
import java.time.LocalDate

interface UpdateTicketUseCase {
    fun updateTicket(
        id: Long,
        command: UpdateTicketCommand,
    ): Ticket

    data class UpdateTicketCommand(
        val title: String? = null,
        val body: String? = null,
        val priority: Priority? = null,
        val milestoneId: Long? = null,
        val parentId: Long? = null,
        val dueDate: LocalDate? = null,
        val updatedBy: String,
    )
}
