package org.buddy.kan.adapter.`in`.web.dto

import org.buddy.kan.domain.column.Column
import java.time.LocalDateTime

data class ColumnResponse(
    val id: Long,
    val boardId: Long,
    val name: String,
    val position: Int,
    val isSystem: Boolean,
    val createdAt: LocalDateTime,
) {
    companion object {
        fun from(column: Column) =
            ColumnResponse(
                id = column.id,
                boardId = column.boardId,
                name = column.name,
                position = column.position,
                isSystem = column.isSystem,
                createdAt = column.createdAt,
            )
    }
}
