package org.buddy.kan.domain.column

import java.time.LocalDateTime

data class Column(
    val id: Long = 0,
    val boardId: Long,
    val name: String,
    val position: Int,
    val isSystem: Boolean = false,
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
