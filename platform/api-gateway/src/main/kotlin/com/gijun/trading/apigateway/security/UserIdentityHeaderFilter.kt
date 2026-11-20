package com.gijun.trading.apigateway.security

import java.security.Principal
import kotlinx.coroutines.reactor.awaitSingleOrNull
import kotlinx.coroutines.reactor.mono
import org.springframework.cloud.gateway.filter.GatewayFilterChain
import org.springframework.cloud.gateway.filter.GlobalFilter
import org.springframework.core.Ordered
import org.springframework.http.HttpHeaders
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.stereotype.Component
import org.springframework.web.server.ServerWebExchange
import reactor.core.publisher.Mono

@Component
class UserIdentityHeaderFilter :
    GlobalFilter,
    Ordered {
    override fun filter(
        exchange: ServerWebExchange,
        chain: GatewayFilterChain,
    ): Mono<Void> =
        mono {
            val userId = authenticatedUserId(exchange)
            val request =
                exchange.request
                    .mutate()
                    .headers { headers ->
                        stripClientIdentity(headers)
                        if (userId != null) headers.set(USER_ID_HEADER, userId)
                    }.build()
            chain.filter(exchange.mutate().request(request).build()).awaitSingleOrNull()
        }.then()

    override fun getOrder(): Int = Ordered.HIGHEST_PRECEDENCE

    private fun stripClientIdentity(headers: HttpHeaders) {
        headers
            .headerNames()
            .filter { it.startsWith(USER_HEADER_PREFIX, ignoreCase = true) }
            .forEach(headers::remove)
    }

    private suspend fun authenticatedUserId(exchange: ServerWebExchange): String? =
        (exchange.getPrincipal<Principal>().awaitSingleOrNull() as? JwtAuthenticationToken)?.token?.subject

    private companion object {
        const val USER_HEADER_PREFIX = "X-User-"
        const val USER_ID_HEADER = "X-User-Id"
    }
}
