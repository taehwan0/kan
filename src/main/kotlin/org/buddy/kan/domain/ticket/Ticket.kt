package org.buddy.kan.domain.ticket

import java.time.LocalDate
import java.time.LocalDateTime

data class Ticket(
    val id: Long = 0,
    val boardId: Long,
    val columnId: Long,
    val milestoneId: Long? = null,
    val parentId: Long? = null,
    val title: String,
    val body: String = "",
    val priority: Priority = Priority.MEDIUM,
    val dueDate: LocalDate? = null,
    val isDeleted: Boolean = false,
    val createdBy: String,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now(),
)
