package org.buddy.kan.adapter.`in`.web.dto

data class CreateBoardRequest(
    val name: String,
    val description: String = "",
    val autoArchiveDays: Int = 7,
)

data class UpdateBoardRequest(
    val name: String? = null,
    val description: String? = null,
    val autoArchiveDays: Int? = null,
)
