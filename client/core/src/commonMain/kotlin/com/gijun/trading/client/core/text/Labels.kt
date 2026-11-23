package com.gijun.trading.client.core.text

import com.gijun.trading.client.contract.OrderStatus
import com.gijun.trading.client.contract.Side
import com.gijun.trading.client.core.model.LedgerType

val Side.label: String
    get() =
        when (this) {
            Side.BUY -> "매수"
            Side.SELL -> "매도"
        }

val OrderStatus.label: String
    get() =
        when (this) {
            OrderStatus.PENDING -> "접수"
            OrderStatus.OPEN -> "미체결"
            OrderStatus.PARTIALLY_FILLED -> "일부 체결"
            OrderStatus.FILLED -> "체결"
            OrderStatus.CANCEL_REQUESTED -> "취소 요청"
            OrderStatus.CANCELLED -> "취소"
            OrderStatus.REJECTED -> "거절"
        }

val LedgerType.label: String
    get() =
        when (this) {
            LedgerType.GRANT -> "시드 지급"
            LedgerType.BUY -> "매수 체결"
            LedgerType.SELL -> "매도 체결"
        }
