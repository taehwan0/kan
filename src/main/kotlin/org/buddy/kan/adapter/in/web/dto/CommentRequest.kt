package org.buddy.kan.adapter.`in`.web.dto

import jakarta.validation.constraints.NotBlank

data class CreateCommentRequest(
    @field:NotBlank(message = "body는 필수입니다")
    val body: String,
)

data class UpdateCommentRequest(
    @field:NotBlank(message = "body는 필수입니다")
    val body: String,
)
