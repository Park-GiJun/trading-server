package com.gijun.trading.account.shared.domain.exception

import com.gijun.trading.kernel.exception.NotFoundException

class AccountNotOpenedException(
    userId: String,
) : NotFoundException(
        errorCode = AccountErrorCode.ACCOUNT_NOT_OPENED,
        message = "계좌가 아직 개설되지 않았습니다: userId=$userId",
    )
