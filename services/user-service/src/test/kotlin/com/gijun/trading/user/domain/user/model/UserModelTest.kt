package com.gijun.trading.user.domain.user.model

import com.gijun.trading.contracts.vo.UserId
import com.gijun.trading.user.domain.user.enums.UserEventType
import com.gijun.trading.user.domain.user.enums.UserStatus
import com.gijun.trading.user.domain.user.vo.UserEventSeq
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain

class UserModelTest :
    FunSpec({
        val active = UserFixtures.active()

        test("가입한 회원은 ACTIVE 이고 가입 시각이 적힌다") {
            active.status shouldBe UserStatus.ACTIVE
            active.createdAt shouldBe UserFixtures.CREATED_AT
            active.canLogin() shouldBe true
        }

        test("가입할 때 displayName 의 앞뒤 공백을 뗀다") {
            UserFixtures.active(displayName = "  거래자  ").displayName shouldBe "거래자"
        }

        test("userId 는 소문자 UUID 여야 한다") {
            shouldThrow<IllegalArgumentException> { active.copy(userId = UserId("user-1")) }
            shouldThrow<IllegalArgumentException> { active.copy(userId = UserId(UserFixtures.USER_ID.uppercase())) }
        }

        test("displayName 은 비어 있지 않고 50자 이하다") {
            shouldThrow<IllegalArgumentException> { active.copy(displayName = " ") }
            shouldThrow<IllegalArgumentException> { active.copy(displayName = " 거래자") }
            shouldThrow<IllegalArgumentException> { active.copy(displayName = "가".repeat(51)) }
            active.copy(displayName = "가".repeat(50)).displayName.length shouldBe 50
        }

        test("ACTIVE 회원을 정지하면 SUSPENDED 가 되고 로그인할 수 없다") {
            val suspended = active.suspend()

            suspended.status shouldBe UserStatus.SUSPENDED
            suspended.canLogin() shouldBe false
            suspended.copy(status = UserStatus.ACTIVE) shouldBe active
        }

        test("이미 정지한 회원은 다시 정지할 수 없다") {
            shouldThrow<IllegalStateException> { active.suspend().suspend() }
        }

        test("모델을 문자열로 바꿔도 비밀번호 해시가 드러나지 않는다") {
            active.toString() shouldNotContain "argon2id"
            active.passwordHash.toString() shouldNotContain "argon2id"
        }

        test("가입 이벤트는 seq 1 이고 가입 시각과 같다") {
            val event = UserEventModel.registered(active)

            event.userId shouldBe active.userId
            event.seq shouldBe UserEventSeq.FIRST
            event.eventType shouldBe UserEventType.REGISTERED
            event.occurredAt shouldBe active.createdAt
        }

        test("정지 이벤트는 넘겨받은 seq 와 시각을 그대로 갖는다") {
            val now = UserFixtures.CREATED_AT.plusSeconds(60)
            val event = UserEventModel.suspended(active.userId, UserEventSeq.FIRST.next(), now)

            event.seq shouldBe UserEventSeq(2)
            event.eventType shouldBe UserEventType.SUSPENDED
            event.occurredAt shouldBe now
        }

        test("이벤트 seq 는 1부터다") {
            shouldThrow<IllegalArgumentException> { UserEventSeq(0) }
        }
    })
