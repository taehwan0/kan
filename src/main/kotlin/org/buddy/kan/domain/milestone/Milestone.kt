package org.buddy.kan.domain.milestone

import java.time.LocalDate
import java.time.LocalDateTime

data class Milestone(
    val id: Long = 0,
    val boardId: Long,
    val title: String,
    val description: String = "",
    val dueDate: LocalDate? = null,
    val createdBy: String,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now(),
)
