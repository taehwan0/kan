package org.buddy.kan.domain.milestone

sealed class MilestoneException(
    message: String,
) : RuntimeException(message) {
    class NotFound(
        id: Long,
    ) : MilestoneException("milestone with id $id not found")
}
