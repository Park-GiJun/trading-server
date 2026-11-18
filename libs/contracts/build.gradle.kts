plugins {
    id("trading.kotlin")
    id("trading.testing")
    `java-library`
}

dependencies {
    implementation(libs.jackson.databind)
    implementation(libs.jackson.module.kotlin)
}
