package org.buddy.kan.application.service

import org.buddy.kan.application.port.`in`.milestone.CreateMilestoneUseCase
import org.buddy.kan.application.port.`in`.milestone.DeleteMilestoneUseCase
import org.buddy.kan.application.port.`in`.milestone.GetMilestoneUseCase
import org.buddy.kan.application.port.`in`.milestone.UpdateMilestoneUseCase
import org.buddy.kan.application.port.out.BoardRepository
import org.buddy.kan.application.port.out.MilestoneRepository
import org.buddy.kan.domain.board.BoardException
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.milestone.Milestone
import org.buddy.kan.domain.milestone.MilestoneException
import org.springframework.stereotype.Service

@Service
class MilestoneService(
    private val boardRepo: BoardRepository,
    private val milestoneRepo: MilestoneRepository,
) : CreateMilestoneUseCase,
    GetMilestoneUseCase,
    UpdateMilestoneUseCase,
    DeleteMilestoneUseCase {
    override fun createMilestone(command: CreateMilestoneUseCase.CreateMilestoneCommand): Milestone {
        boardRepo.findById(command.boardId) ?: throw BoardException.NotFound(command.boardId)
        return milestoneRepo.save(
            Milestone(
                boardId = command.boardId,
                title = command.title,
                description = command.description,
                dueDate = command.dueDate,
                createdBy = command.createdBy,
            ),
        )
    }

    override fun getMilestone(id: Long): Milestone = milestoneRepo.findById(id) ?: throw MilestoneException.NotFound(id)

    override fun listMilestones(
        boardId: Long,
        limit: Int,
        offset: Int,
    ): Page<Milestone> = milestoneRepo.findByBoardId(boardId, limit, offset)

    override fun updateMilestone(
        id: Long,
        command: UpdateMilestoneUseCase.UpdateMilestoneCommand,
    ): Milestone {
        val existing = milestoneRepo.findById(id) ?: throw MilestoneException.NotFound(id)
        val updated =
            existing.copy(
                title = command.title ?: existing.title,
                description = command.description ?: existing.description,
                dueDate = command.dueDate ?: existing.dueDate,
            )
        return milestoneRepo.update(updated)
    }

    override fun deleteMilestone(id: Long) {
        milestoneRepo.findById(id) ?: throw MilestoneException.NotFound(id)
        milestoneRepo.delete(id)
    }
}
