package org.buddy.kan.adapter.out.persistence

import org.buddy.kan.adapter.`out`.persistence.jooq.tables.references.LABELS
import org.buddy.kan.adapter.`out`.persistence.jooq.tables.references.TICKET_LABELS
import org.buddy.kan.application.port.out.LabelRepository
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.label.Label
import org.jooq.DSLContext
import org.springframework.stereotype.Repository

@Repository
class LabelPersistenceAdapter(
    private val dsl: DSLContext,
) : LabelRepository {
    override fun save(label: Label): Label {
        val record =
            dsl
                .insertInto(LABELS)
                .set(LABELS.BOARD_ID, label.boardId)
                .set(LABELS.NAME, label.name)
                .set(LABELS.COLOR, label.color)
                .set(LABELS.CREATED_BY, label.createdBy)
                .returning()
                .fetchOne()!!
        return record.toLabel()
    }

    override fun findById(id: Long): Label? =
        dsl
            .selectFrom(LABELS)
            .where(LABELS.ID.eq(id))
            .fetchOne()
            ?.toLabel()

    override fun findByBoardId(
        boardId: Long,
        limit: Int,
        offset: Int,
    ): Page<Label> {
        val total = dsl.fetchCount(LABELS, LABELS.BOARD_ID.eq(boardId)).toLong()
        val items =
            dsl
                .selectFrom(LABELS)
                .where(LABELS.BOARD_ID.eq(boardId))
                .orderBy(LABELS.CREATED_AT.desc())
                .limit(limit)
                .offset(offset)
                .fetch()
                .map { it.toLabel() }
        return Page(items = items, total = total, limit = limit, offset = offset)
    }

    override fun findByBoardIdAndName(
        boardId: Long,
        name: String,
    ): Label? =
        dsl
            .selectFrom(LABELS)
            .where(LABELS.BOARD_ID.eq(boardId).and(LABELS.NAME.eq(name)))
            .fetchOne()
            ?.toLabel()

    override fun findByTicketId(ticketId: Long): List<Label> =
        dsl
            .select(LABELS.fields().toList())
            .from(LABELS)
            .join(TICKET_LABELS)
            .on(LABELS.ID.eq(TICKET_LABELS.LABEL_ID))
            .where(TICKET_LABELS.TICKET_ID.eq(ticketId))
            .fetch()
            .map { r ->
                Label(
                    id = r.get(LABELS.ID)!!,
                    boardId = r.get(LABELS.BOARD_ID)!!,
                    name = r.get(LABELS.NAME)!!,
                    color = r.get(LABELS.COLOR) ?: "#808080",
                    createdBy = r.get(LABELS.CREATED_BY)!!,
                    createdAt = r.get(LABELS.CREATED_AT)!!,
                )
            }

    override fun update(label: Label): Label {
        dsl
            .update(LABELS)
            .set(LABELS.NAME, label.name)
            .set(LABELS.COLOR, label.color)
            .where(LABELS.ID.eq(label.id))
            .execute()
        return findById(label.id)!!
    }

    override fun delete(id: Long) {
        dsl
            .deleteFrom(LABELS)
            .where(LABELS.ID.eq(id))
            .execute()
    }

    override fun attachToTicket(
        ticketId: Long,
        labelId: Long,
    ) {
        dsl
            .insertInto(TICKET_LABELS)
            .set(TICKET_LABELS.TICKET_ID, ticketId)
            .set(TICKET_LABELS.LABEL_ID, labelId)
            .execute()
    }

    override fun detachFromTicket(
        ticketId: Long,
        labelId: Long,
    ) {
        dsl
            .deleteFrom(TICKET_LABELS)
            .where(TICKET_LABELS.TICKET_ID.eq(ticketId).and(TICKET_LABELS.LABEL_ID.eq(labelId)))
            .execute()
    }

    override fun isAttached(
        ticketId: Long,
        labelId: Long,
    ): Boolean =
        dsl.fetchCount(
            TICKET_LABELS,
            TICKET_LABELS.TICKET_ID.eq(ticketId).and(TICKET_LABELS.LABEL_ID.eq(labelId)),
        ) > 0

    private fun org.buddy.kan.adapter.`out`.persistence.jooq.tables.records.LabelsRecord.toLabel() =
        Label(
            id = id!!,
            boardId = boardId,
            name = name,
            color = color ?: "#808080",
            createdBy = createdBy,
            createdAt = createdAt!!,
        )
}
