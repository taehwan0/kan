package org.buddy.kan.application.port.`in`.board

interface DeleteBoardUseCase {
    fun deleteBoard(
        id: Long,
        force: Boolean,
    )
}
