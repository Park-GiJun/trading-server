plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}

kotlin {
    js {
        browser {
            commonWebpackConfig {
                outputFileName = "trading-console.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        jsMain.dependencies {
            implementation(project(":core"))
            implementation(project(":demo"))
            implementation(compose.runtime)
            implementation(compose.html.core)
            implementation(compose.html.svg)
        }
    }
}
