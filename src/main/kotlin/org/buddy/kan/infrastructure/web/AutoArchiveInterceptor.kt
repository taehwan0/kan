package org.buddy.kan.infrastructure.web

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.buddy.kan.application.port.out.BoardRepository
import org.buddy.kan.application.port.out.ColumnRepository
import org.buddy.kan.application.port.out.HistoryRecorder
import org.buddy.kan.application.port.out.TicketRepository
import org.buddy.kan.domain.history.ActionType
import org.buddy.kan.domain.ticket.Ticket
import org.springframework.stereotype.Component
import org.springframework.web.servlet.HandlerInterceptor

@Component
class AutoArchiveInterceptor(
    private val boardRepo: BoardRepository,
    private val ticketRepo: TicketRepository,
    private val columnRepo: ColumnRepository,
    private val historyRecorder: HistoryRecorder,
) : HandlerInterceptor {

    override fun preHandle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        handler: Any,
    ): Boolean {
        val boardId = extractBoardId(request.requestURI) ?: return true

        val board = boardRepo.findById(boardId) ?: return true
        if (board.autoArchiveDays == 0) return true

        val doneColumn = columnRepo.findSystemColumnByBoardIdAndName(boardId, "DONE") ?: return true
        val archivedColumn = columnRepo.findSystemColumnByBoardIdAndName(boardId, "ARCHIVED") ?: return true

        val thresholdMillis = System.currentTimeMillis() - board.autoArchiveDays.toLong() * 24 * 60 * 60 * 1000
        val tickets = ticketRepo.findForAutoArchive(boardId, doneColumn.id, thresholdMillis)

        tickets.forEach { ticket ->
            ticketRepo.move(ticket.id, archivedColumn.id)
            historyRecorder.record(ticket.id, ActionType.AUTO_ARCHIVED, ticket.toSnapshot(), "system")
        }

        return true
    }

    private fun extractBoardId(path: String): Long? {
        val match = Regex("/api/boards/(\\d+)").find(path)
        return match?.groupValues?.get(1)?.toLongOrNull()
    }

    private fun Ticket.toSnapshot(): Map<String, Any?> =
        mapOf(
            "ticket_id" to id,
            "board_id" to boardId,
            "column_id" to columnId,
            "title" to title,
            "priority" to priority.name,
        )
}
