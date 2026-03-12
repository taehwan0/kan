package org.buddy.kan.application.port.`in`.board

import org.buddy.kan.domain.board.Board
import org.buddy.kan.domain.common.Page

interface GetBoardUseCase {
    fun getBoard(id: Long): Board

    fun listBoards(
        limit: Int,
        offset: Int,
    ): Page<Board>
}
