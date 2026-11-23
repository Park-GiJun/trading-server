package com.gijun.trading.client.core

import com.gijun.trading.client.contract.ApiErrorCode
import com.gijun.trading.client.contract.HoldRejectReason
import com.gijun.trading.client.core.api.ApiException
import com.gijun.trading.client.core.state.Load
import com.gijun.trading.client.core.text.ErrorText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class ErrorTextTest {
    @Test
    fun apiExceptionKeepsServerMessage() {
        assertEquals("가격은 호가 단위 10원의 배수여야 합니다", ErrorText.of(ApiException(ApiErrorCode.INVALID_ORDER, "가격은 호가 단위 10원의 배수여야 합니다")))
    }

    @Test
    fun blankMessageFallsBackToCodeText() {
        assertEquals(ErrorText.of(ApiErrorCode.ORDER_NOT_CANCELLABLE), ErrorText.of(ApiException("ORDER_NOT_CANCELLABLE", "")))
        assertEquals(ErrorText.UNKNOWN, ErrorText.of(ApiException("HTTP_418", "")))
        assertEquals(ErrorText.UNKNOWN, ErrorText.of(IllegalStateException("boom")))
    }

    @Test
    fun apiExceptionExposesKnownCode() {
        assertEquals(ApiErrorCode.LISTING_NOT_FOUND, ApiException(ApiErrorCode.LISTING_NOT_FOUND, "x").errorCode)
        assertEquals(null, ApiException("SOMETHING_NEW", "x").errorCode)
    }

    @Test
    fun rejectReasonHasTextForEveryContractValue() {
        HoldRejectReason.entries.forEach { reason ->
            assertEquals(false, ErrorText.reject(reason.name) == ErrorText.reject(null))
        }
        assertEquals(ErrorText.reject(null), ErrorText.reject("UNKNOWN"))
    }

    @Test
    fun loadWrapsFailuresAndRethrowsCancellation() =
        runTest {
            assertEquals(Load.Ready(3), Load.of { 3 })
            val failed = Load.of { throw ApiException(ApiErrorCode.ORDER_NOT_FOUND, "주문을 찾을 수 없습니다") }
            assertIs<Load.Failed>(failed)
            assertEquals("주문을 찾을 수 없습니다", failed.message)
            assertFailsWith<CancellationException> { Load.of { throw CancellationException("stop") } }
        }
}
