package org.buddy.kan.adapter.`in`.web.dto

import org.buddy.kan.domain.label.Label
import java.time.LocalDateTime

data class LabelResponse(
    val id: Long,
    val boardId: Long,
    val name: String,
    val color: String,
    val createdBy: String,
    val createdAt: LocalDateTime,
) {
    companion object {
        fun from(label: Label) =
            LabelResponse(
                id = label.id,
                boardId = label.boardId,
                name = label.name,
                color = label.color,
                createdBy = label.createdBy,
                createdAt = label.createdAt,
            )
    }
}
