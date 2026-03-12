package org.buddy.kan.application.port.`in`.column

interface DeleteColumnUseCase {
    fun deleteColumn(
        id: Long,
        moveToColumnId: Long? = null,
    )
}
