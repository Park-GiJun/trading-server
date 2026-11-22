package com.gijun.trading.stock.domain.listing.model

import com.gijun.trading.contracts.vo.Symbol
import com.gijun.trading.stock.domain.listing.enums.ListingStatus
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant

class ListingModelTest :
    FunSpec({
        val now = Instant.parse("2026-11-22T03:00:00Z")

        val registered =
            ListingModel(
                symbol = Symbol("TRDA"),
                name = "트레이드에이",
                tickSize = 10,
                referencePrice = 12_340,
                status = ListingStatus.REGISTERED,
                listedAt = null,
            )

        test("REGISTERED 종목을 상장하면 LISTED 가 되고 상장 시각이 적힌다") {
            val listed = registered.list(now)

            listed.status shouldBe ListingStatus.LISTED
            listed.listedAt shouldBe now
            listed.copy(status = ListingStatus.REGISTERED, listedAt = null) shouldBe registered
        }

        test("대표 이미지 경로는 없거나 /listings/<SYMBOL>.webp 모양이다") {
            registered.imagePath shouldBe null
            registered.copy(imagePath = "/listings/TRDA.webp").imagePath shouldBe "/listings/TRDA.webp"

            listOf(
                "",
                "listings/TRDA.webp",
                "/listings/trda.webp",
                "/listings/TRDA.png",
                "/listings/../TRDA.webp",
                "https://example.com/TRDA.webp",
            ).forEach { path -> shouldThrow<IllegalArgumentException> { registered.copy(imagePath = path) } }
        }

        test("상장해도 대표 이미지 경로는 그대로다") {
            registered.copy(imagePath = "/listings/TRDA.webp").list(now).imagePath shouldBe "/listings/TRDA.webp"
        }

        test("상장은 원본을 바꾸지 않는다") {
            registered.list(now)

            registered.status shouldBe ListingStatus.REGISTERED
            registered.listedAt shouldBe null
        }

        test("이미 상장한 종목은 다시 상장할 수 없다") {
            val listed = registered.list(now)

            shouldThrow<IllegalStateException> { listed.list(now.plusSeconds(1)) }
        }

        test("상장 폐지한 종목은 상장할 수 없다") {
            val delisted = registered.copy(status = ListingStatus.DELISTED, listedAt = now)

            shouldThrow<IllegalStateException> { delisted.list(now) }
        }

        test("REGISTERED 종목만 상장 시각이 없다") {
            shouldThrow<IllegalArgumentException> { registered.copy(listedAt = now) }
            shouldThrow<IllegalArgumentException> { registered.copy(status = ListingStatus.LISTED) }
            shouldThrow<IllegalArgumentException> { registered.copy(status = ListingStatus.DELISTED) }
        }

        test("이름 · 호가 단위 · 기준가를 검증한다") {
            shouldThrow<IllegalArgumentException> { registered.copy(name = " ") }
            shouldThrow<IllegalArgumentException> { registered.copy(tickSize = 0) }
            shouldThrow<IllegalArgumentException> { registered.copy(tickSize = -10) }
            shouldThrow<IllegalArgumentException> { registered.copy(referencePrice = 0) }
            shouldThrow<IllegalArgumentException> { registered.copy(referencePrice = -100) }
            shouldThrow<IllegalArgumentException> { registered.copy(tickSize = 50) }
        }

        test("기준가가 호가 단위 하나와 같아도 된다") {
            registered.copy(tickSize = 100, referencePrice = 100).referencePrice shouldBe 100
        }

        test("LISTED 종목만 거래할 수 있다") {
            registered.isTradable() shouldBe false
            registered.list(now).isTradable() shouldBe true
            registered.copy(status = ListingStatus.DELISTED, listedAt = now).isTradable() shouldBe false
        }

        test("가격은 호가 단위의 배수여야 한다") {
            registered.isOnTick(12_340) shouldBe true
            registered.isOnTick(10) shouldBe true
            registered.isOnTick(12_345) shouldBe false
            registered.isOnTick(0) shouldBe false
            registered.isOnTick(-10) shouldBe false
        }
    })
