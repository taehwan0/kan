package org.buddy.kan

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class KanApplication

fun main(args: Array<String>) {
    runApplication<KanApplication>(*args)
}
