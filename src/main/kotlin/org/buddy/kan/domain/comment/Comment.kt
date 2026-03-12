package org.buddy.kan.domain.comment

import java.time.LocalDateTime

data class Comment(
    val id: Long = 0,
    val ticketId: Long,
    val body: String,
    val createdBy: String,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now(),
)
