package org.buddy.kan.adapter.`in`.web.dto

import jakarta.validation.constraints.NotBlank
import java.time.LocalDate

data class CreateMilestoneRequest(
    @field:NotBlank(message = "title은 필수입니다")
    val title: String,
    val description: String = "",
    val dueDate: LocalDate? = null,
)

data class UpdateMilestoneRequest(
    val title: String? = null,
    val description: String? = null,
    val dueDate: LocalDate? = null,
)
