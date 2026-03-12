package org.buddy.kan.adapter.`in`.web

import org.buddy.kan.adapter.`in`.web.dto.CreateMilestoneRequest
import org.buddy.kan.adapter.`in`.web.dto.MilestoneResponse
import org.buddy.kan.adapter.`in`.web.dto.UpdateMilestoneRequest
import org.buddy.kan.application.port.`in`.milestone.CreateMilestoneUseCase
import org.buddy.kan.application.port.`in`.milestone.DeleteMilestoneUseCase
import org.buddy.kan.application.port.`in`.milestone.GetMilestoneUseCase
import org.buddy.kan.application.port.`in`.milestone.UpdateMilestoneUseCase
import org.buddy.kan.domain.common.Page
import org.buddy.kan.infrastructure.web.UserContext
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
class MilestoneController(
    private val createMilestoneUseCase: CreateMilestoneUseCase,
    private val getMilestoneUseCase: GetMilestoneUseCase,
    private val updateMilestoneUseCase: UpdateMilestoneUseCase,
    private val deleteMilestoneUseCase: DeleteMilestoneUseCase,
) {
    @PostMapping("/api/boards/{boardId}/milestones")
    @ResponseStatus(HttpStatus.CREATED)
    fun createMilestone(
        @PathVariable boardId: Long,
        @Valid @RequestBody request: CreateMilestoneRequest,
    ): MilestoneResponse {
        val milestone =
            createMilestoneUseCase.createMilestone(
                CreateMilestoneUseCase.CreateMilestoneCommand(
                    boardId = boardId,
                    title = request.title,
                    description = request.description,
                    dueDate = request.dueDate,
                    createdBy = UserContext.get(),
                ),
            )
        return MilestoneResponse.from(milestone)
    }

    @GetMapping("/api/boards/{boardId}/milestones")
    fun listMilestones(
        @PathVariable boardId: Long,
        @RequestParam(defaultValue = "50") limit: Int,
        @RequestParam(defaultValue = "0") offset: Int,
    ): Page<MilestoneResponse> {
        val page = getMilestoneUseCase.listMilestones(boardId, limit, offset)
        return Page(
            items = page.items.map { MilestoneResponse.from(it) },
            total = page.total,
            limit = page.limit,
            offset = page.offset,
        )
    }

    @GetMapping("/api/milestones/{milestoneId}")
    fun getMilestone(
        @PathVariable milestoneId: Long,
    ): MilestoneResponse = MilestoneResponse.from(getMilestoneUseCase.getMilestone(milestoneId))

    @PutMapping("/api/milestones/{milestoneId}")
    fun updateMilestone(
        @PathVariable milestoneId: Long,
        @Valid @RequestBody request: UpdateMilestoneRequest,
    ): MilestoneResponse {
        val milestone =
            updateMilestoneUseCase.updateMilestone(
                milestoneId,
                UpdateMilestoneUseCase.UpdateMilestoneCommand(
                    title = request.title,
                    description = request.description,
                    dueDate = request.dueDate,
                ),
            )
        return MilestoneResponse.from(milestone)
    }

    @DeleteMapping("/api/milestones/{milestoneId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteMilestone(
        @PathVariable milestoneId: Long,
    ) {
        deleteMilestoneUseCase.deleteMilestone(milestoneId)
    }
}
