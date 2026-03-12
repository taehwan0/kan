package org.buddy.kan.application.port.`in`.milestone

import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.milestone.Milestone
import java.time.LocalDate

interface CreateMilestoneUseCase {
    fun createMilestone(command: CreateMilestoneCommand): Milestone

    data class CreateMilestoneCommand(
        val boardId: Long,
        val title: String,
        val description: String = "",
        val dueDate: LocalDate? = null,
        val createdBy: String,
    )
}

interface GetMilestoneUseCase {
    fun getMilestone(id: Long): Milestone

    fun listMilestones(
        boardId: Long,
        limit: Int,
        offset: Int,
    ): Page<Milestone>
}

interface UpdateMilestoneUseCase {
    fun updateMilestone(
        id: Long,
        command: UpdateMilestoneCommand,
    ): Milestone

    data class UpdateMilestoneCommand(
        val title: String? = null,
        val description: String? = null,
        val dueDate: LocalDate? = null,
    )
}

interface DeleteMilestoneUseCase {
    fun deleteMilestone(id: Long)
}
