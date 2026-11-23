package com.gijun.trading.shared.infrastructure.config

import com.gijun.trading.shared.web.GlobalExceptionHandler
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
import org.springframework.context.annotation.Import

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@Import(GlobalExceptionHandler::class)
class TradingWebAutoConfiguration
