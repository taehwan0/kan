package org.buddy.kan.adapter.`in`.web.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class CreateColumnRequest(
    @field:NotBlank(message = "name은 필수입니다")
    @field:Size(max = 255)
    val name: String,
    val position: Int,
)
