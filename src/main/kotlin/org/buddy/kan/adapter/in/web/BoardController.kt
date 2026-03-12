package org.buddy.kan.adapter.`in`.web

import org.buddy.kan.adapter.`in`.web.dto.BoardResponse
import org.buddy.kan.adapter.`in`.web.dto.CreateBoardRequest
import org.buddy.kan.adapter.`in`.web.dto.UpdateBoardRequest
import org.buddy.kan.application.port.`in`.board.CreateBoardUseCase
import org.buddy.kan.application.port.`in`.board.DeleteBoardUseCase
import org.buddy.kan.application.port.`in`.board.GetBoardUseCase
import org.buddy.kan.application.port.`in`.board.UpdateBoardUseCase
import org.buddy.kan.domain.common.Page
import org.buddy.kan.infrastructure.web.UserContext
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/boards")
class BoardController(
    private val createBoardUseCase: CreateBoardUseCase,
    private val getBoardUseCase: GetBoardUseCase,
    private val updateBoardUseCase: UpdateBoardUseCase,
    private val deleteBoardUseCase: DeleteBoardUseCase,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createBoard(
        @Valid @RequestBody request: CreateBoardRequest,
    ): BoardResponse {
        val board =
            createBoardUseCase.createBoard(
                CreateBoardUseCase.CreateBoardCommand(
                    name = request.name,
                    description = request.description,
                    autoArchiveDays = request.autoArchiveDays,
                    createdBy = UserContext.get(),
                ),
            )
        return BoardResponse.from(board)
    }

    @GetMapping
    fun listBoards(
        @RequestParam(defaultValue = "50") limit: Int,
        @RequestParam(defaultValue = "0") offset: Int,
    ): Page<BoardResponse> {
        val page = getBoardUseCase.listBoards(limit, offset)
        return Page(
            items = page.items.map { BoardResponse.from(it) },
            total = page.total,
            limit = page.limit,
            offset = page.offset,
        )
    }

    @GetMapping("/{boardId}")
    fun getBoard(
        @PathVariable boardId: Long,
    ): BoardResponse = BoardResponse.from(getBoardUseCase.getBoard(boardId))

    @PutMapping("/{boardId}")
    fun updateBoard(
        @PathVariable boardId: Long,
        @Valid @RequestBody request: UpdateBoardRequest,
    ): BoardResponse {
        val board =
            updateBoardUseCase.updateBoard(
                boardId,
                UpdateBoardUseCase.UpdateBoardCommand(
                    name = request.name,
                    description = request.description,
                    autoArchiveDays = request.autoArchiveDays,
                ),
            )
        return BoardResponse.from(board)
    }

    @DeleteMapping("/{boardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteBoard(
        @PathVariable boardId: Long,
        @RequestParam(defaultValue = "false") force: Boolean,
    ) {
        deleteBoardUseCase.deleteBoard(boardId, force)
    }
}
