package org.buddy.kan.application.port.out

import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.ticket.Ticket
import org.buddy.kan.domain.ticket.TicketFilter

interface SearchRepository {
    fun search(
        query: String?,
        filter: TicketFilter,
    ): Page<Ticket>
}
