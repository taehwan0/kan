package org.buddy.kan.infrastructure.exception

import org.buddy.kan.domain.board.BoardException
import org.buddy.kan.domain.column.ColumnException
import org.buddy.kan.domain.ticket.TicketException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus

class GlobalExceptionHandlerTest {

    private val handler = GlobalExceptionHandler()

    @Test
    fun `BoardException_NotFound는 404를 반환한다`() {
        val response = handler.handleNotFound(BoardException.NotFound(42))
        assertEquals(HttpStatus.NOT_FOUND, response.statusCode)
        assertEquals("NOT_FOUND", response.body?.error?.code)
    }

    @Test
    fun `BoardException_DuplicateName은 409를 반환한다`() {
        val response = handler.handleConflict(BoardException.DuplicateName("test"))
        assertEquals(HttpStatus.CONFLICT, response.statusCode)
        assertEquals("CONFLICT", response.body?.error?.code)
    }

    @Test
    fun `BoardException_ForceDeleteRequired는 400을 반환한다`() {
        val response = handler.handleValidationError(BoardException.ForceDeleteRequired())
        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        assertEquals("VALIDATION_ERROR", response.body?.error?.code)
    }

    @Test
    fun `ColumnException_SystemColumnImmutable은 422를 반환한다`() {
        val response = handler.handleConstraintError(ColumnException.SystemColumnImmutable("TODO"))
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.statusCode)
        assertEquals("CONSTRAINT_ERROR", response.body?.error?.code)
    }

    @Test
    fun `TicketException_ParentDepthExceeded는 422를 반환한다`() {
        val response = handler.handleConstraintError(TicketException.ParentDepthExceeded())
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.statusCode)
        assertEquals("CONSTRAINT_ERROR", response.body?.error?.code)
    }

    @Test
    fun `예상치 못한 예외는 500을 반환한다`() {
        val response = handler.handleUnexpected(RuntimeException("unexpected"))
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.statusCode)
        assertEquals("DB_ERROR", response.body?.error?.code)
    }
}
