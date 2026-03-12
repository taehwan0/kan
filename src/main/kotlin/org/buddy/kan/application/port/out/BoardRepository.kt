package org.buddy.kan.application.port.out

import org.buddy.kan.domain.board.Board
import org.buddy.kan.domain.common.Page

interface BoardRepository {
    fun save(board: Board): Board

    fun findById(id: Long): Board?

    fun findByName(name: String): Board?

    fun findAll(
        limit: Int,
        offset: Int,
    ): Page<Board>

    fun update(board: Board): Board

    fun delete(id: Long)
}
