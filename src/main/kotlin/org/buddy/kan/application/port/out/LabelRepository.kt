package org.buddy.kan.application.port.out

import org.buddy.kan.domain.common.Page
import org.buddy.kan.domain.label.Label

interface LabelRepository {
    fun save(label: Label): Label

    fun findById(id: Long): Label?

    fun findByBoardId(
        boardId: Long,
        limit: Int,
        offset: Int,
    ): Page<Label>

    fun findByBoardIdAndName(
        boardId: Long,
        name: String,
    ): Label?

    fun findByTicketId(ticketId: Long): List<Label>

    fun update(label: Label): Label

    fun delete(id: Long)

    fun attachToTicket(
        ticketId: Long,
        labelId: Long,
    )

    fun detachFromTicket(
        ticketId: Long,
        labelId: Long,
    )

    fun isAttached(
        ticketId: Long,
        labelId: Long,
    ): Boolean
}
