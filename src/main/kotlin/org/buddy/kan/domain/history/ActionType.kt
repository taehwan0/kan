package org.buddy.kan.domain.history

enum class ActionType(
    val value: String,
) {
    CREATED("created"),
    COLUMN_CHANGED("column_changed"),
    PRIORITY_CHANGED("priority_changed"),
    MILESTONE_CHANGED("milestone_changed"),
    PARENT_CHANGED("parent_changed"),
    UPDATED("updated"),
    LABEL_ADDED("label_added"),
    LABEL_REMOVED("label_removed"),
    SOFT_DELETED("soft_deleted"),
    RESTORED("restored"),
    AUTO_ARCHIVED("auto_archived"),
    HARD_DELETED("hard_deleted"),
}
