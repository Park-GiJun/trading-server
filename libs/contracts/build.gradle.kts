plugins {
    id("trading.kotlin")
    id("trading.testing")
    `java-library`
}

dependencies {
    implementation(libs.jackson.databind)
    implementation(libs.jackson.module.kotlin)
}

tasks.register<JavaExec>("generateTopics") {
    group = "trading"
    description = "TradingTopics 에서 infra/kafka/topics.txt 를 다시 만든다"
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.gijun.trading.contracts.TopicsFileKt")
    workingDir = rootDir
}
