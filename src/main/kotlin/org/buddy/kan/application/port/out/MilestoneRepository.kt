package org.buddy.kan.application.port.out

import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.milestone.Milestone

interface MilestoneRepository {
    fun save(milestone: Milestone): Milestone

    fun findById(id: Long): Milestone?

    fun findByBoardId(
        boardId: Long,
        limit: Int,
        offset: Int,
    ): Page<Milestone>

    fun update(milestone: Milestone): Milestone

    fun delete(id: Long)
}
