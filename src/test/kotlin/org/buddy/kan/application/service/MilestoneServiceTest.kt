package org.buddy.kan.application.service

import org.buddy.kan.application.port.`in`.milestone.CreateMilestoneUseCase
import org.buddy.kan.application.port.`in`.milestone.UpdateMilestoneUseCase
import org.buddy.kan.application.port.out.BoardRepository
import org.buddy.kan.application.port.out.MilestoneRepository
import org.buddy.kan.domain.board.Board
import org.buddy.kan.domain.board.BoardException
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.milestone.Milestone
import org.buddy.kan.domain.milestone.MilestoneException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDate
import java.time.LocalDateTime

class MilestoneServiceTest {
    private val boardRepo: BoardRepository = mock()
    private val milestoneRepo: MilestoneRepository = mock()
    private val service = MilestoneService(boardRepo, milestoneRepo)

    private fun board(id: Long = 1L) =
        Board(
            id = id,
            name = "Board $id",
            createdBy = "user1",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
        )

    private fun milestone(
        id: Long = 1L,
        boardId: Long = 1L,
    ) = Milestone(
        id = id,
        boardId = boardId,
        title = "Milestone $id",
        description = "desc",
        dueDate = LocalDate.of(2026, 4, 1),
        createdBy = "user1",
        createdAt = LocalDateTime.now(),
        updatedAt = LocalDateTime.now(),
    )

    @Test
    fun `createMilestone - 정상`() {
        val boardId = 1L
        whenever(boardRepo.findById(boardId)).thenReturn(board(boardId))
        val saved = milestone(id = 1L, boardId = boardId)
        whenever(milestoneRepo.save(any())).thenReturn(saved)

        val command =
            CreateMilestoneUseCase.CreateMilestoneCommand(
                boardId = boardId,
                title = "Milestone 1",
                description = "desc",
                dueDate = LocalDate.of(2026, 4, 1),
                createdBy = "user1",
            )
        val result = service.createMilestone(command)

        verify(boardRepo).findById(boardId)
        verify(milestoneRepo).save(any())
        assert(result.id == 1L)
    }

    @Test
    fun `createMilestone - 보드 없으면 BoardException NotFound`() {
        whenever(boardRepo.findById(99L)).thenReturn(null)

        assertThrows<BoardException.NotFound> {
            service.createMilestone(
                CreateMilestoneUseCase.CreateMilestoneCommand(
                    boardId = 99L,
                    title = "X",
                    createdBy = "user1",
                ),
            )
        }
    }

    @Test
    fun `getMilestone - 정상`() {
        val m = milestone(id = 1L)
        whenever(milestoneRepo.findById(1L)).thenReturn(m)

        val result = service.getMilestone(1L)

        assert(result.id == 1L)
    }

    @Test
    fun `getMilestone - 없으면 MilestoneException NotFound`() {
        whenever(milestoneRepo.findById(99L)).thenReturn(null)

        assertThrows<MilestoneException.NotFound> {
            service.getMilestone(99L)
        }
    }

    @Test
    fun `listMilestones - 정상`() {
        val page =
            Page(
                items = listOf(milestone(1L), milestone(2L)),
                total = 2L,
                limit = 50,
                offset = 0,
            )
        whenever(milestoneRepo.findByBoardId(1L, 50, 0)).thenReturn(page)

        val result = service.listMilestones(1L, 50, 0)

        assert(result.items.size == 2)
        assert(result.total == 2L)
    }

    @Test
    fun `updateMilestone - 정상 (title 변경)`() {
        val existing = milestone(id = 1L)
        val updated = existing.copy(title = "New Title")
        whenever(milestoneRepo.findById(1L)).thenReturn(existing)
        whenever(milestoneRepo.update(any())).thenReturn(updated)

        val result =
            service.updateMilestone(
                1L,
                UpdateMilestoneUseCase.UpdateMilestoneCommand(title = "New Title"),
            )

        verify(milestoneRepo).update(any())
        assert(result.title == "New Title")
    }

    @Test
    fun `updateMilestone - 없으면 MilestoneException NotFound`() {
        whenever(milestoneRepo.findById(99L)).thenReturn(null)

        assertThrows<MilestoneException.NotFound> {
            service.updateMilestone(99L, UpdateMilestoneUseCase.UpdateMilestoneCommand(title = "X"))
        }
    }

    @Test
    fun `deleteMilestone - 정상`() {
        val m = milestone(id = 1L)
        whenever(milestoneRepo.findById(1L)).thenReturn(m)

        service.deleteMilestone(1L)

        verify(milestoneRepo).delete(1L)
    }

    @Test
    fun `deleteMilestone - 없으면 MilestoneException NotFound`() {
        whenever(milestoneRepo.findById(99L)).thenReturn(null)

        assertThrows<MilestoneException.NotFound> {
            service.deleteMilestone(99L)
        }
    }
}
