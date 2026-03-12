package org.buddy.kan.application.port.`in`.search

import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.ticket.Ticket
import org.buddy.kan.domain.ticket.TicketFilter

interface SearchUseCase {
    fun search(
        query: String?,
        filter: TicketFilter,
    ): Page<Ticket>
}
