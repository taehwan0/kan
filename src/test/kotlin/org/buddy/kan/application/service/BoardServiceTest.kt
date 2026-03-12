package org.buddy.kan.application.service

import org.buddy.kan.application.port.`in`.board.CreateBoardUseCase
import org.buddy.kan.application.port.`in`.board.UpdateBoardUseCase
import org.buddy.kan.application.port.out.BoardRepository
import org.buddy.kan.application.port.out.ColumnRepository
import org.buddy.kan.application.port.out.Transactor
import org.buddy.kan.domain.board.Board
import org.buddy.kan.domain.board.BoardException
import org.buddy.kan.domain.common.Page
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDateTime

class BoardServiceTest {
    private val boardRepo: BoardRepository = mock()
    private val columnRepo: ColumnRepository = mock()
    private val transactor: Transactor =
        mock {
            on { withTransaction(any<() -> Any>()) } doAnswer { it.getArgument<() -> Any>(0).invoke() }
        }
    private val service = BoardService(boardRepo, columnRepo, transactor)

    private fun board(
        id: Long = 1L,
        name: String = "Test Board",
    ) = Board(
        id = id,
        name = name,
        description = "",
        autoArchiveDays = 7,
        createdBy = "user1",
        createdAt = LocalDateTime.now(),
        updatedAt = LocalDateTime.now(),
    )

    @Test
    fun `createBoard - 정상`() {
        val command =
            CreateBoardUseCase.CreateBoardCommand(
                name = "My Board",
                description = "desc",
                autoArchiveDays = 7,
                createdBy = "user1",
            )
        whenever(boardRepo.findByName("My Board")).thenReturn(null)
        whenever(boardRepo.save(any())).thenReturn(board(1L, "My Board"))
        whenever(columnRepo.initializeSystemColumns(1L)).thenReturn(emptyList())

        val result = service.createBoard(command)

        verify(boardRepo).save(any())
        verify(columnRepo).initializeSystemColumns(1L)
        assert(result.name == "My Board")
    }

    @Test
    fun `createBoard - 이름 중복 시 DuplicateName 예외`() {
        val command =
            CreateBoardUseCase.CreateBoardCommand(
                name = "Duplicate",
                createdBy = "user1",
            )
        whenever(boardRepo.findByName("Duplicate")).thenReturn(board(name = "Duplicate"))

        assertThrows<BoardException.DuplicateName> {
            service.createBoard(command)
        }
        verify(boardRepo, never()).save(any())
    }

    @Test
    fun `getBoard - 정상`() {
        whenever(boardRepo.findById(1L)).thenReturn(board(1L))

        val result = service.getBoard(1L)

        assert(result.id == 1L)
    }

    @Test
    fun `getBoard - 없으면 NotFound 예외`() {
        whenever(boardRepo.findById(99L)).thenReturn(null)

        assertThrows<BoardException.NotFound> {
            service.getBoard(99L)
        }
    }

    @Test
    fun `listBoards - 정상`() {
        val page = Page(items = listOf(board(1L), board(2L)), total = 2L, limit = 50, offset = 0)
        whenever(boardRepo.findAll(50, 0)).thenReturn(page)

        val result = service.listBoards(50, 0)

        assert(result.total == 2L)
        assert(result.items.size == 2)
    }

    @Test
    fun `updateBoard - 정상 (name 변경)`() {
        val original = board(1L, "Old Name")
        val updated = original.copy(name = "New Name")
        whenever(boardRepo.findById(1L)).thenReturn(original)
        whenever(boardRepo.findByName("New Name")).thenReturn(null)
        whenever(boardRepo.update(any())).thenReturn(updated)

        val result = service.updateBoard(1L, UpdateBoardUseCase.UpdateBoardCommand(name = "New Name"))

        assert(result.name == "New Name")
        verify(boardRepo).update(any())
    }

    @Test
    fun `updateBoard - name 중복 시 DuplicateName 예외`() {
        whenever(boardRepo.findById(1L)).thenReturn(board(1L, "Board A"))
        whenever(boardRepo.findByName("Board B")).thenReturn(board(2L, "Board B"))

        assertThrows<BoardException.DuplicateName> {
            service.updateBoard(1L, UpdateBoardUseCase.UpdateBoardCommand(name = "Board B"))
        }
        verify(boardRepo, never()).update(any())
    }

    @Test
    fun `updateBoard - 없으면 NotFound 예외`() {
        whenever(boardRepo.findById(99L)).thenReturn(null)

        assertThrows<BoardException.NotFound> {
            service.updateBoard(99L, UpdateBoardUseCase.UpdateBoardCommand(name = "X"))
        }
    }

    @Test
    fun `deleteBoard - force=false 이면 ForceDeleteRequired 예외`() {
        assertThrows<BoardException.ForceDeleteRequired> {
            service.deleteBoard(1L, force = false)
        }
        verify(boardRepo, never()).delete(any())
    }

    @Test
    fun `deleteBoard - force=true 이면 정상 삭제`() {
        whenever(boardRepo.findById(1L)).thenReturn(board(1L))

        service.deleteBoard(1L, force = true)

        verify(boardRepo).delete(1L)
    }
}
