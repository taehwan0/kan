package org.buddy.kan.adapter.`in`.web.dto

import jakarta.validation.constraints.NotBlank

data class CreateLabelRequest(
    @field:NotBlank(message = "name은 필수입니다")
    val name: String,
    val color: String = "#808080",
)

data class UpdateLabelRequest(
    val name: String? = null,
    val color: String? = null,
)
