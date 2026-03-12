package org.buddy.kan.domain.board

import java.time.LocalDateTime

data class Board(
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val autoArchiveDays: Int = 7,
    val createdBy: String,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now(),
)
