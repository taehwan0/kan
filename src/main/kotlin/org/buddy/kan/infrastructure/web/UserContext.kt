package org.buddy.kan.infrastructure.web

object UserContext {
    private val holder = ThreadLocal<String>()

    fun set(userId: String) {
        holder.set(userId)
    }

    fun get(): String = holder.get() ?: "anonymous"

    fun clear() {
        holder.remove()
    }
}
