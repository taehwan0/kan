package org.buddy.kan.application.service

import org.buddy.kan.application.port.`in`.search.SearchUseCase
import org.buddy.kan.application.port.out.SearchRepository
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.ticket.Ticket
import org.buddy.kan.domain.ticket.TicketFilter
import org.springframework.stereotype.Service

@Service
class SearchService(
    private val searchRepo: SearchRepository,
) : SearchUseCase {
    override fun search(
        query: String?,
        filter: TicketFilter,
    ): Page<Ticket> = searchRepo.search(query, filter)
}
