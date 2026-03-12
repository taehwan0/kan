package org.buddy.kan.application.port.out

import org.buddy.kan.domain.column.Column

interface ColumnRepository {
    fun save(column: Column): Column

    fun findById(id: Long): Column?

    fun findByBoardId(boardId: Long): List<Column>

    fun findByBoardIdAndName(
        boardId: Long,
        name: String,
    ): Column?

    fun findSystemColumnByBoardIdAndName(
        boardId: Long,
        name: String,
    ): Column?

    fun delete(id: Long)

    fun shiftPositionsUp(
        boardId: Long,
        fromPosition: Int,
    )

    fun shiftPositionsDown(
        boardId: Long,
        fromPosition: Int,
    )

    fun initializeSystemColumns(boardId: Long): List<Column>
}
