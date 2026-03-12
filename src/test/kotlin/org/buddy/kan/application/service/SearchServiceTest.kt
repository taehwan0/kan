package org.buddy.kan.application.service

import org.buddy.kan.application.port.out.SearchRepository
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.ticket.Priority
import org.buddy.kan.domain.ticket.Ticket
import org.buddy.kan.domain.ticket.TicketFilter
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDateTime

class SearchServiceTest {
    private val searchRepo: SearchRepository = mock()
    private val service = SearchService(searchRepo)

    private fun ticket(id: Long = 1L) =
        Ticket(
            id = id,
            boardId = 1L,
            columnId = 10L,
            title = "Ticket $id",
            body = "body $id",
            priority = Priority.MEDIUM,
            createdBy = "user1",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
        )

    @Test
    fun `search - query 없이 필터만`() {
        val filter = TicketFilter(boardId = 1L)
        val page = Page(items = listOf(ticket(1L), ticket(2L)), total = 2L, limit = 50, offset = 0)
        whenever(searchRepo.search(null, filter)).thenReturn(page)

        val result = service.search(null, filter)

        assert(result.total == 2L)
        verify(searchRepo).search(null, filter)
    }

    @Test
    fun `search - query와 필터`() {
        val filter = TicketFilter(boardId = 1L)
        val page = Page(items = listOf(ticket(1L)), total = 1L, limit = 50, offset = 0)
        whenever(searchRepo.search("버그", filter)).thenReturn(page)

        val result = service.search("버그", filter)

        assert(result.total == 1L)
        verify(searchRepo).search("버그", filter)
    }

    @Test
    fun `search - 결과 없음`() {
        val filter = TicketFilter(boardId = 1L)
        val page = Page(items = emptyList<Ticket>(), total = 0L, limit = 50, offset = 0)
        whenever(searchRepo.search("존재하지않는쿼리", filter)).thenReturn(page)

        val result = service.search("존재하지않는쿼리", filter)

        assert(result.total == 0L)
        assert(result.items.isEmpty())
    }
}
