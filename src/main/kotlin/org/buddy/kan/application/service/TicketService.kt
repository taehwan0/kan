package org.buddy.kan.application.service

import org.buddy.kan.application.port.`in`.ticket.ArchiveTicketUseCase
import org.buddy.kan.application.port.`in`.ticket.CreateTicketUseCase
import org.buddy.kan.application.port.`in`.ticket.DeleteTicketUseCase
import org.buddy.kan.application.port.`in`.ticket.GetTicketUseCase
import org.buddy.kan.application.port.`in`.ticket.MoveTicketUseCase
import org.buddy.kan.application.port.`in`.ticket.RestoreTicketUseCase
import org.buddy.kan.application.port.`in`.ticket.UpdateTicketUseCase
import org.buddy.kan.application.port.out.BoardRepository
import org.buddy.kan.application.port.out.ColumnRepository
import org.buddy.kan.application.port.out.CommentRepository
import org.buddy.kan.application.port.out.HistoryRecorder
import org.buddy.kan.application.port.out.TicketRepository
import org.buddy.kan.application.port.out.Transactor
import org.buddy.kan.domain.board.BoardException
import org.buddy.kan.domain.column.ColumnException
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.history.ActionType
import org.buddy.kan.domain.ticket.Ticket
import org.buddy.kan.domain.ticket.TicketException
import org.buddy.kan.domain.ticket.TicketFilter
import org.springframework.stereotype.Service

@Service
class TicketService(
    private val boardRepo: BoardRepository,
    private val ticketRepo: TicketRepository,
    private val columnRepo: ColumnRepository,
    private val commentRepo: CommentRepository,
    private val transactor: Transactor,
    private val historyRecorder: HistoryRecorder,
) : CreateTicketUseCase,
    GetTicketUseCase,
    UpdateTicketUseCase,
    DeleteTicketUseCase,
    MoveTicketUseCase,
    ArchiveTicketUseCase,
    RestoreTicketUseCase {
    override fun createTicket(command: CreateTicketUseCase.CreateTicketCommand): Ticket {
        boardRepo.findById(command.boardId) ?: throw BoardException.NotFound(command.boardId)
        val todoColumn =
            columnRepo.findSystemColumnByBoardIdAndName(command.boardId, "TODO")
                ?: throw RuntimeException("TODO column not found for board ${command.boardId}")
        if (command.parentId != null) {
            val parentTicket =
                ticketRepo.findById(command.parentId)
                    ?: throw TicketException.NotFound(command.parentId)
            if (command.parentId == command.boardId) {
                throw TicketException.SelfParentReference(command.parentId)
            }
            if (parentTicket.parentId != null) {
                throw TicketException.ParentDepthExceeded()
            }
        }
        val saved =
            ticketRepo.save(
                Ticket(
                    boardId = command.boardId,
                    columnId = todoColumn.id,
                    milestoneId = command.milestoneId,
                    parentId = command.parentId,
                    title = command.title,
                    body = command.body,
                    priority = command.priority,
                    dueDate = command.dueDate,
                    createdBy = command.createdBy,
                ),
            )
        historyRecorder.record(
            ticketId = saved.id,
            action = ActionType.CREATED,
            snapshot = saved.toSnapshot(),
            triggeredBy = command.createdBy,
        )
        return saved
    }

    override fun getTicket(
        id: Long,
        includeChildren: Boolean,
        includeComments: Boolean,
    ): GetTicketUseCase.TicketDetail {
        val ticket = ticketRepo.findById(id) ?: throw TicketException.NotFound(id)
        val children =
            if (includeChildren) {
                ticketRepo.findAll(TicketFilter(parentId = id)).items
            } else {
                emptyList()
            }
        val comments =
            if (includeComments) {
                commentRepo.findByTicketId(id, 200, 0).items
            } else {
                emptyList()
            }
        return GetTicketUseCase.TicketDetail(ticket = ticket, children = children, comments = comments)
    }

    override fun listTickets(filter: TicketFilter): Page<Ticket> = ticketRepo.findAll(filter)

    override fun updateTicket(
        id: Long,
        command: UpdateTicketUseCase.UpdateTicketCommand,
    ): Ticket {
        val ticket = ticketRepo.findById(id) ?: throw TicketException.NotFound(id)
        if (command.parentId != null) {
            if (command.parentId == id) {
                throw TicketException.SelfParentReference(id)
            }
            val parentTicket =
                ticketRepo.findById(command.parentId)
                    ?: throw TicketException.NotFound(command.parentId)
            if (parentTicket.parentId != null) {
                throw TicketException.ParentDepthExceeded()
            }
        }
        val updated =
            ticket.copy(
                title = command.title ?: ticket.title,
                body = command.body ?: ticket.body,
                priority = command.priority ?: ticket.priority,
                milestoneId = command.milestoneId ?: ticket.milestoneId,
                parentId = command.parentId ?: ticket.parentId,
                dueDate = command.dueDate ?: ticket.dueDate,
            )
        val saved = ticketRepo.update(updated)
        historyRecorder.record(
            ticketId = saved.id,
            action = ActionType.UPDATED,
            snapshot = saved.toSnapshot(),
            triggeredBy = command.updatedBy,
        )
        return saved
    }

    override fun deleteTicket(
        id: Long,
        hard: Boolean,
        deletedBy: String,
    ) {
        val ticket = ticketRepo.findById(id) ?: throw TicketException.NotFound(id)
        if (!hard) {
            if (ticket.isDeleted) throw TicketException.AlreadyDeleted(id)
            ticketRepo.softDelete(id)
            historyRecorder.record(
                ticketId = id,
                action = ActionType.SOFT_DELETED,
                snapshot = ticket.toSnapshot(),
                triggeredBy = deletedBy,
            )
        } else {
            historyRecorder.record(
                ticketId = id,
                action = ActionType.HARD_DELETED,
                snapshot = ticket.toSnapshot(),
                triggeredBy = deletedBy,
            )
            ticketRepo.hardDelete(id)
        }
    }

    override fun moveTicket(
        id: Long,
        columnId: Long,
        movedBy: String,
    ): Ticket {
        val ticket = ticketRepo.findById(id) ?: throw TicketException.NotFound(id)
        val column = columnRepo.findById(columnId) ?: throw ColumnException.NotFound(columnId)
        if (column.boardId != ticket.boardId) throw TicketException.CrossBoardMove()
        ticketRepo.move(id, columnId)
        val moved = ticketRepo.findById(id)!!
        historyRecorder.record(
            ticketId = id,
            action = ActionType.COLUMN_CHANGED,
            snapshot = mapOf("fromColumnId" to ticket.columnId, "toColumnId" to columnId),
            triggeredBy = movedBy,
        )
        return moved
    }

    override fun archiveTicket(
        id: Long,
        archivedBy: String,
    ): Ticket {
        val ticket = ticketRepo.findById(id) ?: throw TicketException.NotFound(id)
        val archivedColumn =
            columnRepo.findSystemColumnByBoardIdAndName(ticket.boardId, "ARCHIVED")
                ?: throw RuntimeException("ARCHIVED column not found for board ${ticket.boardId}")
        ticketRepo.move(id, archivedColumn.id)
        val archived = ticketRepo.findById(id)!!
        historyRecorder.record(
            ticketId = id,
            action = ActionType.AUTO_ARCHIVED,
            snapshot = mapOf("fromColumnId" to ticket.columnId, "toColumnId" to archivedColumn.id),
            triggeredBy = archivedBy,
        )
        return archived
    }

    override fun restoreTicket(
        id: Long,
        restoredBy: String,
    ): Ticket {
        val ticket = ticketRepo.findById(id) ?: throw TicketException.NotFound(id)
        if (!ticket.isDeleted) throw TicketException.NotDeleted(id)
        val todoColumn =
            columnRepo.findSystemColumnByBoardIdAndName(ticket.boardId, "TODO")
                ?: throw RuntimeException("TODO column not found for board ${ticket.boardId}")
        ticketRepo.restore(id, todoColumn.id)
        val restored = ticketRepo.findById(id)!!
        historyRecorder.record(
            ticketId = id,
            action = ActionType.RESTORED,
            snapshot = restored.toSnapshot(),
            triggeredBy = restoredBy,
        )
        return restored
    }
}

private fun Ticket.toSnapshot(): Map<String, Any?> =
    mapOf(
        "id" to id,
        "boardId" to boardId,
        "columnId" to columnId,
        "milestoneId" to milestoneId,
        "parentId" to parentId,
        "title" to title,
        "body" to body,
        "priority" to priority.name,
        "dueDate" to dueDate?.toString(),
        "isDeleted" to isDeleted,
        "createdBy" to createdBy,
    )
