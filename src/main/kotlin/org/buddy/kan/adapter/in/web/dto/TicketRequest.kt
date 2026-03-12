package org.buddy.kan.adapter.`in`.web.dto

import java.time.LocalDate

data class CreateTicketRequest(
    val title: String,
    val body: String = "",
    val priority: String = "MEDIUM",
    val milestoneId: Long? = null,
    val parentId: Long? = null,
    val dueDate: LocalDate? = null,
)

data class UpdateTicketRequest(
    val title: String? = null,
    val body: String? = null,
    val priority: String? = null,
    val milestoneId: Long? = null,
    val parentId: Long? = null,
    val dueDate: LocalDate? = null,
)

data class MoveTicketRequest(
    val columnId: Long,
)
