package org.buddy.kan.domain.label

import java.time.LocalDateTime

data class Label(
    val id: Long = 0,
    val boardId: Long,
    val name: String,
    val color: String = "#808080",
    val createdBy: String,
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
