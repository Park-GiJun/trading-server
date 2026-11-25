package com.gijun.trading.order.infrastructure.adapter.inbound.web.order

import com.gijun.trading.contracts.vo.OrderType
import com.gijun.trading.contracts.vo.Price
import com.gijun.trading.contracts.vo.Quantity
import com.gijun.trading.contracts.vo.Side
import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.order.application.dto.command.PlaceOrderCommand
import com.gijun.trading.order.application.dto.result.PlaceOrderResult
import com.gijun.trading.order.application.port.inbound.PlaceOrderUseCase
import com.gijun.trading.order.domain.order.enums.OrderStatus
import com.gijun.trading.order.domain.order.model.OrderFixtures
import com.gijun.trading.order.domain.order.vo.IdempotencyKey
import com.gijun.trading.order.shared.domain.exception.IdempotencyKeyReusedException
import com.gijun.trading.shared.web.GlobalExceptionHandler
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient

class OrderWebAdapterTest :
    FunSpec({
        val placed = mutableListOf<PlaceOrderCommand>()
        val placeOrder =
            object : PlaceOrderUseCase {
                override suspend fun placeOrder(command: PlaceOrderCommand): PlaceOrderResult {
                    placed += command
                    if (command.idempotencyKey.value == "reused") throw IdempotencyKeyReusedException(command.idempotencyKey.value)
                    return PlaceOrderResult(orderId = OrderFixtures.ORDER, status = OrderStatus.PENDING)
                }
            }
        val client =
            WebTestClient
                .bindToController(OrderWebAdapter(placeOrder))
                .controllerAdvice(GlobalExceptionHandler())
                .apiVersioning { it.useRequestHeader("X-API-Version").setDefaultVersion("1").addSupportedVersions("1") }
                .build()
        val body = """{"symbol":"TRDA","side":"BUY","type":"LIMIT","price":12340,"quantity":10}"""

        fun post(
            json: String = body,
            userId: String? = OrderFixtures.USER.value,
            idempotencyKey: String? = "key-1",
        ): WebTestClient.ResponseSpec =
            client
                .post()
                .uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .headers { headers ->
                    userId?.let { headers.set("X-User-Id", it) }
                    idempotencyKey?.let { headers.set("Idempotency-Key", it) }
                }.bodyValue(json)
                .exchange()

        beforeTest { placed.clear() }

        test("POST /api/orders 는 헤더의 회원과 멱등 키로 커맨드를 만들고 202 orderId · PENDING 을 응답한다") {
            post()
                .expectStatus()
                .isAccepted
                .expectBody()
                .jsonPath("$.data.orderId")
                .isEqualTo(OrderFixtures.ORDER.value)
                .jsonPath("$.data.status")
                .isEqualTo("PENDING")
                .jsonPath("$.error")
                .doesNotExist()

            placed shouldContainExactly
                listOf(
                    PlaceOrderCommand(
                        userId = UserId(OrderFixtures.USER.value),
                        idempotencyKey = IdempotencyKey("key-1"),
                        symbol = Symbol("TRDA"),
                        side = Side.BUY,
                        type = OrderType.LIMIT,
                        price = Price(12_340),
                        quantity = Quantity(10),
                    ),
                )
        }

        test("VO 로 만들 수 없는 값은 UseCase 를 부르지 않고 400 INVALID_ORDER 다") {
            listOf(
                """{"symbol":"TRDA","side":"BUY","type":"LIMIT","price":0,"quantity":10}""",
                """{"symbol":"TRDA","side":"BUY","type":"LIMIT","price":12340,"quantity":-1}""",
                """{"symbol":"trda","side":"BUY","type":"LIMIT","price":12340,"quantity":10}""",
            ).forEach { json ->
                post(json = json)
                    .expectStatus()
                    .isBadRequest
                    .expectBody()
                    .jsonPath("$.error.code")
                    .isEqualTo("INVALID_ORDER")
            }
            post(idempotencyKey = " ")
                .expectStatus()
                .isBadRequest
                .expectBody()
                .jsonPath("$.error.code")
                .isEqualTo("INVALID_ORDER")

            placed shouldContainExactly emptyList()
        }

        test("멱등 키 헤더나 회원 헤더가 없으면 UseCase 를 부르지 않고 400 이다") {
            post(idempotencyKey = null).expectStatus().isBadRequest
            post(userId = null).expectStatus().isBadRequest

            placed shouldContainExactly emptyList()
        }

        test("모르는 side 는 UseCase 를 부르지 않고 400 이다") {
            post(json = """{"symbol":"TRDA","side":"HOLD","type":"LIMIT","price":12340,"quantity":10}""").expectStatus().isBadRequest

            placed shouldContainExactly emptyList()
        }

        test("지원하지 않는 API 버전은 UseCase 를 부르지 않고 400 이다") {
            client
                .post()
                .uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-API-Version", "2")
                .header("X-User-Id", OrderFixtures.USER.value)
                .header("Idempotency-Key", "key-1")
                .bodyValue(body)
                .exchange()
                .expectStatus()
                .isBadRequest

            placed shouldContainExactly emptyList()
        }

        test("UseCase 의 도메인 예외는 카테고리의 status 와 에러코드로 응답한다") {
            post(idempotencyKey = "reused")
                .expectStatus()
                .isEqualTo(422)
                .expectBody()
                .jsonPath("$.error.code")
                .isEqualTo("IDEMPOTENCY_KEY_REUSED")
                .jsonPath("$.data")
                .doesNotExist()
        }
    })
