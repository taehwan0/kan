package org.buddy.kan

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.MySQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

@Testcontainers
@SpringBootTest
abstract class AbstractIntegrationTest {
    @Autowired
    protected lateinit var dsl: org.jooq.DSLContext

    companion object {
        @Container
        @JvmStatic
        val mysql =
            MySQLContainer("mysql:8.0")
                .withDatabaseName("kan")
                .withUsername("kan")
                .withPassword("kan")
                .withCommand(
                    "--innodb-ft-min-token-size=1",
                    "--character-set-server=utf8mb4",
                    "--collation-server=utf8mb4_unicode_ci",
                )

        @DynamicPropertySource
        @JvmStatic
        fun overrideProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url") { mysql.jdbcUrl }
            registry.add("spring.datasource.username") { mysql.username }
            registry.add("spring.datasource.password") { mysql.password }
            registry.add("spring.flyway.enabled") { "true" }
        }
    }
}
