package org.buddy.kan.adapter.`in`.web.dto

import java.time.LocalDate

data class CreateMilestoneRequest(
    val title: String,
    val description: String = "",
    val dueDate: LocalDate? = null,
)

data class UpdateMilestoneRequest(
    val title: String? = null,
    val description: String? = null,
    val dueDate: LocalDate? = null,
)
