package org.buddy.kan.application.port.`in`.board

import org.buddy.kan.domain.board.Board

interface UpdateBoardUseCase {
    fun updateBoard(
        id: Long,
        command: UpdateBoardCommand,
    ): Board

    data class UpdateBoardCommand(
        val name: String? = null,
        val description: String? = null,
        val autoArchiveDays: Int? = null,
    )
}
