import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("org.springframework.boot") version "3.4.3"
    id("io.spring.dependency-management") version "1.1.7"
    kotlin("jvm") version "2.1.10"
    kotlin("plugin.spring") version "2.1.10"
    id("org.jlleitschuh.gradle.ktlint") version "12.1.2"
    id("io.gitlab.arturbosch.detekt") version "1.23.7"
    id("nu.studer.jooq") version "9.0"
}

group = "org.buddy"
version = "0.2.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

val testcontainersVersion = "1.20.4"
val jooqVersion = "3.19.19"

val dbUrl = System.getenv("KAN_DB_URL") ?: "jdbc:mysql://localhost:3306/kan?useSSL=false&serverTimezone=UTC&characterEncoding=UTF-8"
val dbUser = System.getenv("KAN_DB_USER") ?: "kan"
val dbPassword = System.getenv("KAN_DB_PASSWORD") ?: "kan"

dependencies {
    // Spring Boot
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-jooq")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-aop")

    // Kotlin
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlin:kotlin-reflect")

    // Database
    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-mysql")
    runtimeOnly("com.mysql:mysql-connector-j")

    // JOOQ (Spring Boot manages version)
    jooqGenerator("org.jooq:jooq:$jooqVersion")
    jooqGenerator("org.jooq:jooq-meta:$jooqVersion")
    jooqGenerator("org.jooq:jooq-codegen:$jooqVersion")
    jooqGenerator("com.mysql:mysql-connector-j")
    jooqGenerator("org.slf4j:slf4j-simple:2.0.16")

    // Test
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.testcontainers:junit-jupiter:$testcontainersVersion")
    testImplementation("org.testcontainers:mysql:$testcontainersVersion")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.4.0")
}

dependencyManagement {
    imports {
        mavenBom("org.testcontainers:testcontainers-bom:$testcontainersVersion")
    }
}

tasks.withType<KotlinCompile> {
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict")
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
    val testType = project.findProperty("testType") as String?
    when (testType) {
        "unit" -> exclude("**/*IntegrationTest*", "**/*PersistenceAdapterTest*")
        "integration" -> include("**/*IntegrationTest*", "**/*PersistenceAdapterTest*")
        else -> { /* 전체 실행 */ }
    }
}

// JOOQ codegen 전에 로컬 MySQL에 스키마를 적용하는 태스크
val applySchema by tasks.registering(Exec::class) {
    description = "로컬 MySQL에 V1__initial.sql 스키마를 적용합니다 (generateJooq 선행 작업)"
    val sqlFile = file("src/main/resources/db/migration/V1__initial.sql")
    commandLine(
        "mysql",
        "-u",
        dbUser,
        "-p$dbPassword",
        "-h",
        "127.0.0.1",
        "--force",
        "kan",
    )
    standardInput = sqlFile.inputStream()
    isIgnoreExitValue = true
}

jooq {
    version = jooqVersion
    configurations {
        create("main") {
            jooqConfiguration.apply {
                logging = org.jooq.meta.jaxb.Logging.WARN
                jdbc.apply {
                    driver = "com.mysql.cj.jdbc.Driver"
                    url = dbUrl
                    user = dbUser
                    password = dbPassword
                }
                generator.apply {
                    name = "org.jooq.codegen.KotlinGenerator"
                    database.apply {
                        name = "org.jooq.meta.mysql.MySQLDatabase"
                        inputSchema = "kan"
                        excludes = "flyway_schema_history"
                    }
                    generate.apply {
                        isDeprecated = false
                        isRecords = true
                        isImmutablePojos = false
                        isFluentSetters = true
                        isKotlinNotNullPojoAttributes = true
                        isKotlinNotNullRecordAttributes = true
                    }
                    target.apply {
                        packageName = "org.buddy.kan.adapter.out.persistence.jooq"
                        directory = "build/generated-sources/jooq"
                    }
                    strategy.name = "org.jooq.codegen.DefaultGeneratorStrategy"
                }
            }
        }
    }
}

// applySchema → generateJooq → compileKotlin 순서 보장
tasks.named("generateJooq") {
    dependsOn(applySchema)
}

tasks.named("compileKotlin") {
    dependsOn(tasks.named("generateJooq"))
}

ktlint {
    version.set("1.5.0")
    android.set(false)
    ignoreFailures.set(false)
    reporters {
        reporter(org.jlleitschuh.gradle.ktlint.reporter.ReporterType.PLAIN)
    }
    filter {
        exclude("**/generated/**")
        exclude("**/build/**")
    }
}

detekt {
    config.setFrom("detekt.yml")
    buildUponDefaultConfig = true
    ignoreFailures = false
    source.setFrom(
        "src/main/kotlin",
        "src/test/kotlin",
    )
}

sourceSets {
    main {
        kotlin {
            srcDir("build/generated-sources/jooq")
        }
    }
}
