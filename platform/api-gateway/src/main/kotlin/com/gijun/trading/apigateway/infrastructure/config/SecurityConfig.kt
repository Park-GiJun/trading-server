package com.gijun.trading.apigateway.infrastructure.config

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.jwk.Curve
import com.nimbusds.jose.jwk.ECKey
import com.nimbusds.jose.jwk.KeyUse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity
import org.springframework.security.config.web.server.ServerHttpSecurity
import org.springframework.security.config.web.server.invoke
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm
import org.springframework.security.oauth2.jwt.JwtIssuerValidator
import org.springframework.security.oauth2.jwt.JwtTimestampValidator
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder
import org.springframework.security.web.server.SecurityWebFilterChain
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers.pathMatchers
import reactor.core.publisher.Flux

@Configuration
@EnableWebFluxSecurity
class SecurityConfig {
    @Bean
    fun securityWebFilterChain(http: ServerHttpSecurity): SecurityWebFilterChain =
        http {
            csrf { disable() }
            httpBasic { disable() }
            formLogin { disable() }
            logout { disable() }
            authorizeExchange {
                authorize(pathMatchers(HttpMethod.POST, "/api/auth/signup", "/api/auth/login"), permitAll)
                authorize(pathMatchers(HttpMethod.GET, "/api/stocks/**"), permitAll)
                authorize("/actuator/health", permitAll)
                authorize("/actuator/prometheus", permitAll)
                authorize(anyExchange, authenticated)
            }
            oauth2ResourceServer { jwt { } }
        }

    @Bean
    fun jwtDecoder(properties: JwtProperties): ReactiveJwtDecoder {
        val jwk =
            ECKey
                .Builder(Curve.P_256, properties.ecPublicKey())
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.ES256)
                .build()
        return NimbusReactiveJwtDecoder
            .withJwkSource { Flux.just(jwk) }
            .jwsAlgorithm(SignatureAlgorithm.ES256)
            .build()
            .apply {
                setJwtValidator(
                    DelegatingOAuth2TokenValidator(
                        JwtTimestampValidator(properties.clockSkew),
                        JwtIssuerValidator(properties.issuer),
                    ),
                )
            }
    }
}
