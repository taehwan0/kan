package org.buddy.kan.adapter.out.persistence

import org.buddy.kan.adapter.`out`.persistence.jooq.tables.references.MILESTONES
import org.buddy.kan.application.port.out.MilestoneRepository
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.milestone.Milestone
import org.jooq.DSLContext
import org.springframework.stereotype.Repository

@Repository
class MilestonePersistenceAdapter(
    private val dsl: DSLContext,
) : MilestoneRepository {
    override fun save(milestone: Milestone): Milestone {
        val record =
            dsl
                .insertInto(MILESTONES)
                .set(MILESTONES.BOARD_ID, milestone.boardId)
                .set(MILESTONES.TITLE, milestone.title)
                .set(MILESTONES.DESCRIPTION, milestone.description)
                .set(MILESTONES.DUE_DATE, milestone.dueDate)
                .set(MILESTONES.CREATED_BY, milestone.createdBy)
                .returning()
                .fetchOne()!!
        return record.toMilestone()
    }

    override fun findById(id: Long): Milestone? =
        dsl
            .selectFrom(MILESTONES)
            .where(MILESTONES.ID.eq(id))
            .fetchOne()
            ?.toMilestone()

    override fun findByBoardId(
        boardId: Long,
        limit: Int,
        offset: Int,
    ): Page<Milestone> {
        val total = dsl.fetchCount(MILESTONES, MILESTONES.BOARD_ID.eq(boardId)).toLong()
        val items =
            dsl
                .selectFrom(MILESTONES)
                .where(MILESTONES.BOARD_ID.eq(boardId))
                .orderBy(MILESTONES.CREATED_AT.desc())
                .limit(limit)
                .offset(offset)
                .fetch()
                .map { it.toMilestone() }
        return Page(items = items, total = total, limit = limit, offset = offset)
    }

    override fun update(milestone: Milestone): Milestone {
        dsl
            .update(MILESTONES)
            .set(MILESTONES.TITLE, milestone.title)
            .set(MILESTONES.DESCRIPTION, milestone.description)
            .set(MILESTONES.DUE_DATE, milestone.dueDate)
            .where(MILESTONES.ID.eq(milestone.id))
            .execute()
        return findById(milestone.id)!!
    }

    override fun delete(id: Long) {
        dsl
            .deleteFrom(MILESTONES)
            .where(MILESTONES.ID.eq(id))
            .execute()
    }

    private fun org.buddy.kan.adapter.`out`.persistence.jooq.tables.records.MilestonesRecord.toMilestone() =
        Milestone(
            id = id!!,
            boardId = boardId!!,
            title = title!!,
            description = description ?: "",
            dueDate = dueDate,
            createdBy = createdBy!!,
            createdAt = createdAt!!,
            updatedAt = updatedAt!!,
        )
}
