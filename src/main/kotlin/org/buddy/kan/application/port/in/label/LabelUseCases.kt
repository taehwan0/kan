package org.buddy.kan.application.port.`in`.label

import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.label.Label

interface CreateLabelUseCase {
    fun createLabel(command: CreateLabelCommand): Label

    data class CreateLabelCommand(
        val boardId: Long,
        val name: String,
        val color: String = "#808080",
        val createdBy: String,
    )
}

interface GetLabelUseCase {
    fun getLabel(id: Long): Label

    fun listLabels(
        boardId: Long,
        limit: Int,
        offset: Int,
    ): Page<Label>
}

interface UpdateLabelUseCase {
    fun updateLabel(
        id: Long,
        command: UpdateLabelCommand,
    ): Label

    data class UpdateLabelCommand(
        val name: String? = null,
        val color: String? = null,
    )
}

interface DeleteLabelUseCase {
    fun deleteLabel(id: Long)
}

interface AttachLabelUseCase {
    fun attachLabel(
        ticketId: Long,
        labelId: Long,
        attachedBy: String,
    )

    fun detachLabel(
        ticketId: Long,
        labelId: Long,
        detachedBy: String,
    )
}
