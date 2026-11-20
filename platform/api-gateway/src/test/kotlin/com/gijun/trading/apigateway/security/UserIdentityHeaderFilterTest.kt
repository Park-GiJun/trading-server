package com.gijun.trading.apigateway.security

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.ECDSASigner
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.sun.net.httpserver.Headers
import com.sun.net.httpserver.HttpServer
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.net.InetSocketAddress
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.interfaces.ECPrivateKey
import java.security.spec.ECGenParameterSpec
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.Date
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.env.Environment
import org.springframework.http.HttpStatus
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.reactive.server.WebTestClient

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UserIdentityHeaderFilterTest : FunSpec() {
    @Autowired
    lateinit var environment: Environment

    init {
        extension(SpringExtension())

        val client by lazy {
            WebTestClient
                .bindToServer()
                .baseUrl("http://localhost:${environment.getProperty("local.server.port")}")
                .build()
        }

        beforeTest { downstream.lastHeaders.set(null) }

        test("인증 없이 통과하는 경로에서도 클라이언트가 보낸 X-User-* 는 지운다") {
            client
                .get()
                .uri("/api/stocks/005930")
                .header("X-User-Id", "forged")
                .header("x-user-role", "admin")
                .exchange()
                .expectStatus()
                .isOk

            val headers = downstream.lastHeaders.get().shouldNotBeNull()
            headers.getFirst("X-User-Id").shouldBeNull()
            headers.getFirst("X-User-Role").shouldBeNull()
        }

        test("유효한 토큰이면 X-User-Id 는 sub 이고 위조한 값을 덮어쓴다") {
            client
                .get()
                .uri("/api/orders")
                .header("Authorization", "Bearer ${token(subject = "user-1")}")
                .header("X-User-Id", "forged")
                .exchange()
                .expectStatus()
                .isOk

            val headers = downstream.lastHeaders.get().shouldNotBeNull()
            headers["X-User-Id"] shouldBe listOf("user-1")
        }

        test("토큰 없이 보호 경로를 부르면 401") {
            client
                .get()
                .uri("/api/orders")
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.UNAUTHORIZED)

            downstream.lastHeaders.get().shouldBeNull()
        }

        test("iss 가 다르면 401") {
            client
                .get()
                .uri("/api/orders")
                .header("Authorization", "Bearer ${token(issuer = "someone-else")}")
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.UNAUTHORIZED)
        }

        test("허용 오차 30초를 넘겨 만료된 토큰이면 401") {
            client
                .get()
                .uri("/api/orders")
                .header("Authorization", "Bearer ${token(expiresAt = Instant.now().minusSeconds(31 + 5))}")
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.UNAUTHORIZED)
        }

        test("다른 키로 서명한 토큰이면 401") {
            client
                .get()
                .uri("/api/orders")
                .header("Authorization", "Bearer ${token(signingKey = newKeyPair())}")
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.UNAUTHORIZED)
        }
    }

    companion object {
        private val keyPair = newKeyPair()
        private val downstream = Downstream()

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("trading.jwt.public-key") { pem(keyPair) }
            registry.add("spring.cloud.gateway.server.webflux.routes[0].id") { "downstream" }
            registry.add("spring.cloud.gateway.server.webflux.routes[0].uri") { downstream.uri }
            registry.add("spring.cloud.gateway.server.webflux.routes[0].predicates[0]") { "Path=/api/**" }
        }

        private fun newKeyPair(): KeyPair =
            KeyPairGenerator
                .getInstance("EC")
                .apply { initialize(ECGenParameterSpec("secp256r1")) }
                .generateKeyPair()

        private fun pem(keyPair: KeyPair): String =
            "-----BEGIN PUBLIC KEY-----\n" +
                Base64.getMimeEncoder().encodeToString(keyPair.public.encoded) +
                "\n-----END PUBLIC KEY-----"

        private fun token(
            subject: String = "user-1",
            issuer: String = "trading-user",
            expiresAt: Instant = Instant.now().plus(Duration.ofMinutes(30)),
            signingKey: KeyPair = keyPair,
        ): String {
            val claims =
                JWTClaimsSet
                    .Builder()
                    .issuer(issuer)
                    .subject(subject)
                    .issueTime(Date.from(expiresAt.minus(Duration.ofMinutes(30))))
                    .expirationTime(Date.from(expiresAt))
                    .jwtID(UUID.randomUUID().toString())
                    .build()
            return SignedJWT(JWSHeader(JWSAlgorithm.ES256), claims)
                .apply { sign(ECDSASigner(signingKey.private as ECPrivateKey)) }
                .serialize()
        }
    }

    private class Downstream {
        val lastHeaders = AtomicReference<Headers?>()

        private val server =
            HttpServer.create(InetSocketAddress("localhost", 0), 0).apply {
                createContext("/") { exchange ->
                    lastHeaders.set(exchange.requestHeaders)
                    exchange.sendResponseHeaders(200, -1)
                    exchange.close()
                }
                start()
            }

        val uri: String get() = "http://localhost:${server.address.port}"
    }
}
