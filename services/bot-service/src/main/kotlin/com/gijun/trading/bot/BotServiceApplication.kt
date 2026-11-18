package com.gijun.trading.bot

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@ConfigurationPropertiesScan
@SpringBootApplication
class BotServiceApplication

fun main(args: Array<String>) {
    runApplication<BotServiceApplication>(*args)
}
