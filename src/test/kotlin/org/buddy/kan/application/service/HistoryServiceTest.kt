package org.buddy.kan.application.service

import org.buddy.kan.application.port.out.HistoryRepository
import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.history.ActionType
import org.buddy.kan.domain.history.HistoryEntry
import org.buddy.kan.domain.history.HistoryException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDateTime

class HistoryServiceTest {
    private val historyRepo: HistoryRepository = mock()
    private val service = HistoryService(historyRepo)

    private fun entry(
        id: Long = 1L,
        ticketId: Long = 100L,
    ): HistoryEntry =
        HistoryEntry(
            id = id,
            ticketId = ticketId,
            action = ActionType.CREATED,
            snapshot = mapOf("title" to "Ticket $ticketId"),
            triggeredBy = "user1",
            createdAt = LocalDateTime.now(),
        )

    @Test
    fun `getHistory - 정상`() {
        whenever(historyRepo.findById(1L)).thenReturn(entry(1L))

        val result = service.getHistory(1L)

        assert(result.id == 1L)
    }

    @Test
    fun `getHistory - 없으면 HistoryException NotFound`() {
        whenever(historyRepo.findById(999L)).thenReturn(null)

        assertThrows<HistoryException.NotFound> { service.getHistory(999L) }
    }

    @Test
    fun `listHistory - 정상`() {
        val page = Page(items = listOf(entry(1L), entry(2L)), total = 2L, limit = 50, offset = 0)
        whenever(historyRepo.findByTicketId(100L, null, 50, 0)).thenReturn(page)

        val result = service.listHistory(ticketId = 100L)

        assert(result.total == 2L)
        assert(result.items.size == 2)
    }

    @Test
    fun `listHistory - action 필터`() {
        val page = Page(items = listOf(entry(1L)), total = 1L, limit = 50, offset = 0)
        whenever(historyRepo.findByTicketId(100L, "created", 50, 0)).thenReturn(page)

        val result = service.listHistory(ticketId = 100L, action = "created")

        assert(result.total == 1L)
        verify(historyRepo).findByTicketId(100L, "created", 50, 0)
    }
}
