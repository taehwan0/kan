package org.buddy.kan.adapter.`in`.web

import org.buddy.kan.adapter.`in`.web.dto.CreateLabelRequest
import org.buddy.kan.adapter.`in`.web.dto.LabelResponse
import org.buddy.kan.adapter.`in`.web.dto.UpdateLabelRequest
import org.buddy.kan.application.port.`in`.label.AttachLabelUseCase
import org.buddy.kan.application.port.`in`.label.CreateLabelUseCase
import org.buddy.kan.application.port.`in`.label.DeleteLabelUseCase
import org.buddy.kan.application.port.`in`.label.GetLabelUseCase
import org.buddy.kan.application.port.`in`.label.UpdateLabelUseCase
import org.buddy.kan.domain.common.Page
import org.buddy.kan.infrastructure.web.UserContext
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
class LabelController(
    private val createLabelUseCase: CreateLabelUseCase,
    private val getLabelUseCase: GetLabelUseCase,
    private val updateLabelUseCase: UpdateLabelUseCase,
    private val deleteLabelUseCase: DeleteLabelUseCase,
    private val attachLabelUseCase: AttachLabelUseCase,
) {
    @PostMapping("/api/boards/{boardId}/labels")
    @ResponseStatus(HttpStatus.CREATED)
    fun createLabel(
        @PathVariable boardId: Long,
        @Valid @RequestBody request: CreateLabelRequest,
    ): LabelResponse {
        val label =
            createLabelUseCase.createLabel(
                CreateLabelUseCase.CreateLabelCommand(
                    boardId = boardId,
                    name = request.name,
                    color = request.color,
                    createdBy = UserContext.get(),
                ),
            )
        return LabelResponse.from(label)
    }

    @GetMapping("/api/boards/{boardId}/labels")
    fun listLabels(
        @PathVariable boardId: Long,
        @RequestParam(defaultValue = "50") limit: Int,
        @RequestParam(defaultValue = "0") offset: Int,
    ): Page<LabelResponse> {
        val page = getLabelUseCase.listLabels(boardId, limit, offset)
        return Page(
            items = page.items.map { LabelResponse.from(it) },
            total = page.total,
            limit = page.limit,
            offset = page.offset,
        )
    }

    @GetMapping("/api/labels/{labelId}")
    fun getLabel(
        @PathVariable labelId: Long,
    ): LabelResponse = LabelResponse.from(getLabelUseCase.getLabel(labelId))

    @PutMapping("/api/labels/{labelId}")
    fun updateLabel(
        @PathVariable labelId: Long,
        @Valid @RequestBody request: UpdateLabelRequest,
    ): LabelResponse {
        val label =
            updateLabelUseCase.updateLabel(
                labelId,
                UpdateLabelUseCase.UpdateLabelCommand(
                    name = request.name,
                    color = request.color,
                ),
            )
        return LabelResponse.from(label)
    }

    @DeleteMapping("/api/labels/{labelId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteLabel(
        @PathVariable labelId: Long,
    ) {
        deleteLabelUseCase.deleteLabel(labelId)
    }

    @PostMapping("/api/tickets/{ticketId}/labels/{labelId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun attachLabel(
        @PathVariable ticketId: Long,
        @PathVariable labelId: Long,
    ) {
        attachLabelUseCase.attachLabel(ticketId, labelId, UserContext.get())
    }

    @DeleteMapping("/api/tickets/{ticketId}/labels/{labelId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun detachLabel(
        @PathVariable ticketId: Long,
        @PathVariable labelId: Long,
    ) {
        attachLabelUseCase.detachLabel(ticketId, labelId, UserContext.get())
    }
}
