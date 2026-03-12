package org.buddy.kan.application.service

import org.buddy.kan.application.port.`in`.board.CreateBoardUseCase
import org.buddy.kan.application.port.`in`.board.DeleteBoardUseCase
import org.buddy.kan.application.port.`in`.board.GetBoardUseCase
import org.buddy.kan.application.port.`in`.board.UpdateBoardUseCase
import org.buddy.kan.application.port.out.BoardRepository
import org.buddy.kan.application.port.out.ColumnRepository
import org.buddy.kan.application.port.out.Transactor
import org.buddy.kan.domain.board.Board
import org.buddy.kan.domain.board.BoardException
import org.buddy.kan.domain.common.Page
import org.springframework.stereotype.Service

@Service
class BoardService(
    private val boardRepo: BoardRepository,
    private val columnRepo: ColumnRepository,
    private val transactor: Transactor,
) : CreateBoardUseCase,
    GetBoardUseCase,
    UpdateBoardUseCase,
    DeleteBoardUseCase {
    override fun createBoard(command: CreateBoardUseCase.CreateBoardCommand): Board =
        transactor.withTransaction {
            if (boardRepo.findByName(command.name) != null) {
                throw BoardException.DuplicateName(command.name)
            }
            val board =
                boardRepo.save(
                    Board(
                        name = command.name,
                        description = command.description,
                        autoArchiveDays = command.autoArchiveDays,
                        createdBy = command.createdBy,
                    ),
                )
            columnRepo.initializeSystemColumns(board.id)
            board
        }

    override fun getBoard(id: Long): Board = boardRepo.findById(id) ?: throw BoardException.NotFound(id)

    override fun listBoards(
        limit: Int,
        offset: Int,
    ): Page<Board> = boardRepo.findAll(limit, offset)

    override fun updateBoard(
        id: Long,
        command: UpdateBoardUseCase.UpdateBoardCommand,
    ): Board {
        val board = boardRepo.findById(id) ?: throw BoardException.NotFound(id)
        if (command.name != null && command.name != board.name) {
            if (boardRepo.findByName(command.name) != null) {
                throw BoardException.DuplicateName(command.name)
            }
        }
        val updated =
            board.copy(
                name = command.name ?: board.name,
                description = command.description ?: board.description,
                autoArchiveDays = command.autoArchiveDays ?: board.autoArchiveDays,
            )
        return boardRepo.update(updated)
    }

    override fun deleteBoard(
        id: Long,
        force: Boolean,
    ) {
        if (!force) throw BoardException.ForceDeleteRequired()
        boardRepo.findById(id) ?: throw BoardException.NotFound(id)
        boardRepo.delete(id)
    }
}
