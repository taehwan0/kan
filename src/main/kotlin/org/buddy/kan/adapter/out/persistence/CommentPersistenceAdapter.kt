package org.buddy.kan.adapter.out.persistence

import org.buddy.kan.adapter.`out`.persistence.jooq.tables.references.COMMENTS
import org.buddy.kan.application.port.out.CommentRepository
import org.buddy.kan.domain.comment.Comment
import org.buddy.kan.domain.common.Page
import org.jooq.DSLContext
import org.springframework.stereotype.Repository

@Repository
class CommentPersistenceAdapter(
    private val dsl: DSLContext,
) : CommentRepository {
    override fun save(comment: Comment): Comment {
        val record =
            dsl
                .insertInto(COMMENTS)
                .set(COMMENTS.TICKET_ID, comment.ticketId)
                .set(COMMENTS.BODY, comment.body)
                .set(COMMENTS.CREATED_BY, comment.createdBy)
                .returning()
                .fetchOne()!!
        return record.toComment()
    }

    override fun findById(id: Long): Comment? =
        dsl
            .selectFrom(COMMENTS)
            .where(COMMENTS.ID.eq(id))
            .fetchOne()
            ?.toComment()

    override fun findByTicketId(
        ticketId: Long,
        limit: Int,
        offset: Int,
    ): Page<Comment> {
        val total = dsl.fetchCount(COMMENTS, COMMENTS.TICKET_ID.eq(ticketId)).toLong()
        val items =
            dsl
                .selectFrom(COMMENTS)
                .where(COMMENTS.TICKET_ID.eq(ticketId))
                .orderBy(COMMENTS.CREATED_AT.asc())
                .limit(limit)
                .offset(offset)
                .fetch()
                .map { it.toComment() }
        return Page(items = items, total = total, limit = limit, offset = offset)
    }

    override fun update(comment: Comment): Comment {
        dsl
            .update(COMMENTS)
            .set(COMMENTS.BODY, comment.body)
            .where(COMMENTS.ID.eq(comment.id))
            .execute()
        return findById(comment.id)!!
    }

    override fun delete(id: Long) {
        dsl
            .deleteFrom(COMMENTS)
            .where(COMMENTS.ID.eq(id))
            .execute()
    }

    private fun org.buddy.kan.adapter.`out`.persistence.jooq.tables.records.CommentsRecord.toComment() =
        Comment(
            id = id!!,
            ticketId = ticketId,
            body = body,
            createdBy = createdBy,
            createdAt = createdAt!!,
            updatedAt = updatedAt!!,
        )
}
