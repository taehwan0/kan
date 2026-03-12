package org.buddy.kan.adapter.out.persistence

import org.buddy.kan.adapter.`out`.persistence.jooq.tables.references.COLUMNS
import org.buddy.kan.adapter.`out`.persistence.jooq.tables.references.TICKETS
import org.buddy.kan.application.port.out.TicketRepository
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.ticket.Priority
import org.buddy.kan.domain.ticket.Ticket
import org.buddy.kan.domain.ticket.TicketFilter
import org.jooq.Condition
import org.jooq.DSLContext
import org.jooq.impl.DSL
import org.springframework.stereotype.Repository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@Repository
class TicketPersistenceAdapter(
    private val dsl: DSLContext,
) : TicketRepository {
    override fun save(ticket: Ticket): Ticket {
        val record =
            dsl
                .insertInto(TICKETS)
                .set(TICKETS.BOARD_ID, ticket.boardId)
                .set(TICKETS.COLUMN_ID, ticket.columnId)
                .set(TICKETS.MILESTONE_ID, ticket.milestoneId)
                .set(TICKETS.PARENT_ID, ticket.parentId)
                .set(TICKETS.TITLE, ticket.title)
                .set(TICKETS.BODY, ticket.body)
                .set(TICKETS.PRIORITY, ticket.priority.name)
                .set(TICKETS.DUE_DATE, ticket.dueDate)
                .set(TICKETS.IS_DELETED, 0.toByte())
                .set(TICKETS.CREATED_BY, ticket.createdBy)
                .returning()
                .fetchOne()!!
        return record.toTicket()
    }

    override fun findById(id: Long): Ticket? =
        dsl
            .selectFrom(TICKETS)
            .where(TICKETS.ID.eq(id))
            .fetchOne()
            ?.toTicket()

    override fun findAll(filter: TicketFilter): Page<Ticket> {
        val conditions = buildConditions(filter)
        val total =
            dsl
                .fetchCount(
                    dsl
                        .selectFrom(TICKETS)
                        .where(conditions),
                ).toLong()

        val items =
            if (filter.columnName != null) {
                dsl
                    .select(TICKETS.asterisk())
                    .from(TICKETS)
                    .join(COLUMNS)
                    .on(TICKETS.COLUMN_ID.eq(COLUMNS.ID))
                    .where(conditions)
                    .orderBy(priorityOrder(), TICKETS.CREATED_AT.asc(), TICKETS.ID.asc())
                    .limit(filter.limit)
                    .offset(filter.offset)
                    .fetch { it.into(TICKETS).toTicket() }
            } else {
                dsl
                    .selectFrom(TICKETS)
                    .where(conditions)
                    .orderBy(priorityOrder(), TICKETS.CREATED_AT.asc(), TICKETS.ID.asc())
                    .limit(filter.limit)
                    .offset(filter.offset)
                    .fetch()
                    .map { it.toTicket() }
            }

        return Page(items = items, total = total, limit = filter.limit, offset = filter.offset)
    }

    override fun findByColumnId(columnId: Long): List<Ticket> =
        dsl
            .selectFrom(TICKETS)
            .where(TICKETS.COLUMN_ID.eq(columnId))
            .fetch()
            .map { it.toTicket() }

    override fun update(ticket: Ticket): Ticket {
        dsl
            .update(TICKETS)
            .set(TICKETS.TITLE, ticket.title)
            .set(TICKETS.BODY, ticket.body)
            .set(TICKETS.PRIORITY, ticket.priority.name)
            .set(TICKETS.MILESTONE_ID, ticket.milestoneId)
            .set(TICKETS.PARENT_ID, ticket.parentId)
            .set(TICKETS.DUE_DATE, ticket.dueDate)
            .where(TICKETS.ID.eq(ticket.id))
            .execute()
        return findById(ticket.id)!!
    }

    override fun move(
        id: Long,
        columnId: Long,
    ) {
        dsl
            .update(TICKETS)
            .set(TICKETS.COLUMN_ID, columnId)
            .where(TICKETS.ID.eq(id))
            .execute()
    }

    override fun softDelete(id: Long) {
        dsl
            .update(TICKETS)
            .set(TICKETS.IS_DELETED, 1.toByte())
            .where(TICKETS.ID.eq(id))
            .execute()
    }

    override fun restore(
        id: Long,
        todoColumnId: Long,
    ) {
        dsl
            .update(TICKETS)
            .set(TICKETS.IS_DELETED, 0.toByte())
            .set(TICKETS.COLUMN_ID, todoColumnId)
            .where(TICKETS.ID.eq(id))
            .execute()
    }

    override fun hardDelete(id: Long) {
        dsl
            .deleteFrom(TICKETS)
            .where(TICKETS.ID.eq(id))
            .execute()
    }

    override fun moveByColumnId(
        fromColumnId: Long,
        toColumnId: Long,
    ) {
        dsl
            .update(TICKETS)
            .set(TICKETS.COLUMN_ID, toColumnId)
            .where(TICKETS.COLUMN_ID.eq(fromColumnId))
            .execute()
    }

    override fun findForAutoArchive(
        boardId: Long,
        doneColumnId: Long,
        thresholdEpochMillis: Long,
    ): List<Ticket> {
        val threshold =
            LocalDateTime.ofInstant(
                Instant.ofEpochMilli(thresholdEpochMillis),
                ZoneId.systemDefault(),
            )
        return dsl
            .selectFrom(TICKETS)
            .where(
                TICKETS.BOARD_ID
                    .eq(boardId)
                    .and(TICKETS.COLUMN_ID.eq(doneColumnId))
                    .and(TICKETS.IS_DELETED.eq(0.toByte()))
                    .and(TICKETS.UPDATED_AT.lt(threshold)),
            ).fetch()
            .map { it.toTicket() }
    }

    private fun buildConditions(filter: TicketFilter): List<Condition> {
        val conditions = mutableListOf<Condition>()
        filter.boardId?.let { conditions.add(TICKETS.BOARD_ID.eq(it)) }
        filter.columnId?.let { conditions.add(TICKETS.COLUMN_ID.eq(it)) }
        filter.columnName?.let { conditions.add(COLUMNS.NAME.eq(it)) }
        filter.milestoneId?.let { conditions.add(TICKETS.MILESTONE_ID.eq(it)) }
        filter.priority?.let { conditions.add(TICKETS.PRIORITY.eq(it.name)) }
        filter.parentId?.let { conditions.add(TICKETS.PARENT_ID.eq(it)) }
        filter.author?.let { conditions.add(TICKETS.CREATED_BY.eq(it)) }
        filter.dueDateBefore?.let { conditions.add(TICKETS.DUE_DATE.le(it)) }
        filter.dueDateAfter?.let { conditions.add(TICKETS.DUE_DATE.ge(it)) }
        if (!filter.includeDeleted) {
            conditions.add(TICKETS.IS_DELETED.eq(0.toByte()))
        }
        return conditions
    }

    private fun priorityOrder() =
        DSL
            .case_()
            .`when`(TICKETS.PRIORITY.eq("HIGH"), 0)
            .`when`(TICKETS.PRIORITY.eq("MEDIUM"), 1)
            .otherwise(2)
            .asc()

    private fun org.buddy.kan.adapter.`out`.persistence.jooq.tables.records.TicketsRecord.toTicket() =
        Ticket(
            id = id!!,
            boardId = boardId,
            columnId = columnId,
            milestoneId = milestoneId,
            parentId = parentId,
            title = title,
            body = body,
            priority = Priority.valueOf(priority!!),
            dueDate = dueDate,
            isDeleted = isDeleted == 1.toByte(),
            createdBy = createdBy,
            createdAt = createdAt!!,
            updatedAt = updatedAt!!,
        )
}
