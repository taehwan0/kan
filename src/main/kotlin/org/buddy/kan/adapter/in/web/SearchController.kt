package org.buddy.kan.adapter.`in`.web

import org.buddy.kan.adapter.`in`.web.dto.TicketResponse
import org.buddy.kan.application.port.`in`.search.SearchUseCase
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.ticket.Priority
import org.buddy.kan.domain.ticket.TicketException
import org.buddy.kan.domain.ticket.TicketFilter
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
class SearchController(
    private val searchUseCase: SearchUseCase,
) {
    @GetMapping("/api/search")
    fun search(
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) boardId: Long?,
        @RequestParam(required = false) column: String?,
        @RequestParam(required = false) milestone: String?,
        @RequestParam(required = false) priority: String?,
        @RequestParam(required = false) author: String?,
        @RequestParam(required = false) dueDateBefore: LocalDate?,
        @RequestParam(required = false) dueDateAfter: LocalDate?,
        @RequestParam(defaultValue = "false") includeDeleted: Boolean,
        @RequestParam(defaultValue = "50") limit: Int,
        @RequestParam(defaultValue = "0") offset: Int,
    ): Page<TicketResponse> {
        val columnId = column?.toLongOrNull()
        val columnName = if (columnId == null) column else null
        val milestoneId = milestone?.toLongOrNull()
        val priorityEnum =
            priority?.let {
                try {
                    Priority.valueOf(it)
                } catch (e: IllegalArgumentException) {
                    throw TicketException.InvalidPriority(it)
                }
            }
        val filter =
            TicketFilter(
                boardId = boardId,
                columnId = columnId,
                columnName = columnName,
                milestoneId = milestoneId,
                priority = priorityEnum,
                author = author,
                dueDateBefore = dueDateBefore,
                dueDateAfter = dueDateAfter,
                includeDeleted = includeDeleted,
                limit = limit,
                offset = offset,
            )
        val page = searchUseCase.search(q, filter)
        return Page(
            items = page.items.map { TicketResponse.from(it) },
            total = page.total,
            limit = page.limit,
            offset = page.offset,
        )
    }
}
