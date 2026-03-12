package org.buddy.kan.application.service

import org.buddy.kan.application.port.`in`.label.AttachLabelUseCase
import org.buddy.kan.application.port.`in`.label.CreateLabelUseCase
import org.buddy.kan.application.port.`in`.label.DeleteLabelUseCase
import org.buddy.kan.application.port.`in`.label.GetLabelUseCase
import org.buddy.kan.application.port.`in`.label.UpdateLabelUseCase
import org.buddy.kan.application.port.out.BoardRepository
import org.buddy.kan.application.port.out.LabelRepository
import org.buddy.kan.domain.board.BoardException
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.label.Label
import org.buddy.kan.domain.label.LabelException
import org.springframework.stereotype.Service

@Service
class LabelService(
    private val boardRepo: BoardRepository,
    private val labelRepo: LabelRepository,
) : CreateLabelUseCase,
    GetLabelUseCase,
    UpdateLabelUseCase,
    DeleteLabelUseCase,
    AttachLabelUseCase {
    override fun createLabel(command: CreateLabelUseCase.CreateLabelCommand): Label {
        boardRepo.findById(command.boardId) ?: throw BoardException.NotFound(command.boardId)
        if (labelRepo.findByBoardIdAndName(command.boardId, command.name) != null) {
            throw LabelException.DuplicateName(command.boardId, command.name)
        }
        return labelRepo.save(
            Label(
                boardId = command.boardId,
                name = command.name,
                color = command.color,
                createdBy = command.createdBy,
            ),
        )
    }

    override fun getLabel(id: Long): Label = labelRepo.findById(id) ?: throw LabelException.NotFound(id)

    override fun listLabels(
        boardId: Long,
        limit: Int,
        offset: Int,
    ): Page<Label> = labelRepo.findByBoardId(boardId, limit, offset)

    override fun updateLabel(
        id: Long,
        command: UpdateLabelUseCase.UpdateLabelCommand,
    ): Label {
        val existing = labelRepo.findById(id) ?: throw LabelException.NotFound(id)
        if (command.name != null && command.name != existing.name) {
            if (labelRepo.findByBoardIdAndName(existing.boardId, command.name) != null) {
                throw LabelException.DuplicateName(existing.boardId, command.name)
            }
        }
        val updated =
            existing.copy(
                name = command.name ?: existing.name,
                color = command.color ?: existing.color,
            )
        return labelRepo.update(updated)
    }

    override fun deleteLabel(id: Long) {
        labelRepo.findById(id) ?: throw LabelException.NotFound(id)
        labelRepo.delete(id)
    }

    override fun attachLabel(
        ticketId: Long,
        labelId: Long,
        attachedBy: String,
    ) {
        labelRepo.findById(labelId) ?: throw LabelException.NotFound(labelId)
        if (labelRepo.isAttached(ticketId, labelId)) {
            throw LabelException.AlreadyAttached(ticketId, labelId)
        }
        labelRepo.attachToTicket(ticketId, labelId)
    }

    override fun detachLabel(
        ticketId: Long,
        labelId: Long,
        detachedBy: String,
    ) {
        labelRepo.findById(labelId) ?: throw LabelException.NotFound(labelId)
        if (!labelRepo.isAttached(ticketId, labelId)) {
            throw LabelException.NotAttached(ticketId, labelId)
        }
        labelRepo.detachFromTicket(ticketId, labelId)
    }
}
