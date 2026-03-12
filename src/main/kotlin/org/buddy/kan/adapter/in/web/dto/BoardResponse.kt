package org.buddy.kan.adapter.`in`.web.dto

import org.buddy.kan.domain.board.Board
import java.time.LocalDateTime

data class BoardResponse(
    val id: Long,
    val name: String,
    val description: String,
    val autoArchiveDays: Int,
    val createdBy: String,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
) {
    companion object {
        fun from(board: Board) =
            BoardResponse(
                id = board.id,
                name = board.name,
                description = board.description,
                autoArchiveDays = board.autoArchiveDays,
                createdBy = board.createdBy,
                createdAt = board.createdAt,
                updatedAt = board.updatedAt,
            )
    }
}
