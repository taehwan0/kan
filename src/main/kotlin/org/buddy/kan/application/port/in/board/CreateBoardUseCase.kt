package org.buddy.kan.application.port.`in`.board

import org.buddy.kan.domain.board.Board

interface CreateBoardUseCase {
    fun createBoard(command: CreateBoardCommand): Board

    data class CreateBoardCommand(
        val name: String,
        val description: String = "",
        val autoArchiveDays: Int = 7,
        val createdBy: String,
    )
}
