package org.buddy.kan.application.service

import org.buddy.kan.application.port.out.BoardRepository
import org.buddy.kan.application.port.out.ColumnRepository
import org.buddy.kan.application.port.out.Transactor
import org.buddy.kan.domain.board.Board
import org.buddy.kan.domain.board.BoardException
import org.buddy.kan.domain.column.Column
import org.buddy.kan.domain.column.ColumnException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDateTime

class ColumnServiceTest {
    private val boardRepo: BoardRepository = mock()
    private val columnRepo: ColumnRepository = mock()
    private val transactor: Transactor =
        mock {
            on { withTransaction(any<() -> Any>()) } doAnswer { it.getArgument<() -> Any>(0).invoke() }
        }
    private val service = ColumnService(boardRepo, columnRepo, transactor)

    private fun board(id: Long = 1L) =
        Board(
            id = id,
            name = "Board $id",
            createdBy = "user1",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
        )

    private fun systemColumn(
        boardId: Long,
        name: String,
        position: Int,
    ) = Column(
        id = position.toLong(),
        boardId = boardId,
        name = name,
        position = position,
        isSystem = true,
    )

    private fun customColumn(
        id: Long = 10L,
        boardId: Long = 1L,
        name: String = "Custom",
        position: Int = 2,
    ) = Column(
        id = id,
        boardId = boardId,
        name = name,
        position = position,
        isSystem = false,
    )

    @Test
    fun `createColumn - 정상`() {
        val boardId = 1L
        val wip = systemColumn(boardId, "WIP", 1)
        val done = systemColumn(boardId, "DONE", 3)
        whenever(boardRepo.findById(boardId)).thenReturn(board(boardId))
        whenever(columnRepo.findSystemColumnByBoardIdAndName(boardId, "WIP")).thenReturn(wip)
        whenever(columnRepo.findSystemColumnByBoardIdAndName(boardId, "DONE")).thenReturn(done)
        whenever(columnRepo.findByBoardIdAndName(boardId, "Sprint 1")).thenReturn(null)
        val saved = customColumn(id = 10L, boardId = boardId, name = "Sprint 1", position = 2)
        whenever(columnRepo.save(any())).thenReturn(saved)

        val result = service.createColumn(boardId, "Sprint 1", 2)

        verify(columnRepo).shiftPositionsDown(boardId, 2)
        verify(columnRepo).save(any())
        assert(result.name == "Sprint 1")
    }

    @Test
    fun `createColumn - 보드 없으면 BoardException NotFound`() {
        whenever(boardRepo.findById(99L)).thenReturn(null)

        assertThrows<BoardException.NotFound> {
            service.createColumn(99L, "X", 2)
        }
    }

    @Test
    fun `createColumn - WIP 위치 이하면 InvalidPosition 예외`() {
        val boardId = 1L
        val wip = systemColumn(boardId, "WIP", 1)
        val done = systemColumn(boardId, "DONE", 2)
        whenever(boardRepo.findById(boardId)).thenReturn(board(boardId))
        whenever(columnRepo.findSystemColumnByBoardIdAndName(boardId, "WIP")).thenReturn(wip)
        whenever(columnRepo.findSystemColumnByBoardIdAndName(boardId, "DONE")).thenReturn(done)

        assertThrows<ColumnException.InvalidPosition> {
            service.createColumn(boardId, "X", 1)
        }
    }

    @Test
    fun `createColumn - DONE 위치 이상이면 InvalidPosition 예외`() {
        val boardId = 1L
        val wip = systemColumn(boardId, "WIP", 1)
        val done = systemColumn(boardId, "DONE", 2)
        whenever(boardRepo.findById(boardId)).thenReturn(board(boardId))
        whenever(columnRepo.findSystemColumnByBoardIdAndName(boardId, "WIP")).thenReturn(wip)
        whenever(columnRepo.findSystemColumnByBoardIdAndName(boardId, "DONE")).thenReturn(done)

        assertThrows<ColumnException.InvalidPosition> {
            service.createColumn(boardId, "X", 2)
        }
    }

    @Test
    fun `createColumn - 이름 중복 시 DuplicateName 예외`() {
        val boardId = 1L
        val wip = systemColumn(boardId, "WIP", 1)
        val done = systemColumn(boardId, "DONE", 3)
        whenever(boardRepo.findById(boardId)).thenReturn(board(boardId))
        whenever(columnRepo.findSystemColumnByBoardIdAndName(boardId, "WIP")).thenReturn(wip)
        whenever(columnRepo.findSystemColumnByBoardIdAndName(boardId, "DONE")).thenReturn(done)
        whenever(columnRepo.findByBoardIdAndName(boardId, "Existing")).thenReturn(customColumn(position = 2))

        assertThrows<ColumnException.DuplicateName> {
            service.createColumn(boardId, "Existing", 2)
        }
    }

    @Test
    fun `getColumn - 정상`() {
        val col = customColumn(id = 1L)
        whenever(columnRepo.findById(1L)).thenReturn(col)

        val result = service.getColumn(1L)

        assert(result.id == 1L)
    }

    @Test
    fun `getColumn - 없으면 NotFound 예외`() {
        whenever(columnRepo.findById(99L)).thenReturn(null)

        assertThrows<ColumnException.NotFound> {
            service.getColumn(99L)
        }
    }

    @Test
    fun `listColumns - 정상`() {
        val cols = listOf(customColumn(1L, position = 2), customColumn(2L, position = 3))
        whenever(columnRepo.findByBoardId(1L)).thenReturn(cols)

        val result = service.listColumns(1L)

        assert(result.size == 2)
    }

    @Test
    fun `deleteColumn - 정상`() {
        val col = customColumn(id = 10L, boardId = 1L, position = 2)
        whenever(columnRepo.findById(10L)).thenReturn(col)

        service.deleteColumn(10L)

        verify(columnRepo).shiftPositionsUp(1L, 2)
        verify(columnRepo).delete(10L)
    }

    @Test
    fun `deleteColumn - 없으면 NotFound 예외`() {
        whenever(columnRepo.findById(99L)).thenReturn(null)

        assertThrows<ColumnException.NotFound> {
            service.deleteColumn(99L)
        }
    }

    @Test
    fun `deleteColumn - 시스템 컬럼이면 SystemColumnImmutable 예외`() {
        val col = systemColumn(1L, "WIP", 1)
        whenever(columnRepo.findById(1L)).thenReturn(col)

        assertThrows<ColumnException.SystemColumnImmutable> {
            service.deleteColumn(1L)
        }
        verify(columnRepo, never()).delete(any())
    }
}
