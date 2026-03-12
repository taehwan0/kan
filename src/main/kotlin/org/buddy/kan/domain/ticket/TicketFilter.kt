package org.buddy.kan.domain.ticket

import java.time.LocalDate

data class TicketFilter(
    val boardId: Long? = null,
    val columnId: Long? = null,
    val columnName: String? = null,
    val milestoneId: Long? = null,
    val milestoneName: String? = null,
    val priority: Priority? = null,
    val labels: List<String> = emptyList(),
    val parentId: Long? = null,
    val author: String? = null,
    val dueDateBefore: LocalDate? = null,
    val dueDateAfter: LocalDate? = null,
    val includeDeleted: Boolean = false,
    val limit: Int = 50,
    val offset: Int = 0,
)
