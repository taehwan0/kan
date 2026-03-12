package org.buddy.kan.application.service

import org.buddy.kan.application.port.`in`.ticket.CreateTicketUseCase
import org.buddy.kan.application.port.`in`.ticket.UpdateTicketUseCase
import org.buddy.kan.application.port.out.BoardRepository
import org.buddy.kan.application.port.out.ColumnRepository
import org.buddy.kan.application.port.out.CommentRepository
import org.buddy.kan.application.port.out.HistoryRecorder
import org.buddy.kan.application.port.out.TicketRepository
import org.buddy.kan.application.port.out.Transactor
import org.buddy.kan.domain.board.Board
import org.buddy.kan.domain.board.BoardException
import org.buddy.kan.domain.column.Column
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.history.ActionType
import org.buddy.kan.domain.ticket.Priority
import org.buddy.kan.domain.ticket.Ticket
import org.buddy.kan.domain.ticket.TicketException
import org.buddy.kan.domain.ticket.TicketFilter
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDateTime

class TicketServiceTest {
    private val boardRepo: BoardRepository = mock()
    private val ticketRepo: TicketRepository = mock()
    private val columnRepo: ColumnRepository = mock()
    private val commentRepo: CommentRepository = mock()
    private val transactor: Transactor =
        mock {
            on { withTransaction(any<() -> Any>()) } doAnswer { it.getArgument<() -> Any>(0).invoke() }
        }
    private val historyRecorder: HistoryRecorder = mock()
    private val service = TicketService(boardRepo, ticketRepo, columnRepo, commentRepo, transactor, historyRecorder)

    private fun board(id: Long = 1L) =
        Board(
            id = id,
            name = "Board $id",
            description = "",
            autoArchiveDays = 7,
            createdBy = "user1",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
        )

    private fun column(
        id: Long = 10L,
        boardId: Long = 1L,
        name: String = "TODO",
    ) = Column(
        id = id,
        boardId = boardId,
        name = name,
        position = 0,
        isSystem = true,
        createdAt = LocalDateTime.now(),
    )

    private fun ticket(
        id: Long = 100L,
        boardId: Long = 1L,
        columnId: Long = 10L,
        parentId: Long? = null,
        isDeleted: Boolean = false,
    ) = Ticket(
        id = id,
        boardId = boardId,
        columnId = columnId,
        parentId = parentId,
        title = "Ticket $id",
        body = "",
        priority = Priority.MEDIUM,
        isDeleted = isDeleted,
        createdBy = "user1",
        createdAt = LocalDateTime.now(),
        updatedAt = LocalDateTime.now(),
    )

    // ---- createTicket ----

    @Test
    fun `createTicket - 정상`() {
        val command =
            CreateTicketUseCase.CreateTicketCommand(
                boardId = 1L,
                title = "New Ticket",
                createdBy = "user1",
            )
        whenever(boardRepo.findById(1L)).thenReturn(board(1L))
        whenever(columnRepo.findSystemColumnByBoardIdAndName(1L, "TODO")).thenReturn(column(10L))
        whenever(ticketRepo.save(any())).thenReturn(ticket(100L))

        val result = service.createTicket(command)

        verify(ticketRepo).save(any())
        verify(historyRecorder).record(eq(100L), eq(ActionType.CREATED), any(), eq("user1"))
        assert(result.id == 100L)
    }

    @Test
    fun `createTicket - 보드 없으면 BoardException NotFound`() {
        val command =
            CreateTicketUseCase.CreateTicketCommand(
                boardId = 99L,
                title = "Ticket",
                createdBy = "user1",
            )
        whenever(boardRepo.findById(99L)).thenReturn(null)

        assertThrows<BoardException.NotFound> { service.createTicket(command) }
        verify(ticketRepo, never()).save(any())
        verify(historyRecorder, never()).record(any(), any(), any(), any())
    }

    @Test
    fun `createTicket - 부모 자기 참조이면 SelfParentReference`() {
        // parentId == boardId 케이스 (스펙 명시)
        val command =
            CreateTicketUseCase.CreateTicketCommand(
                boardId = 1L,
                title = "Ticket",
                parentId = 1L,
                createdBy = "user1",
            )
        whenever(boardRepo.findById(1L)).thenReturn(board(1L))
        whenever(columnRepo.findSystemColumnByBoardIdAndName(1L, "TODO")).thenReturn(column(10L))
        whenever(ticketRepo.findById(1L)).thenReturn(ticket(1L))

        assertThrows<TicketException.SelfParentReference> { service.createTicket(command) }
        verify(historyRecorder, never()).record(any(), any(), any(), any())
    }

    @Test
    fun `createTicket - 부모가 이미 자식이면 ParentDepthExceeded`() {
        val command =
            CreateTicketUseCase.CreateTicketCommand(
                boardId = 1L,
                title = "Ticket",
                parentId = 50L,
                createdBy = "user1",
            )
        whenever(boardRepo.findById(1L)).thenReturn(board(1L))
        whenever(columnRepo.findSystemColumnByBoardIdAndName(1L, "TODO")).thenReturn(column(10L))
        // parentTicket already has a parent (depth 2 would become 3)
        whenever(ticketRepo.findById(50L)).thenReturn(ticket(50L, parentId = 10L))

        assertThrows<TicketException.ParentDepthExceeded> { service.createTicket(command) }
        verify(historyRecorder, never()).record(any(), any(), any(), any())
    }

    // ---- getTicket ----

    @Test
    fun `getTicket - 정상 (includeChildren=false, includeComments=false)`() {
        whenever(ticketRepo.findById(100L)).thenReturn(ticket(100L))

        val result = service.getTicket(100L)

        assert(result.ticket.id == 100L)
        assert(result.children.isEmpty())
        assert(result.comments.isEmpty())
    }

    @Test
    fun `getTicket - 없으면 TicketException NotFound`() {
        whenever(ticketRepo.findById(999L)).thenReturn(null)

        assertThrows<TicketException.NotFound> { service.getTicket(999L) }
    }

    // ---- listTickets ----

    @Test
    fun `listTickets - 정상`() {
        val filter = TicketFilter(boardId = 1L)
        val page = Page(items = listOf(ticket(1L), ticket(2L)), total = 2L, limit = 50, offset = 0)
        whenever(ticketRepo.findAll(filter)).thenReturn(page)

        val result = service.listTickets(filter)

        assert(result.total == 2L)
        assert(result.items.size == 2)
    }

    // ---- updateTicket ----

    @Test
    fun `updateTicket - 정상`() {
        val original = ticket(100L)
        val updated = original.copy(title = "Updated")
        whenever(ticketRepo.findById(100L)).thenReturn(original)
        whenever(ticketRepo.update(any())).thenReturn(updated)

        val result =
            service.updateTicket(
                100L,
                UpdateTicketUseCase.UpdateTicketCommand(title = "Updated", updatedBy = "user1"),
            )

        assert(result.title == "Updated")
        verify(ticketRepo).update(any())
        verify(historyRecorder).record(eq(100L), eq(ActionType.UPDATED), any(), eq("user1"))
    }

    @Test
    fun `updateTicket - 없으면 NotFound`() {
        whenever(ticketRepo.findById(999L)).thenReturn(null)

        assertThrows<TicketException.NotFound> {
            service.updateTicket(999L, UpdateTicketUseCase.UpdateTicketCommand(updatedBy = "user1"))
        }
        verify(historyRecorder, never()).record(any(), any(), any(), any())
    }

    // ---- deleteTicket ----

    @Test
    fun `deleteTicket - soft 정상`() {
        whenever(ticketRepo.findById(100L)).thenReturn(ticket(100L, isDeleted = false))

        service.deleteTicket(100L, hard = false, deletedBy = "user1")

        verify(ticketRepo).softDelete(100L)
        verify(ticketRepo, never()).hardDelete(any())
        verify(historyRecorder).record(eq(100L), eq(ActionType.SOFT_DELETED), any(), eq("user1"))
    }

    @Test
    fun `deleteTicket - soft 이미 삭제된 경우 AlreadyDeleted`() {
        whenever(ticketRepo.findById(100L)).thenReturn(ticket(100L, isDeleted = true))

        assertThrows<TicketException.AlreadyDeleted> {
            service.deleteTicket(100L, hard = false, deletedBy = "user1")
        }
        verify(historyRecorder, never()).record(any(), any(), any(), any())
    }

    @Test
    fun `deleteTicket - hard 정상`() {
        whenever(ticketRepo.findById(100L)).thenReturn(ticket(100L))

        service.deleteTicket(100L, hard = true, deletedBy = "user1")

        verify(ticketRepo).hardDelete(100L)
        verify(ticketRepo, never()).softDelete(any())
        verify(historyRecorder).record(eq(100L), eq(ActionType.HARD_DELETED), any(), eq("user1"))
    }

    // ---- moveTicket ----

    @Test
    fun `moveTicket - 정상`() {
        val t = ticket(100L, boardId = 1L, columnId = 10L)
        val col = column(20L, boardId = 1L, name = "WIP")
        val moved = t.copy(columnId = 20L)
        whenever(ticketRepo.findById(100L)).thenReturn(t).thenReturn(moved)
        whenever(columnRepo.findById(20L)).thenReturn(col)

        val result = service.moveTicket(100L, 20L, "user1")

        verify(ticketRepo).move(100L, 20L)
        verify(historyRecorder).record(eq(100L), eq(ActionType.COLUMN_CHANGED), any(), eq("user1"))
        assert(result.columnId == 20L)
    }

    @Test
    fun `moveTicket - 다른 보드 컬럼이면 CrossBoardMove`() {
        val t = ticket(100L, boardId = 1L)
        val col = column(20L, boardId = 2L, name = "TODO")
        whenever(ticketRepo.findById(100L)).thenReturn(t)
        whenever(columnRepo.findById(20L)).thenReturn(col)

        assertThrows<TicketException.CrossBoardMove> {
            service.moveTicket(100L, 20L, "user1")
        }
        verify(historyRecorder, never()).record(any(), any(), any(), any())
    }

    // ---- archiveTicket ----

    @Test
    fun `archiveTicket - 정상`() {
        val t = ticket(100L, boardId = 1L, columnId = 10L)
        val archivedCol = column(40L, boardId = 1L, name = "ARCHIVED")
        val archived = t.copy(columnId = 40L)
        whenever(ticketRepo.findById(100L)).thenReturn(t).thenReturn(archived)
        whenever(columnRepo.findSystemColumnByBoardIdAndName(1L, "ARCHIVED")).thenReturn(archivedCol)

        val result = service.archiveTicket(100L, "user1")

        verify(ticketRepo).move(100L, 40L)
        verify(historyRecorder).record(eq(100L), eq(ActionType.AUTO_ARCHIVED), any(), eq("user1"))
        assert(result.columnId == 40L)
    }

    // ---- restoreTicket ----

    @Test
    fun `restoreTicket - 정상`() {
        val t = ticket(100L, boardId = 1L, isDeleted = true)
        val todoCol = column(10L, boardId = 1L, name = "TODO")
        val restored = t.copy(isDeleted = false, columnId = 10L)
        whenever(ticketRepo.findById(100L)).thenReturn(t).thenReturn(restored)
        whenever(columnRepo.findSystemColumnByBoardIdAndName(1L, "TODO")).thenReturn(todoCol)

        val result = service.restoreTicket(100L, "user1")

        verify(ticketRepo).restore(100L, 10L)
        verify(historyRecorder).record(eq(100L), eq(ActionType.RESTORED), any(), eq("user1"))
        assert(!result.isDeleted)
    }

    @Test
    fun `restoreTicket - 삭제되지 않은 티켓이면 NotDeleted`() {
        whenever(ticketRepo.findById(100L)).thenReturn(ticket(100L, isDeleted = false))

        assertThrows<TicketException.NotDeleted> {
            service.restoreTicket(100L, "user1")
        }
        verify(historyRecorder, never()).record(any(), any(), any(), any())
    }
}
