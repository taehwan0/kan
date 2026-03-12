package org.buddy.kan.adapter.out.persistence

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.buddy.kan.adapter.`out`.persistence.jooq.tables.references.HISTORY
import org.buddy.kan.application.port.out.HistoryRepository
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.history.ActionType
import org.buddy.kan.domain.history.HistoryEntry
import org.jooq.DSLContext
import org.jooq.JSON
import org.springframework.stereotype.Repository

@Repository
class HistoryPersistenceAdapter(
    private val dsl: DSLContext,
) : HistoryRepository {
    private val objectMapper = jacksonObjectMapper()

    override fun save(entry: HistoryEntry): HistoryEntry {
        val record =
            dsl
                .insertInto(HISTORY)
                .set(HISTORY.TICKET_ID, entry.ticketId)
                .set(HISTORY.ACTION, entry.action.value)
                .set(HISTORY.SNAPSHOT, JSON.valueOf(objectMapper.writeValueAsString(entry.snapshot)))
                .set(HISTORY.TRIGGERED_BY, entry.triggeredBy)
                .returning()
                .fetchOne()!!
        return record.toHistoryEntry()
    }

    override fun findById(id: Long): HistoryEntry? =
        dsl
            .selectFrom(HISTORY)
            .where(HISTORY.ID.eq(id))
            .fetchOne()
            ?.toHistoryEntry()

    override fun findByTicketId(
        ticketId: Long,
        action: String?,
        limit: Int,
        offset: Int,
    ): Page<HistoryEntry> {
        val conditions =
            mutableListOf(HISTORY.TICKET_ID.eq(ticketId)).also { list ->
                action?.let { list.add(HISTORY.ACTION.eq(it)) }
            }

        val total =
            dsl
                .fetchCount(
                    dsl.selectFrom(HISTORY).where(conditions),
                ).toLong()

        val items =
            dsl
                .selectFrom(HISTORY)
                .where(conditions)
                .orderBy(HISTORY.CREATED_AT.desc())
                .limit(limit)
                .offset(offset)
                .fetch()
                .map { it.toHistoryEntry() }

        return Page(items = items, total = total, limit = limit, offset = offset)
    }

    private fun org.buddy.kan.adapter.`out`.persistence.jooq.tables.records.HistoryRecord.toHistoryEntry() =
        HistoryEntry(
            id = id!!,
            ticketId = ticketId!!,
            action = ActionType.entries.first { it.value == action },
            snapshot = objectMapper.readValue<Map<String, Any?>>(snapshot!!.data()),
            triggeredBy = triggeredBy!!,
            createdAt = createdAt!!,
        )
}
