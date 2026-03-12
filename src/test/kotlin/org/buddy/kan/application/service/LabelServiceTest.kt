package org.buddy.kan.application.service

import org.buddy.kan.application.port.`in`.label.CreateLabelUseCase
import org.buddy.kan.application.port.`in`.label.UpdateLabelUseCase
import org.buddy.kan.application.port.out.BoardRepository
import org.buddy.kan.application.port.out.LabelRepository
import org.buddy.kan.domain.board.Board
import org.buddy.kan.domain.board.BoardException
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.label.Label
import org.buddy.kan.domain.label.LabelException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDateTime

class LabelServiceTest {
    private val boardRepo: BoardRepository = mock()
    private val labelRepo: LabelRepository = mock()
    private val service = LabelService(boardRepo, labelRepo)

    private fun board(id: Long = 1L) =
        Board(
            id = id,
            name = "Board $id",
            createdBy = "user1",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
        )

    private fun label(
        id: Long = 1L,
        boardId: Long = 1L,
        name: String = "Label $id",
    ) = Label(
        id = id,
        boardId = boardId,
        name = name,
        color = "#FF0000",
        createdBy = "user1",
        createdAt = LocalDateTime.now(),
    )

    // --- createLabel ---

    @Test
    fun `createLabel - 정상`() {
        val boardId = 1L
        whenever(boardRepo.findById(boardId)).thenReturn(board(boardId))
        whenever(labelRepo.findByBoardIdAndName(boardId, "MyLabel")).thenReturn(null)
        val saved = label(id = 1L, boardId = boardId, name = "MyLabel")
        whenever(labelRepo.save(any())).thenReturn(saved)

        val command =
            CreateLabelUseCase.CreateLabelCommand(
                boardId = boardId,
                name = "MyLabel",
                color = "#FF0000",
                createdBy = "user1",
            )
        val result = service.createLabel(command)

        verify(boardRepo).findById(boardId)
        verify(labelRepo).findByBoardIdAndName(boardId, "MyLabel")
        verify(labelRepo).save(any())
        assert(result.id == 1L)
    }

    @Test
    fun `createLabel - 보드 없으면 BoardException NotFound`() {
        whenever(boardRepo.findById(99L)).thenReturn(null)

        assertThrows<BoardException.NotFound> {
            service.createLabel(
                CreateLabelUseCase.CreateLabelCommand(
                    boardId = 99L,
                    name = "X",
                    createdBy = "user1",
                ),
            )
        }
    }

    @Test
    fun `createLabel - 이름 중복이면 LabelException DuplicateName`() {
        val boardId = 1L
        whenever(boardRepo.findById(boardId)).thenReturn(board(boardId))
        whenever(labelRepo.findByBoardIdAndName(boardId, "Dup")).thenReturn(label(name = "Dup"))

        assertThrows<LabelException.DuplicateName> {
            service.createLabel(
                CreateLabelUseCase.CreateLabelCommand(
                    boardId = boardId,
                    name = "Dup",
                    createdBy = "user1",
                ),
            )
        }
    }

    // --- getLabel ---

    @Test
    fun `getLabel - 정상`() {
        val l = label(id = 1L)
        whenever(labelRepo.findById(1L)).thenReturn(l)

        val result = service.getLabel(1L)

        assert(result.id == 1L)
    }

    @Test
    fun `getLabel - 없으면 LabelException NotFound`() {
        whenever(labelRepo.findById(99L)).thenReturn(null)

        assertThrows<LabelException.NotFound> {
            service.getLabel(99L)
        }
    }

    // --- listLabels ---

    @Test
    fun `listLabels - 정상`() {
        val page =
            Page(
                items = listOf(label(1L), label(2L)),
                total = 2L,
                limit = 50,
                offset = 0,
            )
        whenever(labelRepo.findByBoardId(1L, 50, 0)).thenReturn(page)

        val result = service.listLabels(1L, 50, 0)

        assert(result.items.size == 2)
        assert(result.total == 2L)
    }

    // --- updateLabel ---

    @Test
    fun `updateLabel - 정상`() {
        val existing = label(id = 1L, name = "Old")
        val updated = existing.copy(name = "New", color = "#00FF00")
        whenever(labelRepo.findById(1L)).thenReturn(existing)
        whenever(labelRepo.findByBoardIdAndName(existing.boardId, "New")).thenReturn(null)
        whenever(labelRepo.update(any())).thenReturn(updated)

        val result = service.updateLabel(1L, UpdateLabelUseCase.UpdateLabelCommand(name = "New", color = "#00FF00"))

        verify(labelRepo).update(any())
        assert(result.name == "New")
        assert(result.color == "#00FF00")
    }

    @Test
    fun `updateLabel - 없으면 LabelException NotFound`() {
        whenever(labelRepo.findById(99L)).thenReturn(null)

        assertThrows<LabelException.NotFound> {
            service.updateLabel(99L, UpdateLabelUseCase.UpdateLabelCommand(name = "X"))
        }
    }

    @Test
    fun `updateLabel - 이름 중복이면 LabelException DuplicateName`() {
        val existing = label(id = 1L, name = "Old")
        whenever(labelRepo.findById(1L)).thenReturn(existing)
        whenever(labelRepo.findByBoardIdAndName(existing.boardId, "Dup")).thenReturn(label(id = 2L, name = "Dup"))

        assertThrows<LabelException.DuplicateName> {
            service.updateLabel(1L, UpdateLabelUseCase.UpdateLabelCommand(name = "Dup"))
        }
    }

    // --- deleteLabel ---

    @Test
    fun `deleteLabel - 정상`() {
        val l = label(id = 1L)
        whenever(labelRepo.findById(1L)).thenReturn(l)

        service.deleteLabel(1L)

        verify(labelRepo).delete(1L)
    }

    @Test
    fun `deleteLabel - 없으면 LabelException NotFound`() {
        whenever(labelRepo.findById(99L)).thenReturn(null)

        assertThrows<LabelException.NotFound> {
            service.deleteLabel(99L)
        }
    }

    // --- attachLabel ---

    @Test
    fun `attachLabel - 정상`() {
        val l = label(id = 1L)
        whenever(labelRepo.findById(1L)).thenReturn(l)
        whenever(labelRepo.isAttached(10L, 1L)).thenReturn(false)

        service.attachLabel(10L, 1L, "user1")

        verify(labelRepo).attachToTicket(10L, 1L)
    }

    @Test
    fun `attachLabel - 이미 부착되어 있으면 LabelException AlreadyAttached`() {
        val l = label(id = 1L)
        whenever(labelRepo.findById(1L)).thenReturn(l)
        whenever(labelRepo.isAttached(10L, 1L)).thenReturn(true)

        assertThrows<LabelException.AlreadyAttached> {
            service.attachLabel(10L, 1L, "user1")
        }
    }

    // --- detachLabel ---

    @Test
    fun `detachLabel - 정상`() {
        val l = label(id = 1L)
        whenever(labelRepo.findById(1L)).thenReturn(l)
        whenever(labelRepo.isAttached(10L, 1L)).thenReturn(true)

        service.detachLabel(10L, 1L, "user1")

        verify(labelRepo).detachFromTicket(10L, 1L)
    }

    @Test
    fun `detachLabel - 부착 안 되어 있으면 LabelException NotAttached`() {
        val l = label(id = 1L)
        whenever(labelRepo.findById(1L)).thenReturn(l)
        whenever(labelRepo.isAttached(10L, 1L)).thenReturn(false)

        assertThrows<LabelException.NotAttached> {
            service.detachLabel(10L, 1L, "user1")
        }
    }
}
