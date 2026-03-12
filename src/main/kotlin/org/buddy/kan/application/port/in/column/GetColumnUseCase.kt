package org.buddy.kan.application.port.`in`.column

import org.buddy.kan.domain.column.Column

interface GetColumnUseCase {
    fun getColumn(id: Long): Column

    fun listColumns(boardId: Long): List<Column>
}
