package org.buddy.kan.adapter.`in`.web

import org.buddy.kan.adapter.`in`.web.dto.HistoryResponse
import org.buddy.kan.application.port.`in`.history.GetHistoryUseCase
import org.buddy.kan.domain.common.Page
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
class HistoryController(
    private val getHistoryUseCase: GetHistoryUseCase,
) {
    @GetMapping("/api/tickets/{ticketId}/history")
    fun listHistory(
        @PathVariable ticketId: Long,
        @RequestParam(required = false) action: String?,
        @RequestParam(defaultValue = "50") limit: Int,
        @RequestParam(defaultValue = "0") offset: Int,
    ): Page<HistoryResponse> {
        val page = getHistoryUseCase.listHistory(ticketId, action, limit, offset)
        return Page(
            items = page.items.map { HistoryResponse.from(it) },
            total = page.total,
            limit = page.limit,
            offset = page.offset,
        )
    }

    @GetMapping("/api/history/{historyId}")
    fun getHistory(
        @PathVariable historyId: Long,
    ): HistoryResponse = HistoryResponse.from(getHistoryUseCase.getHistory(historyId))
}
