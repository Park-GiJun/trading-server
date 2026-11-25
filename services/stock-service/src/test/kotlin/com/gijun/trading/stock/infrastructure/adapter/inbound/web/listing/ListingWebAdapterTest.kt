package com.gijun.trading.stock.infrastructure.adapter.inbound.web.listing

import com.gijun.trading.shared.web.GlobalExceptionHandler
import com.gijun.trading.stock.application.dto.query.GetListingQuery
import com.gijun.trading.stock.application.dto.result.ListingResult
import com.gijun.trading.stock.application.port.inbound.GetListingUseCase
import com.gijun.trading.stock.application.port.inbound.GetListingsUseCase
import com.gijun.trading.stock.domain.listing.model.ListingFixtures
import com.gijun.trading.stock.shared.domain.exception.ListingNotFoundException
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.springframework.test.web.reactive.server.WebTestClient

class ListingWebAdapterTest :
    FunSpec({
        val listedA = ListingResult.from(ListingFixtures.listed(symbol = "TRDA", imagePath = "/listings/TRDA.webp"))
        val listedB = ListingResult.from(ListingFixtures.listed(symbol = "TRDB"))
        val asked = mutableListOf<GetListingQuery>()
        val getListings =
            object : GetListingsUseCase {
                override suspend fun getListings(): List<ListingResult> = listOf(listedA, listedB)
            }
        val getListing =
            object : GetListingUseCase {
                override suspend fun getListing(query: GetListingQuery): ListingResult {
                    asked += query
                    return if (query.symbol == listedA.symbol) listedA else throw ListingNotFoundException(query.symbol.value)
                }
            }
        val client =
            WebTestClient
                .bindToController(ListingWebAdapter(getListings, getListing))
                .controllerAdvice(GlobalExceptionHandler())
                .apiVersioning { it.useRequestHeader("X-API-Version").setDefaultVersion("1").addSupportedVersions("1") }
                .build()

        beforeTest { asked.clear() }

        test("GET /api/stocks 는 상장 종목 목록을 내 스키마로 응답한다") {
            client
                .get()
                .uri("/api/stocks")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.length()")
                .isEqualTo(2)
                .jsonPath("$.data[0].symbol")
                .isEqualTo("TRDA")
                .jsonPath("$.data[0].name")
                .isEqualTo("트레이드에이")
                .jsonPath("$.data[0].tickSize")
                .doesNotExist()
                .jsonPath("$.data[0].referencePrice")
                .isEqualTo(12340)
                .jsonPath("$.data[0].listedAt")
                .isEqualTo("2026-11-22T03:00:00.123456Z")
                .jsonPath("$.data[0].imagePath")
                .isEqualTo("/listings/TRDA.webp")
                .jsonPath("$.data[1].symbol")
                .isEqualTo("TRDB")
                .jsonPath("$.data[1]")
                .value<Map<String, Any?>> { second ->
                    second.containsKey("imagePath") shouldBe true
                    second["imagePath"] shouldBe null
                }.jsonPath("$.error")
                .doesNotExist()
        }

        test("GET /api/stocks/{symbol} 은 경로의 symbol 을 쿼리로 넘기고 종목 한 건을 응답한다") {
            client
                .get()
                .uri("/api/stocks/TRDA")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .jsonPath("$.data.symbol")
                .isEqualTo("TRDA")
                .jsonPath("$.data.tickSize")
                .doesNotExist()

            asked.map { it.symbol.value } shouldContainExactly listOf("TRDA")
        }

        test("없는 종목은 404 LISTING_NOT_FOUND 다") {
            client
                .get()
                .uri("/api/stocks/NONE")
                .exchange()
                .expectStatus()
                .isNotFound
                .expectBody()
                .jsonPath("$.error.code")
                .isEqualTo("LISTING_NOT_FOUND")
                .jsonPath("$.data")
                .doesNotExist()
        }

        test("symbol 형식이 틀린 경로는 UseCase 를 부르지 않고 404 LISTING_NOT_FOUND 다") {
            listOf("trda", "A", "ABCDEFGHI", "TR-A").forEach { raw ->
                client
                    .get()
                    .uri("/api/stocks/{symbol}", raw)
                    .exchange()
                    .expectStatus()
                    .isNotFound
                    .expectBody()
                    .jsonPath("$.error.code")
                    .isEqualTo("LISTING_NOT_FOUND")
            }

            asked shouldContainExactly emptyList()
        }
    })
