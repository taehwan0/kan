package org.buddy.kan.adapter.out.persistence

import org.buddy.kan.adapter.`out`.persistence.jooq.tables.references.COLUMNS
import org.buddy.kan.adapter.`out`.persistence.jooq.tables.references.TICKETS
import org.buddy.kan.application.port.out.SearchRepository
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.ticket.Priority
import org.buddy.kan.domain.ticket.Ticket
import org.buddy.kan.domain.ticket.TicketFilter
import org.jooq.Condition
import org.jooq.DSLContext
import org.jooq.impl.DSL
import org.springframework.stereotype.Repository

@Repository
class SearchPersistenceAdapter(
    private val dsl: DSLContext,
) : SearchRepository {
    override fun search(
        query: String?,
        filter: TicketFilter,
    ): Page<Ticket> {
        val conditions = buildConditions(filter, query)

        val total =
            dsl
                .fetchCount(
                    dsl
                        .select(TICKETS.asterisk())
                        .from(TICKETS)
                        .join(COLUMNS)
                        .on(TICKETS.COLUMN_ID.eq(COLUMNS.ID))
                        .where(conditions),
                ).toLong()

        val items =
            dsl
                .select(TICKETS.asterisk())
                .from(TICKETS)
                .join(COLUMNS)
                .on(TICKETS.COLUMN_ID.eq(COLUMNS.ID))
                .where(conditions)
                .orderBy(TICKETS.CREATED_AT.asc(), TICKETS.ID.asc())
                .limit(filter.limit)
                .offset(filter.offset)
                .fetch { it.into(TICKETS).toTicket() }

        return Page(items = items, total = total, limit = filter.limit, offset = filter.offset)
    }

    private fun buildConditions(
        filter: TicketFilter,
        query: String?,
    ): List<Condition> {
        val conditions = mutableListOf<Condition>()
        filter.boardId?.let { conditions.add(TICKETS.BOARD_ID.eq(it)) }
        filter.columnId?.let { conditions.add(TICKETS.COLUMN_ID.eq(it)) }
        filter.columnName?.let { conditions.add(COLUMNS.NAME.eq(it)) }
        filter.milestoneId?.let { conditions.add(TICKETS.MILESTONE_ID.eq(it)) }
        filter.priority?.let { conditions.add(TICKETS.PRIORITY.eq(it.name)) }
        filter.author?.let { conditions.add(TICKETS.CREATED_BY.eq(it)) }
        filter.dueDateBefore?.let { conditions.add(TICKETS.DUE_DATE.le(it)) }
        filter.dueDateAfter?.let { conditions.add(TICKETS.DUE_DATE.ge(it)) }
        if (!filter.includeDeleted) {
            conditions.add(TICKETS.IS_DELETED.eq(0.toByte()))
        }
        query?.let {
            conditions.add(
                DSL.condition(
                    "MATCH({0}, {1}) AGAINST ({2} IN BOOLEAN MODE)",
                    TICKETS.TITLE,
                    TICKETS.BODY,
                    it,
                ),
            )
        }
        return conditions
    }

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
