package org.buddy.kan.application.port.`in`.ticket

interface DeleteTicketUseCase {
    fun deleteTicket(
        id: Long,
        hard: Boolean,
        deletedBy: String,
    )
}
