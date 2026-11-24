package com.gijun.trading.user.domain.user.vo

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class EmailTest :
    FunSpec({
        test("of 는 앞뒤 공백을 떼고 소문자로 바꾼다") {
            Email.of("  Trader@Example.COM ") shouldBe Email("trader@example.com")
        }

        test("정규화하지 않은 값으로는 만들 수 없다") {
            shouldThrow<IllegalArgumentException> { Email("Trader@example.com") }
            shouldThrow<IllegalArgumentException> { Email(" trader@example.com") }
        }

        test("@ 가 하나이고 양쪽이 비어 있지 않아야 한다") {
            listOf("", "trader", "@example.com", "trader@", "a@b@c", "tra der@example.com").forEach { raw ->
                shouldThrow<IllegalArgumentException> { Email.of(raw) }
            }
        }

        test("254자를 넘으면 만들 수 없다") {
            val local = "a".repeat(Email.MAX_LENGTH - "@example.com".length)

            Email("$local@example.com").value.length shouldBe Email.MAX_LENGTH
            shouldThrow<IllegalArgumentException> { Email("a$local@example.com") }
        }

        test("PasswordHash 는 비어 있을 수 없고 255자 이하다") {
            shouldThrow<IllegalArgumentException> { PasswordHash(" ") }
            shouldThrow<IllegalArgumentException> { PasswordHash("h".repeat(PasswordHash.MAX_LENGTH + 1)) }
            PasswordHash("h".repeat(PasswordHash.MAX_LENGTH)).value.length shouldBe PasswordHash.MAX_LENGTH
        }
    })
