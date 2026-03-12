package org.buddy.kan.application.port.out

interface Transactor {
    fun <T> withTransaction(block: () -> T): T
}
