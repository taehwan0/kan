package org.buddy.kan.adapter.out.persistence

import org.buddy.kan.adapter.`out`.persistence.jooq.tables.references.BOARDS
import org.buddy.kan.application.port.out.BoardRepository
import org.buddy.kan.domain.board.Board
import org.buddy.kan.domain.common.Page
import org.jooq.DSLContext
import org.springframework.stereotype.Repository

@Repository
class BoardPersistenceAdapter(
    private val dsl: DSLContext,
) : BoardRepository {
    override fun save(board: Board): Board {
        val record =
            dsl
                .insertInto(BOARDS)
                .set(BOARDS.NAME, board.name)
                .set(BOARDS.DESCRIPTION, board.description)
                .set(BOARDS.AUTO_ARCHIVE_DAYS, board.autoArchiveDays)
                .set(BOARDS.CREATED_BY, board.createdBy)
                .returning()
                .fetchOne()!!
        return record.toBoard()
    }

    override fun findById(id: Long): Board? =
        dsl
            .selectFrom(BOARDS)
            .where(BOARDS.ID.eq(id))
            .fetchOne()
            ?.toBoard()

    override fun findByName(name: String): Board? =
        dsl
            .selectFrom(BOARDS)
            .where(BOARDS.NAME.eq(name))
            .fetchOne()
            ?.toBoard()

    override fun findAll(
        limit: Int,
        offset: Int,
    ): Page<Board> {
        val total = dsl.fetchCount(BOARDS).toLong()
        val items =
            dsl
                .selectFrom(BOARDS)
                .orderBy(BOARDS.CREATED_AT.desc())
                .limit(limit)
                .offset(offset)
                .fetch()
                .map { it.toBoard() }
        return Page(items = items, total = total, limit = limit, offset = offset)
    }

    override fun update(board: Board): Board {
        dsl
            .update(BOARDS)
            .set(BOARDS.NAME, board.name)
            .set(BOARDS.DESCRIPTION, board.description)
            .set(BOARDS.AUTO_ARCHIVE_DAYS, board.autoArchiveDays)
            .where(BOARDS.ID.eq(board.id))
            .execute()
        return findById(board.id)!!
    }

    override fun delete(id: Long) {
        dsl
            .deleteFrom(BOARDS)
            .where(BOARDS.ID.eq(id))
            .execute()
    }

    private fun org.buddy.kan.adapter.`out`.persistence.jooq.tables.records.BoardsRecord.toBoard() =
        Board(
            id = id!!,
            name = name!!,
            description = description ?: "",
            autoArchiveDays = autoArchiveDays ?: 7,
            createdBy = createdBy!!,
            createdAt = createdAt!!,
            updatedAt = updatedAt!!,
        )
}
