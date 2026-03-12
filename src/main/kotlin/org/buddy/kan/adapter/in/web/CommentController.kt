package org.buddy.kan.adapter.`in`.web

import org.buddy.kan.adapter.`in`.web.dto.CommentResponse
import org.buddy.kan.adapter.`in`.web.dto.CreateCommentRequest
import org.buddy.kan.adapter.`in`.web.dto.UpdateCommentRequest
import org.buddy.kan.application.port.`in`.comment.CreateCommentUseCase
import org.buddy.kan.application.port.`in`.comment.DeleteCommentUseCase
import org.buddy.kan.application.port.`in`.comment.GetCommentUseCase
import org.buddy.kan.application.port.`in`.comment.UpdateCommentUseCase
import org.buddy.kan.domain.common.Page
import org.buddy.kan.infrastructure.web.UserContext
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
class CommentController(
    private val createCommentUseCase: CreateCommentUseCase,
    private val getCommentUseCase: GetCommentUseCase,
    private val updateCommentUseCase: UpdateCommentUseCase,
    private val deleteCommentUseCase: DeleteCommentUseCase,
) {
    @PostMapping("/api/tickets/{ticketId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    fun createComment(
        @PathVariable ticketId: Long,
        @Valid @RequestBody request: CreateCommentRequest,
    ): CommentResponse {
        val comment =
            createCommentUseCase.createComment(
                CreateCommentUseCase.CreateCommentCommand(
                    ticketId = ticketId,
                    body = request.body,
                    createdBy = UserContext.get(),
                ),
            )
        return CommentResponse.from(comment)
    }

    @GetMapping("/api/tickets/{ticketId}/comments")
    fun listComments(
        @PathVariable ticketId: Long,
        @RequestParam(defaultValue = "50") limit: Int,
        @RequestParam(defaultValue = "0") offset: Int,
    ): Page<CommentResponse> {
        val page = getCommentUseCase.listComments(ticketId, limit, offset)
        return Page(
            items = page.items.map { CommentResponse.from(it) },
            total = page.total,
            limit = page.limit,
            offset = page.offset,
        )
    }

    @GetMapping("/api/comments/{commentId}")
    fun getComment(
        @PathVariable commentId: Long,
    ): CommentResponse = CommentResponse.from(getCommentUseCase.getComment(commentId))

    @PutMapping("/api/comments/{commentId}")
    fun updateComment(
        @PathVariable commentId: Long,
        @Valid @RequestBody request: UpdateCommentRequest,
    ): CommentResponse = CommentResponse.from(updateCommentUseCase.updateComment(commentId, request.body))

    @DeleteMapping("/api/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteComment(
        @PathVariable commentId: Long,
    ) {
        deleteCommentUseCase.deleteComment(commentId)
    }
}
