pluginManagement {
    includeBuild("build-logic")
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "trading-server"

include("libs:kernel")
include("libs:shared")
include("libs:contracts")

include("platform:config-server")
include("platform:discovery-server")
include("platform:api-gateway")

include("services:user-service")
include("services:account-service")
include("services:order-service")
include("services:engine-service")
include("services:stock-service")
include("services:bot-service")
