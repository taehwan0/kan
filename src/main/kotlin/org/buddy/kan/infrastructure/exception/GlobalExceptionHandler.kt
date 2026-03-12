package org.buddy.kan.infrastructure.exception

import org.buddy.kan.domain.board.BoardException
import org.buddy.kan.domain.column.ColumnException
import org.buddy.kan.domain.comment.CommentException
import org.buddy.kan.domain.history.HistoryException
import org.buddy.kan.domain.label.LabelException
import org.buddy.kan.domain.milestone.MilestoneException
import org.buddy.kan.domain.ticket.TicketException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GlobalExceptionHandler {
    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    @ExceptionHandler(
        BoardException.NotFound::class,
        ColumnException.NotFound::class,
        TicketException.NotFound::class,
        MilestoneException.NotFound::class,
        LabelException.NotFound::class,
        CommentException.NotFound::class,
        HistoryException.NotFound::class,
    )
    fun handleNotFound(ex: RuntimeException): ResponseEntity<ErrorResponse> =
        errorResponse(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.message ?: "not found")

    @ExceptionHandler(
        BoardException.DuplicateName::class,
        LabelException.DuplicateName::class,
        LabelException.AlreadyAttached::class,
        ColumnException.DuplicateName::class,
    )
    fun handleConflict(ex: RuntimeException): ResponseEntity<ErrorResponse> =
        errorResponse(HttpStatus.CONFLICT, "CONFLICT", ex.message ?: "conflict")

    @ExceptionHandler(
        BoardException.ForceDeleteRequired::class,
        TicketException.HardDeleteRequiresFlag::class,
        TicketException.InvalidPriority::class,
        TicketException.AlreadyDeleted::class,
        TicketException.NotDeleted::class,
    )
    fun handleValidationError(ex: RuntimeException): ResponseEntity<ErrorResponse> =
        errorResponse(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", ex.message ?: "validation error")

    @ExceptionHandler(
        ColumnException.SystemColumnImmutable::class,
        ColumnException.InvalidPosition::class,
        TicketException.ParentDepthExceeded::class,
        TicketException.SelfParentReference::class,
        TicketException.CrossBoardMove::class,
    )
    fun handleConstraintError(ex: RuntimeException): ResponseEntity<ErrorResponse> =
        errorResponse(HttpStatus.UNPROCESSABLE_ENTITY, "CONSTRAINT_ERROR", ex.message ?: "constraint error")

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val fieldErrors = ex.bindingResult.fieldErrors.map { "${it.field}: ${it.defaultMessage}" }
        val message = fieldErrors.joinToString(", ")
        return errorResponse(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message)
    }

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception): ResponseEntity<ErrorResponse> {
        log.error("Unexpected error", ex)
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "DB_ERROR", "internal server error")
    }

    private fun errorResponse(
        status: HttpStatus,
        code: String,
        message: String,
    ) = ResponseEntity.status(status).body(ErrorResponse(ErrorBody(code, message)))
}

data class ErrorResponse(
    val error: ErrorBody,
)

data class ErrorBody(
    val code: String,
    val message: String,
    val details: Map<String, Any?> = emptyMap(),
)
