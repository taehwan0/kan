package org.buddy.kan.adapter.`in`.web

import org.buddy.kan.adapter.`in`.web.dto.CommentResponse
import org.buddy.kan.adapter.`in`.web.dto.CreateTicketRequest
import org.buddy.kan.adapter.`in`.web.dto.MoveTicketRequest
import org.buddy.kan.adapter.`in`.web.dto.TicketDetailResponse
import org.buddy.kan.adapter.`in`.web.dto.TicketResponse
import org.buddy.kan.adapter.`in`.web.dto.UpdateTicketRequest
import org.buddy.kan.application.port.`in`.ticket.ArchiveTicketUseCase
import org.buddy.kan.application.port.`in`.ticket.CreateTicketUseCase
import org.buddy.kan.application.port.`in`.ticket.DeleteTicketUseCase
import org.buddy.kan.application.port.`in`.ticket.GetTicketUseCase
import org.buddy.kan.application.port.`in`.ticket.MoveTicketUseCase
import org.buddy.kan.application.port.`in`.ticket.RestoreTicketUseCase
import org.buddy.kan.application.port.`in`.ticket.UpdateTicketUseCase
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.ticket.Priority
import org.buddy.kan.domain.ticket.TicketException
import org.buddy.kan.domain.ticket.TicketFilter
import org.buddy.kan.infrastructure.web.UserContext
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import java.time.LocalDate

@RestController
class TicketController(
    private val createTicketUseCase: CreateTicketUseCase,
    private val getTicketUseCase: GetTicketUseCase,
    private val updateTicketUseCase: UpdateTicketUseCase,
    private val deleteTicketUseCase: DeleteTicketUseCase,
    private val moveTicketUseCase: MoveTicketUseCase,
    private val archiveTicketUseCase: ArchiveTicketUseCase,
    private val restoreTicketUseCase: RestoreTicketUseCase,
) {
    @PostMapping("/api/boards/{boardId}/tickets")
    @ResponseStatus(HttpStatus.CREATED)
    fun createTicket(
        @PathVariable boardId: Long,
        @Valid @RequestBody request: CreateTicketRequest,
    ): TicketResponse {
        val priority =
            try {
                Priority.valueOf(request.priority)
            } catch (e: IllegalArgumentException) {
                throw TicketException.InvalidPriority(request.priority)
            }
        val ticket =
            createTicketUseCase.createTicket(
                CreateTicketUseCase.CreateTicketCommand(
                    boardId = boardId,
                    title = request.title,
                    body = request.body,
                    priority = priority,
                    milestoneId = request.milestoneId,
                    parentId = request.parentId,
                    dueDate = request.dueDate,
                    createdBy = UserContext.get(),
                ),
            )
        return TicketResponse.from(ticket)
    }

    @GetMapping("/api/boards/{boardId}/tickets")
    fun listTickets(
        @PathVariable boardId: Long,
        @RequestParam(required = false) column: String?,
        @RequestParam(required = false) milestone: String?,
        @RequestParam(required = false) priority: String?,
        @RequestParam(required = false) label: String?,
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
        val page = getTicketUseCase.listTickets(filter)
        return Page(
            items = page.items.map { TicketResponse.from(it) },
            total = page.total,
            limit = page.limit,
            offset = page.offset,
        )
    }

    @GetMapping("/api/tickets/{ticketId}")
    fun getTicket(
        @PathVariable ticketId: Long,
        @RequestParam(defaultValue = "false") includeChildren: Boolean,
        @RequestParam(defaultValue = "false") includeComments: Boolean,
    ): TicketDetailResponse {
        val detail = getTicketUseCase.getTicket(ticketId, includeChildren, includeComments)
        return TicketDetailResponse(
            ticket = TicketResponse.from(detail.ticket),
            children = detail.children.map { TicketResponse.from(it) },
            comments = detail.comments.map { CommentResponse.from(it) },
        )
    }

    @PutMapping("/api/tickets/{ticketId}")
    fun updateTicket(
        @PathVariable ticketId: Long,
        @Valid @RequestBody request: UpdateTicketRequest,
    ): TicketResponse {
        val priority =
            request.priority?.let {
                try {
                    Priority.valueOf(it)
                } catch (e: IllegalArgumentException) {
                    throw TicketException.InvalidPriority(it)
                }
            }
        val ticket =
            updateTicketUseCase.updateTicket(
                ticketId,
                UpdateTicketUseCase.UpdateTicketCommand(
                    title = request.title,
                    body = request.body,
                    priority = priority,
                    milestoneId = request.milestoneId,
                    parentId = request.parentId,
                    dueDate = request.dueDate,
                    updatedBy = UserContext.get(),
                ),
            )
        return TicketResponse.from(ticket)
    }

    @PatchMapping("/api/tickets/{ticketId}/move")
    fun moveTicket(
        @PathVariable ticketId: Long,
        @Valid @RequestBody request: MoveTicketRequest,
    ): TicketResponse {
        val ticket = moveTicketUseCase.moveTicket(ticketId, request.columnId, UserContext.get())
        return TicketResponse.from(ticket)
    }

    @DeleteMapping("/api/tickets/{ticketId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteTicket(
        @PathVariable ticketId: Long,
        @RequestParam(defaultValue = "false") hard: Boolean,
    ) {
        deleteTicketUseCase.deleteTicket(ticketId, hard, UserContext.get())
    }

    @PostMapping("/api/tickets/{ticketId}/restore")
    fun restoreTicket(
        @PathVariable ticketId: Long,
    ): TicketResponse {
        val ticket = restoreTicketUseCase.restoreTicket(ticketId, UserContext.get())
        return TicketResponse.from(ticket)
    }

    @PostMapping("/api/tickets/{ticketId}/archive")
    fun archiveTicket(
        @PathVariable ticketId: Long,
    ): TicketResponse {
        val ticket = archiveTicketUseCase.archiveTicket(ticketId, UserContext.get())
        return TicketResponse.from(ticket)
    }
}
