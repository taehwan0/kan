package org.buddy.kan.application.port.`in`.ticket

import org.buddy.kan.domain.ticket.Priority
import org.buddy.kan.domain.ticket.Ticket
import java.time.LocalDate

interface CreateTicketUseCase {
    fun createTicket(command: CreateTicketCommand): Ticket

    data class CreateTicketCommand(
        val boardId: Long,
        val title: String,
        val body: String = "",
        val priority: Priority = Priority.MEDIUM,
        val milestoneId: Long? = null,
        val parentId: Long? = null,
        val dueDate: LocalDate? = null,
        val createdBy: String,
    )
}
