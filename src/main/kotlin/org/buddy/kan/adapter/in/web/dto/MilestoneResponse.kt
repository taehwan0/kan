package org.buddy.kan.adapter.`in`.web.dto

import org.buddy.kan.domain.milestone.Milestone
import java.time.LocalDate
import java.time.LocalDateTime

data class MilestoneResponse(
    val id: Long,
    val boardId: Long,
    val title: String,
    val description: String,
    val dueDate: LocalDate?,
    val createdBy: String,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
) {
    companion object {
        fun from(m: Milestone) =
            MilestoneResponse(
                id = m.id,
                boardId = m.boardId,
                title = m.title,
                description = m.description,
                dueDate = m.dueDate,
                createdBy = m.createdBy,
                createdAt = m.createdAt,
                updatedAt = m.updatedAt,
            )
    }
}
