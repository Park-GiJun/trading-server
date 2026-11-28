import io.spring.gradle.dependencymanagement.dsl.DependencyManagementExtension
import org.springframework.boot.gradle.tasks.bundling.BootJar

plugins {
    id("trading.kotlin")
    id("trading.testing")
    id("org.jetbrains.kotlin.plugin.spring")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

configure<DependencyManagementExtension> {
    imports {
        mavenBom("org.springframework.cloud:spring-cloud-dependencies:${catalogVersion("springCloud")}")
    }
}

extra["kotlin-coroutines.version"] = catalogVersion("kotlinxCoroutines")

dependencies {
    "implementation"("org.springframework.boot:spring-boot-starter-actuator")
    "runtimeOnly"("io.micrometer:micrometer-registry-prometheus")
    "implementation"("org.jetbrains.kotlin:kotlin-reflect")
    "implementation"(catalogLibrary("kotlin-logging"))

    "testImplementation"("org.springframework.boot:spring-boot-starter-test")
    "testImplementation"(catalogLibrary("kotest-extensions-spring"))
}

tasks.named<BootJar>("bootJar") {
    archiveFileName.set("${project.name}.jar")
}
tasks.named<Jar>("jar") {
    enabled = false
}
