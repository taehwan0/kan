package org.buddy.kan.application.service

import org.buddy.kan.application.port.`in`.column.CreateColumnUseCase
import org.buddy.kan.application.port.`in`.column.DeleteColumnUseCase
import org.buddy.kan.application.port.`in`.column.GetColumnUseCase
import org.buddy.kan.application.port.out.BoardRepository
import org.buddy.kan.application.port.out.ColumnRepository
import org.buddy.kan.application.port.out.Transactor
import org.buddy.kan.domain.board.BoardException
import org.buddy.kan.domain.column.Column
import org.buddy.kan.domain.column.ColumnException
import org.springframework.stereotype.Service

@Service
class ColumnService(
    private val boardRepo: BoardRepository,
    private val columnRepo: ColumnRepository,
    private val transactor: Transactor,
) : CreateColumnUseCase,
    GetColumnUseCase,
    DeleteColumnUseCase {
    override fun createColumn(
        boardId: Long,
        name: String,
        position: Int,
    ): Column =
        transactor.withTransaction {
            boardRepo.findById(boardId) ?: throw BoardException.NotFound(boardId)

            val wipColumn =
                columnRepo.findSystemColumnByBoardIdAndName(boardId, "WIP")
                    ?: throw ColumnException.InvalidPosition(position)
            val doneColumn =
                columnRepo.findSystemColumnByBoardIdAndName(boardId, "DONE")
                    ?: throw ColumnException.InvalidPosition(position)

            if (position <= wipColumn.position || position >= doneColumn.position) {
                throw ColumnException.InvalidPosition(position)
            }

            if (columnRepo.findByBoardIdAndName(boardId, name) != null) {
                throw ColumnException.DuplicateName(boardId, name)
            }

            columnRepo.shiftPositionsDown(boardId, position)
            columnRepo.save(
                Column(
                    boardId = boardId,
                    name = name,
                    position = position,
                    isSystem = false,
                ),
            )
        }

    override fun getColumn(id: Long): Column = columnRepo.findById(id) ?: throw ColumnException.NotFound(id)

    override fun listColumns(boardId: Long): List<Column> = columnRepo.findByBoardId(boardId)

    override fun deleteColumn(
        id: Long,
        moveToColumnId: Long?,
    ) {
        transactor.withTransaction {
            val column = columnRepo.findById(id) ?: throw ColumnException.NotFound(id)
            if (column.isSystem) {
                throw ColumnException.SystemColumnImmutable(column.name)
            }
            columnRepo.shiftPositionsUp(column.boardId, column.position)
            columnRepo.delete(id)
        }
    }
}
