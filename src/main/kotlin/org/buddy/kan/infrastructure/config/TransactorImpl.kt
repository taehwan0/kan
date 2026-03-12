package org.buddy.kan.infrastructure.config

import org.buddy.kan.application.port.out.Transactor
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class TransactorImpl : Transactor {

    @Transactional
    override fun <T> withTransaction(block: () -> T): T = block()
}
