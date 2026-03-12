package org.buddy.kan.adapter.`in`.web.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.LocalDate

data class CreateTicketRequest(
    @field:NotBlank(message = "title은 필수입니다")
    @field:Size(max = 255)
    val title: String,
    val body: String = "",
    val priority: String = "MEDIUM",
    val milestoneId: Long? = null,
    val parentId: Long? = null,
    val dueDate: LocalDate? = null,
)

data class UpdateTicketRequest(
    @field:Size(max = 255)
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
