package org.buddy.kan.adapter.`in`.web

import org.buddy.kan.adapter.`in`.web.dto.ColumnResponse
import org.buddy.kan.adapter.`in`.web.dto.CreateColumnRequest
import org.buddy.kan.application.port.`in`.column.CreateColumnUseCase
import org.buddy.kan.application.port.`in`.column.DeleteColumnUseCase
import org.buddy.kan.application.port.`in`.column.GetColumnUseCase
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
class ColumnController(
    private val createColumnUseCase: CreateColumnUseCase,
    private val getColumnUseCase: GetColumnUseCase,
    private val deleteColumnUseCase: DeleteColumnUseCase,
) {
    @GetMapping("/api/boards/{boardId}/columns")
    fun listColumns(
        @PathVariable boardId: Long,
    ): List<ColumnResponse> = getColumnUseCase.listColumns(boardId).map { ColumnResponse.from(it) }

    @PostMapping("/api/boards/{boardId}/columns")
    @ResponseStatus(HttpStatus.CREATED)
    fun createColumn(
        @PathVariable boardId: Long,
        @Valid @RequestBody request: CreateColumnRequest,
    ): ColumnResponse {
        val column = createColumnUseCase.createColumn(boardId, request.name, request.position)
        return ColumnResponse.from(column)
    }

    @GetMapping("/api/columns/{columnId}")
    fun getColumn(
        @PathVariable columnId: Long,
    ): ColumnResponse = ColumnResponse.from(getColumnUseCase.getColumn(columnId))

    @DeleteMapping("/api/columns/{columnId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteColumn(
        @PathVariable columnId: Long,
    ) {
        deleteColumnUseCase.deleteColumn(columnId)
    }
}
