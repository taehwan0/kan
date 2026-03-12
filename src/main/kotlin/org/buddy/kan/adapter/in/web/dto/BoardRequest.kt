package org.buddy.kan.adapter.`in`.web.dto

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class CreateBoardRequest(
    @field:NotBlank(message = "name은 필수입니다")
    @field:Size(max = 255)
    val name: String,
    val description: String = "",
    @field:Min(0) @field:Max(365)
    val autoArchiveDays: Int = 7,
)

data class UpdateBoardRequest(
    @field:Size(max = 255)
    val name: String? = null,
    val description: String? = null,
    @field:Min(0) @field:Max(365)
    val autoArchiveDays: Int? = null,
)
