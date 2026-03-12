package org.buddy.kan.application.port.out

import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.ticket.Ticket
import org.buddy.kan.domain.ticket.TicketFilter

interface TicketRepository {
    fun save(ticket: Ticket): Ticket

    fun findById(id: Long): Ticket?

    fun findAll(filter: TicketFilter): Page<Ticket>

    fun findByColumnId(columnId: Long): List<Ticket>

    fun update(ticket: Ticket): Ticket

    fun move(
        id: Long,
        columnId: Long,
    )

    fun softDelete(id: Long)

    fun restore(
        id: Long,
        todoColumnId: Long,
    )

    fun hardDelete(id: Long)

    fun moveByColumnId(
        fromColumnId: Long,
        toColumnId: Long,
    )

    fun findForAutoArchive(
        boardId: Long,
        doneColumnId: Long,
        thresholdEpochMillis: Long,
    ): List<Ticket>
}
