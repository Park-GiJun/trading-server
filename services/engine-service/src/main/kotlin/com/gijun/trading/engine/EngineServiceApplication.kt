package com.gijun.trading.engine

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@ConfigurationPropertiesScan
@SpringBootApplication
class EngineServiceApplication

fun main(args: Array<String>) {
    runApplication<EngineServiceApplication>(*args)
}
