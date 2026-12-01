plugins {
    id("trading.kotlin")
    id("trading.testing")
    `java-library`
    `java-test-fixtures`
}

dependencies {
    api(platform(libs.spring.boot.dependencies))
    api(platform(libs.kotlinx.coroutines.bom))

    api(project(":libs:kernel"))
    implementation(project(":libs:contracts"))
    api(libs.exposed.core)
    api(libs.exposed.r2dbc)
    api(libs.exposed.json)
    api(libs.exposed.java.time)
    api("org.jetbrains.kotlinx:kotlinx-coroutines-reactor")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-slf4j")
    implementation("io.r2dbc:r2dbc-pool")
    implementation(libs.kotlin.logging)

    compileOnly("org.springframework.boot:spring-boot-starter-webflux")
    compileOnly("org.springframework.boot:spring-boot-starter-kafka")
    compileOnly("org.postgresql:r2dbc-postgresql")
    compileOnly("tools.jackson.module:jackson-module-kotlin")
    compileOnly("io.micrometer:micrometer-core")
    compileOnly("io.micrometer:micrometer-tracing")
    compileOnly("io.micrometer:context-propagation")

    testImplementation("org.springframework.boot:spring-boot-starter-webflux")
    testImplementation("org.springframework.boot:spring-boot-starter-kafka")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("tools.jackson.module:jackson-module-kotlin")
    testImplementation("org.postgresql:r2dbc-postgresql")
    testImplementation("io.micrometer:micrometer-core")

    testFixturesApi(platform(libs.spring.boot.dependencies))
    testFixturesApi(platform(libs.kotlinx.coroutines.bom))
    testFixturesApi(libs.embedded.postgres)
    testFixturesApi(libs.exposed.r2dbc)
    testFixturesApi(libs.kotest.runner.junit5)
    testFixturesApi(libs.konsist)
    testFixturesImplementation("io.r2dbc:r2dbc-pool")
    testFixturesImplementation("org.postgresql:r2dbc-postgresql")
}
