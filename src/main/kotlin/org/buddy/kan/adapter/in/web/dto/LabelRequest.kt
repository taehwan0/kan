package org.buddy.kan.adapter.`in`.web.dto

data class CreateLabelRequest(
    val name: String,
    val color: String = "#808080",
)

data class UpdateLabelRequest(
    val name: String? = null,
    val color: String? = null,
)
