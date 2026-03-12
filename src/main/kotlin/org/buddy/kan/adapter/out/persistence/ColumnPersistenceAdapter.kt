package org.buddy.kan.adapter.out.persistence

import org.buddy.kan.adapter.`out`.persistence.jooq.tables.references.COLUMNS
import org.buddy.kan.application.port.out.ColumnRepository
import org.buddy.kan.domain.column.Column
import org.jooq.DSLContext
import org.springframework.stereotype.Repository

@Repository
class ColumnPersistenceAdapter(
    private val dsl: DSLContext,
) : ColumnRepository {
    override fun save(column: Column): Column {
        val record =
            dsl
                .insertInto(COLUMNS)
                .set(COLUMNS.BOARD_ID, column.boardId)
                .set(COLUMNS.NAME, column.name)
                .set(COLUMNS.POSITION, column.position)
                .set(COLUMNS.IS_SYSTEM, if (column.isSystem) 1.toByte() else 0.toByte())
                .returning()
                .fetchOne()!!
        return record.toColumn()
    }

    override fun findById(id: Long): Column? =
        dsl
            .selectFrom(COLUMNS)
            .where(COLUMNS.ID.eq(id))
            .fetchOne()
            ?.toColumn()

    override fun findByBoardId(boardId: Long): List<Column> =
        dsl
            .selectFrom(COLUMNS)
            .where(COLUMNS.BOARD_ID.eq(boardId))
            .orderBy(COLUMNS.POSITION.asc())
            .fetch()
            .map { it.toColumn() }

    override fun findByBoardIdAndName(
        boardId: Long,
        name: String,
    ): Column? =
        dsl
            .selectFrom(COLUMNS)
            .where(COLUMNS.BOARD_ID.eq(boardId).and(COLUMNS.NAME.eq(name)))
            .fetchOne()
            ?.toColumn()

    override fun findSystemColumnByBoardIdAndName(
        boardId: Long,
        name: String,
    ): Column? =
        dsl
            .selectFrom(COLUMNS)
            .where(
                COLUMNS.BOARD_ID
                    .eq(boardId)
                    .and(COLUMNS.NAME.eq(name))
                    .and(COLUMNS.IS_SYSTEM.eq(1.toByte())),
            ).fetchOne()
            ?.toColumn()

    override fun delete(id: Long) {
        dsl
            .deleteFrom(COLUMNS)
            .where(COLUMNS.ID.eq(id))
            .execute()
    }

    override fun shiftPositionsUp(
        boardId: Long,
        fromPosition: Int,
    ) {
        dsl
            .update(COLUMNS)
            .set(COLUMNS.POSITION, COLUMNS.POSITION.minus(1))
            .where(COLUMNS.BOARD_ID.eq(boardId).and(COLUMNS.POSITION.gt(fromPosition)))
            .execute()
    }

    override fun shiftPositionsDown(
        boardId: Long,
        fromPosition: Int,
    ) {
        dsl
            .update(COLUMNS)
            .set(COLUMNS.POSITION, COLUMNS.POSITION.plus(1))
            .where(COLUMNS.BOARD_ID.eq(boardId).and(COLUMNS.POSITION.ge(fromPosition)))
            .execute()
    }

    override fun initializeSystemColumns(boardId: Long): List<Column> {
        val systemColumns =
            listOf(
                Column(boardId = boardId, name = "TODO", position = 0, isSystem = true),
                Column(boardId = boardId, name = "WIP", position = 1, isSystem = true),
                Column(boardId = boardId, name = "DONE", position = 2, isSystem = true),
                Column(boardId = boardId, name = "ARCHIVED", position = 3, isSystem = true),
            )
        return systemColumns.map { save(it) }
    }

    private fun org.buddy.kan.adapter.`out`.persistence.jooq.tables.records.ColumnsRecord.toColumn() =
        Column(
            id = id!!,
            boardId = boardId!!,
            name = name!!,
            position = position!!,
            isSystem = isSystem == 1.toByte(),
            createdAt = createdAt!!,
        )
}
