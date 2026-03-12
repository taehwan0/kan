package org.buddy.kan.application.port.`in`.column

import org.buddy.kan.domain.column.Column

interface CreateColumnUseCase {
    fun createColumn(
        boardId: Long,
        name: String,
        position: Int,
    ): Column
}
